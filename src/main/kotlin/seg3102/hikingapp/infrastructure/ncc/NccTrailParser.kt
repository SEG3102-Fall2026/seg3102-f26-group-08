package seg3102.hikingapp.infrastructure.ncc

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** One trail of the NCC data, ready to become a Trail aggregate. Only trails where hiking is permitted are kept. */
data class NccTrail(val name: String, val difficulty: SkillLevel, val openSeason: OpenSeason, val route: Route)

/**
 * Reads the NCC "Paths and Trails" GeoJSON (WGS84). Real field names, checked on the published layer:
 * TRAIL_NAME, DIFFICULTY ("Easy / Facile", "Difficult / Difficile", "Most Difficult / Très difficile",
 * "Unknown / Inconnu"), SEASON ("Year-Round / Toute l'année", "Summer / Été", "Winter / Hiver", "Unknown", "No Season")
 * and HIKING ("Y", "N", "U"). Field names are matched without case so small export differences still work.
 *
 * The NCC splits a trail into many line features. Features with the same name become one trail:
 * the longest single segment is its route (downsampled to at most [maxPoints] points), the hardest known
 * difficulty of its segments is its difficulty, and the season of the longest segment is its season.
 */
class NccTrailParser(private val json: ObjectMapper, private val maxPoints: Int = 200) {

    fun parse(geoJson: String): List<NccTrail> {
        val features = json.readTree(geoJson).path("features")
        require(features.isArray) { "not a GeoJSON FeatureCollection" }

        val segmentsByName = linkedMapOf<String, MutableList<Segment>>()
        for (feature in features) {
            val props = feature.path("properties")
            if (!text(props, "HIKING").equals("Y", ignoreCase = true)) continue
            val name = text(props, "TRAIL_NAME", "NAME")?.trim()
            if (name.isNullOrBlank() || name.equals("N/A", ignoreCase = true)) continue
            val difficulty = difficulty(text(props, "DIFFICULTY"))
            val season = season(text(props, "SEASON"))
            for (line in lines(feature.path("geometry"))) {
                segmentsByName.getOrPut(name) { mutableListOf() } += Segment(line, length(line), difficulty, season)
            }
        }

        return segmentsByName.map { (name, segments) ->
            val longest = segments.maxBy { it.length }
            NccTrail(
                name = name,
                difficulty = segments.mapNotNull { it.difficulty }.maxOrNull() ?: SkillLevel.INTERMEDIATE,
                openSeason = longest.season ?: OpenSeason.YEAR_ROUND,
                route = Route(downsample(longest.points))
            )
        }
    }

    /** Field names in the first feature, logged by the importer so a changed export is easy to spot. */
    fun fieldNames(geoJson: String): List<String> =
        json.readTree(geoJson).path("features").path(0).path("properties").fieldNames().asSequence().toList()

    private data class Segment(val points: List<RoutePoint>, val length: Double, val difficulty: SkillLevel?, val season: OpenSeason?)

    private fun text(props: JsonNode, vararg names: String): String? {
        val wanted = names.map { it.lowercase() }
        val key = props.fieldNames().asSequence().firstOrNull { it.lowercase() in wanted } ?: return null
        return props.path(key).takeIf { it.isValueNode && !it.isNull }?.asText()
    }

    /** easy → BEGINNER, moderate → INTERMEDIATE, difficult → ADVANCED, most difficult → EXPERT; unknown → null. */
    private fun difficulty(value: String?): SkillLevel? {
        val v = value?.lowercase()?.trim() ?: return null
        return when {
            v.startsWith("most difficult") || v.startsWith("very difficult") -> SkillLevel.EXPERT
            v.startsWith("difficult") -> SkillLevel.ADVANCED
            v.startsWith("moderate") || v.startsWith("intermediate") -> SkillLevel.INTERMEDIATE
            v.startsWith("easy") -> SkillLevel.BEGINNER
            else -> null
        }
    }

    private fun season(value: String?): OpenSeason? {
        val v = value?.lowercase()?.trim() ?: return null
        return when {
            v.startsWith("year") -> OpenSeason.YEAR_ROUND
            v.startsWith("summer") -> OpenSeason.SUMMER_ONLY
            v.startsWith("winter") -> OpenSeason.WINTER_ONLY
            else -> null
        }
    }

    /** LineString and MultiLineString parts. GeoJSON positions are [longitude, latitude]. */
    private fun lines(geometry: JsonNode): List<List<RoutePoint>> {
        val parts: List<JsonNode> = when (geometry.path("type").asText()) {
            "LineString" -> listOf(geometry.path("coordinates"))
            "MultiLineString" -> geometry.path("coordinates").toList()
            else -> emptyList()
        }
        return parts.map { part ->
            part.mapNotNull { position ->
                val lon = position.path(0).asDouble(Double.NaN)
                val lat = position.path(1).asDouble(Double.NaN)
                if (lat in -90.0..90.0 && lon in -180.0..180.0) RoutePoint(lat, lon) else null
            }
        }.filter { it.size >= 2 }
    }

    /** Length in metres (haversine), used to pick the longest segment. */
    private fun length(points: List<RoutePoint>): Double = points.zipWithNext { a, b ->
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2).pow(2)
        2 * 6_371_000.0 * asin(sqrt(h))
    }.sum()

    /** Evenly spaced points, always keeping the first (the starting point) and the last. */
    private fun downsample(points: List<RoutePoint>): List<RoutePoint> {
        if (points.size <= maxPoints) return points
        val step = (points.size - 1).toDouble() / (maxPoints - 1)
        return (0 until maxPoints).map { points[Math.round(it * step).toInt()] }
    }
}
