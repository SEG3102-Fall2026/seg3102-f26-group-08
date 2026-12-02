package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.application.dtos.queries.MeetingPointDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.util.UUID

/**
 * Body of POST /api/hikes. Fields are nullable so a missing field reaches Bean Validation
 * and comes back as a field error instead of a JSON parse error.
 * Times are local to the club (America/Toronto), as entered in the form.
 * Difficulty and starting point are not sent: they come from the chosen trail (D1 assumptions 7 and 10).
 */
data class CreateHikeRequest(
    @field:NotNull(message = "Choose a trail.")
    val trailId: UUID?,

    @field:NotBlank(message = "Enter a title.")
    @field:Size(max = 120, message = "Keep the title under 120 characters.")
    val title: String?,

    @field:NotBlank(message = "Enter a description.")
    @field:Size(max = 2000, message = "Keep the description under 2000 characters.")
    val description: String?,

    @field:NotNull(message = "Enter a start date and time.")
    val startTime: LocalDateTime?,

    @field:NotNull(message = "Enter the expected duration.")
    @field:Min(value = 15, message = "The duration must be at least 15 minutes.")
    @field:Max(value = 1440, message = "The duration must be at most 24 hours.")
    val expectedDurationMinutes: Int?,

    @field:NotNull(message = "Enter a registration deadline.")
    val registrationDeadline: LocalDateTime?,

    @field:NotNull(message = "Enter the capacity.")
    @field:Min(value = 1, message = "The capacity must be at least 1.")
    @field:Max(value = 100, message = "The capacity must be at most 100.")
    val capacity: Int?,

    @field:Valid
    val meetingPoint: MeetingPointBody? = null
) {
    fun toDto() = CreateHikeDto(
        title = title!!.trim(),
        description = description!!.trim(),
        trailId = trailId!!,
        startTime = startTime!!,
        expectedDurationMinutes = expectedDurationMinutes!!,
        registrationDeadline = registrationDeadline!!,
        capacity = capacity!!,
        meetingPoint = meetingPoint?.let { MeetingPointDto(it.latitude!!, it.longitude!!) }
    )
}

data class MeetingPointBody(
    @field:NotNull(message = "The meeting point needs a latitude.")
    @field:DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90.")
    @field:DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90.")
    val latitude: Double?,

    @field:NotNull(message = "The meeting point needs a longitude.")
    @field:DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180.")
    @field:DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180.")
    val longitude: Double?
)

/** Body of POST /api/hikes/{hikeId}/cancel. */
data class CancelHikeRequest(
    @field:NotBlank(message = "Enter a reason for the cancellation.")
    @field:Size(max = 500, message = "Keep the reason under 500 characters.")
    val reason: String?
)

data class CreatedHikeResponse(val hikeId: UUID)

data class CoordinatesResponse(val latitude: Double, val longitude: Double)

data class SignUpCountsResponse(val confirmed: Int, val waitlisted: Int, val cancelled: Int)

/** One hike in "My organized hikes" and in the administrator's cancel view. */
data class HikeSummaryResponse(
    val hikeId: UUID,
    val title: String,
    val description: String,
    val trailId: UUID,
    val trailName: String,
    val difficulty: SkillLevel?,
    val organizerName: String,
    val startTime: OffsetDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: OffsetDateTime,
    val capacity: Int,
    val status: String,
    val signUps: SignUpCountsResponse,
    /** The hike's own meeting point, or the trail's starting point when the hike has none. */
    val meetingPoint: CoordinatesResponse?,
    val meetingPointIsTrailStart: Boolean,
    val cancellationReason: String?,
    val cancelledBy: String?,
    val cancellable: Boolean
)
