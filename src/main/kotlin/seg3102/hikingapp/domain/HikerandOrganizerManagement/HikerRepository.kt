package seg3102.hikingapp.domain.HikerandOrganizerManagement

import java.util.UUID

/**
 * Domain-side port. Stubbed in the test sources until deliverable 3.
 * TEAM NOTE: Register Hiker needs more (for example a lookup by email); add it here and in the stub
 * seg3102.hikingapp.stubs.InMemoryHikerRepository.
 */
interface HikerRepository {
    fun findById(id: UUID): Hiker?
    fun findByEmail(email: String): Hiker?
    fun save(hiker: Hiker)
}
