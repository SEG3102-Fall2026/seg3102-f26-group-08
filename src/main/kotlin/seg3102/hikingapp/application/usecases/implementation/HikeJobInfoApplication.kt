package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.HikeJobInfoDto
import seg3102.hikingapp.application.usecases.GetHikeJobInfo
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.NotificationsandReminders.HikeLookup
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderRepository
import java.util.UUID

class HikeJobInfoApplication(
    private val hikes: HikeFacade,
    private val hikeLookup: HikeLookup,
    private val reminders: HikeReminderRepository
) : GetHikeJobInfo {
    override fun hikeJobInfo(hikeId: UUID): HikeJobInfoDto? {
        val hike = hikes.findById(hikeId) ?: return null
        return HikeJobInfoDto(
            hikeId = hike.id,
            title = hike.title,
            status = hike.status,
            registrationDeadline = hike.registrationDeadline,
            startTime = hike.startTime,
            reminderAlreadySent = reminders.existsForHike(hikeId),
            confirmedHikerCount = hikeLookup.confirmedHikers(hikeId).size
        )
    }
}