package seg3102.hikingapp.application.dtos.queries

import java.time.OffsetDateTime
import java.util.UUID

data class MySignUpDto(
    val signUpId: UUID,
    val hikeId: UUID,
    val title: String,
    val trailName: String,
    val startTime: OffsetDateTime,
    val registrationDeadline: OffsetDateTime,
    val status: String,
    val waitlistPosition: Int?,
    val hikeStatus: String,
    val detailsAvailable: Boolean,
    val cancellationUnavailableReason: String?
)
