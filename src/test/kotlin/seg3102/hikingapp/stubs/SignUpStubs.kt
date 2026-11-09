
package seg3102.hikingapp.stubs

import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.util.UUID

/**
 * In-memory repository used by the Sign-Up and Cancel Sign-Up contracts.
 */
class InMemorySignUpRepository : SignUpRepository {

    val records: MutableMap<UUID, SignUp> = linkedMapOf()

    override fun findById(id: UUID): SignUp? =
        records[id]

    override fun findByHikeId(hikeId: UUID): List<SignUp> =
        records.values.filter { it.hikeId == hikeId }

    override fun findActiveByHikerAndHike(
        hikerId: UUID,
        hikeId: UUID
    ): SignUp? =
        records.values.firstOrNull {
            it.hikerId == hikerId &&
                    it.hikeId == hikeId &&
                    it.status != SignUpStatus.CANCELLED
        }

    override fun save(signUp: SignUp) {
        records[signUp.id] = signUp
    }
}
