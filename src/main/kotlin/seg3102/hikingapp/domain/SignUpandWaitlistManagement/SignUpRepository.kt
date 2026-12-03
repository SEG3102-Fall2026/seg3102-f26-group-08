package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import java.util.UUID

interface SignUpRepository : SignUpLookup {

    fun findById(id: UUID): SignUp?

    fun findByHikeId(hikeId: UUID): List<SignUp>

    fun findByHikerId(hikerId: UUID): List<SignUp>

    fun findActiveByHikerAndHike(
        hikerId: UUID,
        hikeId: UUID
    ): SignUp?

    fun save(signUp: SignUp)

    fun countConfirmedByHikeId(hikeId: UUID): Int {
        return findByHikeId(hikeId)
            .count { it.status == SignUpStatus.CONFIRMED }
    }

    override fun confirmedHikerIds(hikeId: UUID): List<UUID> {
        return findByHikeId(hikeId)
            .filter { it.status == SignUpStatus.CONFIRMED }
            .map { it.hikerId }
    }
}