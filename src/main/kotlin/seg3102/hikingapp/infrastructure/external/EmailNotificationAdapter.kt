package seg3102.hikingapp.infrastructure.external

import seg3102.hikingapp.application.services.EmailService
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderInfo
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Writes the CAR-HMS emails and hands them to a [MailTransport] (SMTP or log only).
 * Implements both email ports of the application layer. Exceptions are not swallowed here:
 * the application layer logs them, keeps the sign-up, and records a failed reminder as FAILED.
 */
class EmailNotificationAdapter(
    private val transport: MailTransport,
    private val hikers: HikerRepository,
    private val hikes: HikeRepository,
    private val trails: TrailRepository
) : EmailService, SignUpEmailService {

    override fun sendReminder(email: String, info: ReminderInfo): ReminderDeliveryStatus {
        val hike = info.hike
        val body = buildString {
            appendLine("Hello,")
            appendLine()
            appendLine("This is a reminder about an upcoming hike you are confirmed for.")
            appendLine()
            appendHikeDetails(hike, info.trail)
            appendLine()
            val warning = info.warning
            if (warning != null) {
                appendLine("WEATHER WARNING: ${warning.message}")
                appendLine("Please dress for the conditions.")
            } else {
                appendLine("No rain or snow warning is available for this hike.")
            }
            appendLine()
            appendSignature()
        }
        transport.send(email, "Reminder: ${hike.title} starts ${DATE.format(hike.startTime)}", body)
        return ReminderDeliveryStatus.SENT
    }

    override fun sendSignUpConfirmation(hikerId: UUID, hikeId: UUID) {
        val (hiker, hike, trail) = load(hikerId, hikeId)
        send(hiker, "Sign-up confirmed: ${hike.title}") {
            appendLine("Your place on this hike is confirmed.")
            appendLine()
            appendHikeDetails(hike, trail)
        }
    }

    override fun sendWaitlistPosition(hikerId: UUID, hikeId: UUID, position: Int) {
        val (hiker, hike, trail) = load(hikerId, hikeId)
        send(hiker, "Waitlisted: ${hike.title}") {
            appendLine("This hike is full, so you were added to its waitlist.")
            appendLine("Your waitlist position is $position. We will email you if a place opens up.")
            appendLine()
            appendHikeDetails(hike, trail)
        }
    }

    override fun sendPromotion(hikerId: UUID, hikeId: UUID) {
        val (hiker, hike, trail) = load(hikerId, hikeId)
        send(hiker, "You are now confirmed: ${hike.title}") {
            appendLine("A place opened up and your waitlisted sign-up is now confirmed.")
            appendLine()
            appendHikeDetails(hike, trail)
        }
    }

    override fun sendHikeCancellation(hikerId: UUID, hikeId: UUID, reason: String) {
        val (hiker, hike, trail) = load(hikerId, hikeId)
        send(hiker, "Hike cancelled: ${hike.title}") {
            appendLine("We are sorry: this hike has been cancelled and your sign-up was cancelled with it.")
            appendLine("Reason: ${reason.ifBlank { "no reason was given" }}")
            appendLine()
            appendHikeDetails(hike, trail)
        }
    }

    private fun send(hiker: Hiker, subject: String, content: StringBuilder.() -> Unit) {
        val body = buildString {
            appendLine("Hello ${hiker.personalInformation.names},")
            appendLine()
            content()
            appendLine()
            appendSignature()
        }
        transport.send(hiker.email, subject, body)
    }

    private fun load(hikerId: UUID, hikeId: UUID): Triple<Hiker, Hike, Trail?> {
        val hiker = hikers.findById(hikerId) ?: throw IllegalStateException("No hiker $hikerId to email")
        val hike = hikes.findById(hikeId) ?: throw IllegalStateException("No hike $hikeId to email about")
        return Triple(hiker, hike, trails.findById(hike.trailId))
    }

    private fun StringBuilder.appendHikeDetails(hike: Hike, trail: Trail?) {
        appendLine("Hike:           ${hike.title}")
        appendLine("Date:           ${DATE.format(hike.startTime)}")
        appendLine("Start time:     ${TIME.format(hike.startTime)}")
        appendLine("Trail:          ${trail?.name ?: "unknown trail"}")
        if (trail != null) {
            val start = trail.startingPoint()
            appendLine("Starting point: %.5f, %.5f".format(Locale.ROOT, start.latitude, start.longitude))
        }
        hike.meetingPoint?.let {
            appendLine("Meeting point:  %.5f, %.5f".format(Locale.ROOT, it.latitude, it.longitude))
        }
    }

    private fun StringBuilder.appendSignature() {
        appendLine("See you on the trail,")
        appendLine("The Cairn Hiking Club (CAR-HMS)")
    }

    private companion object {
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.CANADA)
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.CANADA)
    }
}
