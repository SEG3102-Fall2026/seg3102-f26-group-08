package seg3102.hikingapp.domain.HikerandOrganizerManagement

import java.util.UUID

/**
 * Domain-side port. Stubbed in the test sources until deliverable 3.
 */
interface HikerRepository {
    fun findById(id: UUID): Hiker?
    fun findByEmail(email: String): Hiker?
    fun findAll(): List<Hiker>
    fun existsByEmail(email: String): Boolean = findByEmail(email) != null
    fun save(hiker: Hiker)
}
