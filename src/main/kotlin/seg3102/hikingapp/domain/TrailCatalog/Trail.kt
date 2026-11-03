package seg3102.hikingapp.domain.TrailCatalog

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.LocalDate
import java.util.UUID

/**
 * Entity and aggregate root of the Trail aggregate (Route, RoutePoint and OpenSeason belong to it).
 * Difficulty uses the four-level SkillLevel scale (D1 assumption 7).
 * Identity is the id: two Trail objects with the same id are the same trail.
 */
class Trail(
    val id: UUID,
    val name: String,
    val hikingPermitted: Boolean,
    val difficulty: SkillLevel,
    val openSeason: OpenSeason,
    val route: Route
) {
    init {
        require(name.isNotBlank()) { "a trail needs a name" }
    }

    /** D1 assumption 10: first point of the route. */
    fun startingPoint(): RoutePoint = route.startingPoint()

    /** A hike may take place on this trail on that date: hiking is permitted and the trail is in season. */
    fun allowsHikeOn(date: LocalDate): Boolean = hikingPermitted && openSeason.isOpenOn(date)

    override fun equals(other: Any?): Boolean = other is Trail && other.id == id

    override fun hashCode(): Int = id.hashCode()
}
