package seg3102.hikingapp.domain.TrailCatalog

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.util.UUID

/**
 * Facade of the Trail Catalog sub-domain: the only entry point used by the application layer
 * and by other sub-domains (for example Hike Management when it validates a new hike).
 */
class TrailCatalogFacade(
    private val trails: TrailRepository,
    private val trailFactory: TrailFactory
) {
    fun findTrail(trailId: UUID): Trail? = trails.findById(trailId)

    /** Trails on which hiking is permitted (the list offered by Create Hike). */
    fun permittedTrails(): List<Trail> = trails.findAll().filter { it.hikingPermitted }

    /** Adds a trail of the local NCC copy and returns its new identifier. */
    fun importTrail(
        name: String,
        hikingPermitted: Boolean,
        difficulty: SkillLevel,
        openSeason: OpenSeason,
        route: Route
    ): UUID {
        val trail = trailFactory.create(name, hikingPermitted, difficulty, openSeason, route)
        trails.save(trail)
        return trail.id
    }
}
