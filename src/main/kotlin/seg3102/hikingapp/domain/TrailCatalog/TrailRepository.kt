package seg3102.hikingapp.domain.TrailCatalog

import java.util.UUID

/** Domain-side port. Stubbed in the test sources until deliverable 3. */
interface TrailRepository {
    fun findById(id: UUID): Trail?
    fun findAll(): List<Trail>
    fun save(trail: Trail)
}
