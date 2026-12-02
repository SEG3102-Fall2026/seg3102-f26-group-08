package seg3102.hikingapp.infrastructure.web.trails

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.TrailCatalog.TrailCatalogFacade
import seg3102.hikingapp.infrastructure.web.hikes.CoordinatesResponse
import java.util.UUID

data class TrailResponse(
    val trailId: UUID,
    val name: String,
    val difficulty: SkillLevel,
    val openSeason: String,
    val hikingPermitted: Boolean,
    val startingPoint: CoordinatesResponse,
    val route: List<CoordinatesResponse>
)

class TrailNotFoundException(trailId: UUID) : RuntimeException("No trail exists with id $trailId.")

/**
 * Read-only trail data for the Create Hike trail picker and for every map that shows a trail route.
 * Role rules for SecurityConfig (Person 1): GET /api/trails and GET /api/trails/{trailId} are public, since Browse Hikes shows routes signed out.
 */
@RestController
@RequestMapping("/api/trails")
class TrailController(private val trails: TrailCatalogFacade) {

    /** Trails on which hiking is permitted, by name. */
    @GetMapping
    fun permitted(): List<TrailResponse> = trails.permittedTrails().sortedBy { it.name }.map(::toResponse)

    @GetMapping("/{trailId}")
    fun one(@PathVariable trailId: UUID): TrailResponse =
        trails.findTrail(trailId)?.let(::toResponse) ?: throw TrailNotFoundException(trailId)

    private fun toResponse(trail: Trail) = TrailResponse(
        trailId = trail.id,
        name = trail.name,
        difficulty = trail.difficulty,
        openSeason = trail.openSeason.name,
        hikingPermitted = trail.hikingPermitted,
        startingPoint = trail.startingPoint().let { CoordinatesResponse(it.latitude, it.longitude) },
        route = trail.route.points.map { CoordinatesResponse(it.latitude, it.longitude) }
    )
}
