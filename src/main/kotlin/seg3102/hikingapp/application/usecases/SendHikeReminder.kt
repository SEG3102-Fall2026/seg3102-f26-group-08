package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto

interface SendHikeReminder {
    fun sendHikeReminder(hikeInfo: SendHikeReminderDto): Boolean
}
