package seg3102.hikingapp.application.usecases

import java.util.UUID

interface CloseHike {
    fun closeHike(hikeId: UUID): Boolean
}
