package seg3102.hikingapp.stubs

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.TrailCatalog.TrailFactory
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import java.util.UUID

class InMemoryTrailRepository : TrailRepository {
    val records: MutableMap<UUID, Trail> = linkedMapOf()

    override fun findById(id: UUID): Trail? = records[id]

    override fun findAll(): List<Trail> = records.values.toList()

    override fun save(trail: Trail) {
        records[trail.id] = trail
    }
}

class StubTrailFactory : TrailFactory {
    override fun create(
        name: String,
        hikingPermitted: Boolean,
        difficulty: SkillLevel,
        openSeason: OpenSeason,
        route: Route
    ): Trail = Trail(UUID.randomUUID(), name, hikingPermitted, difficulty, openSeason, route)
}
