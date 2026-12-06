package seg3102.hikingapp.infrastructure.web.jobs

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.CloseHikeDto
import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.usecases.CloseHike
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.NotificationsandReminders.HikeLookup
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderRepository
import java.time.Clock
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/** Result of a manual trigger. [performed] is false when the domain refused; [message] says why. */
data class JobResult(val hikeId: UUID, val action: String, val performed: Boolean, val message: String)

/**
 * Manual triggers for the two scheduled jobs (everything under /api/admin is ADMIN only in SecurityConfig).
 * Changes only go through the CloseHike and SendHikeReminder commands; the repositories are only read
 * to explain a refusal.
 */
@RestController
@RequestMapping("/api/admin/jobs")
class AdminJobsController(
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val hikes: HikeRepository,
    private val hikeLookup: HikeLookup,
    private val reminders: HikeReminderRepository,
    private val clock: Clock
) {

    @PostMapping("/close-hike/{hikeId}")
    fun close(@PathVariable hikeId: UUID): ResponseEntity<JobResult> {
        val action = "CLOSE_HIKE"
        val hike = hikes.findById(hikeId) ?: return notFound(hikeId, action)
        if (closeHike.closeHike(CloseHikeDto(hikeId))) {
            return ResponseEntity.ok(JobResult(hikeId, action, true, "\"${hike.title}\" is now closed. Registration is over."))
        }
        val reason = when {
            hike.status == HikeStatus.CLOSED -> "the hike is already closed"
            hike.status == HikeStatus.CANCELLED -> "the hike was cancelled"
            ZonedDateTime.now(clock).isBefore(hike.registrationDeadline) ->
                "the registration deadline (${FORMAT.format(hike.registrationDeadline)}) has not passed yet"
            else -> "the hike cannot be closed in its current state"
        }
        return ResponseEntity.ok(JobResult(hikeId, action, false, "Not closed: $reason."))
    }

    @PostMapping("/send-reminder/{hikeId}")
    fun sendReminder(@PathVariable hikeId: UUID): ResponseEntity<JobResult> {
        val action = "SEND_REMINDER"
        val hike = hikes.findById(hikeId) ?: return notFound(hikeId, action)
        if (sendHikeReminder.sendHikeReminder(SendHikeReminderDto(hikeId, manual = true))) {
            val n = hikeLookup.confirmedHikers(hikeId).size
            val who = if (n == 1) "1 confirmed hiker" else "$n confirmed hikers"
            return ResponseEntity.ok(JobResult(hikeId, action, true,
                "Reminder for \"${hike.title}\" sent to $who. A weather warning is included only when rain or snow is forecast and the weather service answered."))
        }
        return ResponseEntity.ok(JobResult(hikeId, action, false, "No reminder sent: ${reminderRefusal(hike)}."))
    }

    private fun reminderRefusal(hike: Hike): String = when {
        hike.status == HikeStatus.CANCELLED -> "the hike was cancelled"
        reminders.existsForHike(hike.id) -> "a reminder was already sent for this hike"
        !ZonedDateTime.now(clock).isBefore(hike.startTime) -> "the hike has already started"
        else -> "the hike's trail could not be found"
    }

    private fun notFound(hikeId: UUID, action: String) =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(JobResult(hikeId, action, false, "No hike exists with id $hikeId."))

    private companion object {
        val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
