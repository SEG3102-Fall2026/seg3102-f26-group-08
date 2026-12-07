package seg3102.hikingapp.application.dtos.queries

import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import java.time.ZonedDateTime
import java.util.UUID

/** What an administrator needs to know about a hike before or after a manual job trigger. */
data class HikeJobInfoDto(
    val hikeId: UUID,
    val title: String,
    val status: HikeStatus,
    val registrationDeadline: ZonedDateTime,
    val startTime: ZonedDateTime,
    val reminderAlreadySent: Boolean,
    val confirmedHikerCount: Int
)