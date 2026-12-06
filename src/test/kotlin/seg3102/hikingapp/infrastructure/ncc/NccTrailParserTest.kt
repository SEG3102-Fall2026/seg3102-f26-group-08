package seg3102.hikingapp.infrastructure.ncc

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import seg3102.hikingapp.stubs.InMemoryTrailRepository
import seg3102.hikingapp.stubs.StubTrailFactory
import org.springframework.boot.DefaultApplicationArguments
import org.springframework.core.io.DefaultResourceLoader
import java.nio.file.Files
import kotlin.test.assertEquals

class NccTrailParserTest {
    private val json = ObjectMapper()

    private fun feature(name: String?, hiking: String, difficulty: String, season: String, geometry: String) = """
        {"type":"Feature","properties":{"TRAIL_NAME":${name?.let { "\"$it\"" } ?: "null"},"HIKING":"$hiking",
         "DIFFICULTY":"$difficulty","SEASON":"$season"},"geometry":$geometry}
    """

    private val sample = """{"type":"FeatureCollection","features":[
        ${feature("Wolf", "Y", "Easy / Facile", "Summer / Été", """{"type":"LineString","coordinates":[[-75.90,45.50],[-75.91,45.51]]}""")},
        ${feature("Wolf", "Y", "Most Difficult / Très difficile", "Winter / Hiver",
            """{"type":"MultiLineString","coordinates":[[[-75.80,45.40],[-75.85,45.45],[-75.90,45.48]],[[-75.0,45.0],[-75.0001,45.0001]]]}""")},
        ${feature("Bike lane", "N", "Easy / Facile", "Summer / Été", """{"type":"LineString","coordinates":[[-75.7,45.4],[-75.71,45.41]]}""")},
        ${feature("Mystery", "Y", "Unknown / Inconnu", "Unknown / Inconnu", """{"type":"LineString","coordinates":[[-75.6,45.3],[-75.61,45.31]]}""")},
        ${feature(null, "Y", "Easy / Facile", "Summer / Été", """{"type":"LineString","coordinates":[[-75.6,45.3],[-75.61,45.31]]}""")},
        ${feature("Difficult one", "Y", "Difficult / Difficile", "Year-Round / Toute l'année", "null")}
    ]}"""

    @Test
    fun `keeps hiking trails, one per name, longest segment, lon-lat swapped`() {
        val trails = NccTrailParser(json).parse(sample).associateBy { it.name }
        assertEquals(setOf("Wolf", "Mystery"), trails.keys)
        val wolf = trails.getValue("Wolf")
        assertEquals(RoutePoint(45.40, -75.80), wolf.route.startingPoint())
        assertEquals(3, wolf.route.points.size)
        assertEquals(SkillLevel.EXPERT, wolf.difficulty)
        assertEquals(OpenSeason.WINTER_ONLY, wolf.openSeason)
        assertEquals(SkillLevel.INTERMEDIATE, trails.getValue("Mystery").difficulty)
        assertEquals(OpenSeason.YEAR_ROUND, trails.getValue("Mystery").openSeason)
    }

    @Test
    fun `long routes are downsampled keeping both ends`() {
        val coords = (0 until 1000).joinToString(",") { "[-75.${1000 + it},45.${1000 + it}]" }
        val geo = """{"features":[${feature("Long", "Y", "Easy / Facile", "Summer / Été", """{"type":"LineString","coordinates":[$coords]}""")}]}"""
        val route = NccTrailParser(json, 200).parse(geo).single().route
        assertEquals(200, route.points.size)
        assertEquals(RoutePoint(45.1000, -75.1000), route.points.first())
        assertEquals(RoutePoint(45.1999, -75.1999), route.points.last())
    }

    @Test
    fun `bundled NCC copy parses and the importer is idempotent`() {
        val trails = InMemoryTrailRepository()
        val bad = Files.createTempFile("ncc", ".geojson").also { Files.writeString(it, "broken") }
        fun importer(url: String) = NccTrailImporter(trails, StubTrailFactory(), DefaultResourceLoader(), json, url,
            "classpath:ncc/ncc-trails.geojson", 500)
        importer("http://127.0.0.1:1/ncc").run(DefaultApplicationArguments())
        val first = trails.findAll().associate { it.name to it.id }
        assert(first.size > 50) { "expected many NCC hiking trails, got ${first.size}" }
        assert(trails.findAll().all { it.hikingPermitted && it.route.points.size <= 200 })
        importer(bad.toUri().toString()).run(DefaultApplicationArguments())
        assertEquals(first, trails.findAll().associate { it.name to it.id })
    }
}
