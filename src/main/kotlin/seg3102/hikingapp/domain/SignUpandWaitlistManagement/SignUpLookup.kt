package seg3102.hikingapp.domain.SignUpandWaitlistManagement

import java.util.UUID

interface SignUpLookup {
    fun confirmedHikerIds(hikeId: UUID): List<UUID>
}