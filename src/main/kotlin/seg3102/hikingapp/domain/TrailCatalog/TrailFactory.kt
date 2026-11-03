package seg3102.hikingapp.domain.TrailCatalog

import seg3102.hikingapp.application.dtos.queries.SkillLevel

/** Factory port: creates Trail entities with a new identifier. Stubbed in the test sources until deliverable 3. */
interface TrailFactory {
    fun create(
        name: String,
        hikingPermitted: Boolean,
        difficulty: SkillLevel,
        openSeason: OpenSeason,
        route: Route
    ): Trail
}
