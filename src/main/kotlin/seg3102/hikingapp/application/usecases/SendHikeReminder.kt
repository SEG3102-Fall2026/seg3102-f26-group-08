package seg3102.hikingapp.application.usecases

import java.util.UUID

interface SendHikeReminder {
    fun sendHikeReminder(hikeId: UUID): Boolean
}
