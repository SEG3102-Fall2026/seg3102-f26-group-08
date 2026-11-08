package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import java.util.UUID

interface SignUpRepository {

    fun findById(id: UUID): SignUp?

    fun findByHikeId(hikeId: UUID): List<SignUp>

    fun findActiveByHikerAndHike(
        hikerId: UUID,
        hikeId: UUID
    ): SignUp?

    fun save(signUp: SignUp)

    fun countConfirmedByHikeId(hikeId: UUID): Int {
        return findByHikeId(hikeId)
            .count { it.status == SignUpStatus.CONFIRMED }
    }
}