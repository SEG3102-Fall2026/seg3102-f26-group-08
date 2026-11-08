package seg3102.hikingapp.domain.NotificationsandReminders

import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.WeatherForecasting.ForecastLocation
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * Facade of the Notifications and Reminders sub-domain (Send Hike Reminder, sections 5.11 Level 1 and Level 2).
 * The domain prepares the reminder and records each attempt; the application layer sends the emails.
 */
class NotificationFacade(
    private val clock: Clock,
    private val hikes: HikeLookup,
    private val reminders: HikeReminderRepository,
    private val trails: TrailLookup,
    private val weather: WeatherForecastingFacade,
    private val hikers: HikerLookup,
    private val reminderFactory: HikeReminderFactory,
    private val events: DomainEventEmitter
) {
    /** Returns what is needed to send the reminder, or null when no reminder may be sent. */
    fun prepareHikeReminder(hikeId: UUID): ReminderInfo? {
        val now = ZonedDateTime.now(clock)
        val hike = hikes.findById(hikeId) ?: return null
        val alreadySent = reminders.existsForHike(hikeId)
        if (!canSendReminder(hike, now, alreadySent)) return null

        val trail = trails.findById(hike.trailId) ?: return null
        val start = trail.startingPoint()
        val warning = weather.warningFor(
            ForecastLocation(start.latitude, start.longitude),
            hike.startTime.toLocalDate()
        )
        val recipients = hikes.confirmedHikers(hikeId).mapNotNull { hikerId ->
            hikers.findById(hikerId)?.let { Recipient(hikerId, it.email) }
        }
        return ReminderInfo(hike, trail, warning, recipients)
    }

    /** Records one reminder attempt for one recipient and emits HikeReminderSent. */
    fun recordReminder(hikeId: UUID, hikerId: UUID, status: ReminderDeliveryStatus): HikeReminder {
        val now = ZonedDateTime.now(clock)
        val reminder = reminderFactory.create(hikeId, hikerId, now, status)
        reminders.save(reminder)
        events.emit(HikeReminderSent(reminder, SYSTEM))
        return reminder
    }

    /** Not cancelled, not already reminded, and the hike starts exactly 24 hours from now (to the minute). */
    private fun canSendReminder(hike: Hike, now: ZonedDateTime, alreadySent: Boolean): Boolean {
        if (alreadySent || hike.status == HikeStatus.CANCELLED) return false
        val untilStart = Duration.between(now.truncatedTo(ChronoUnit.MINUTES), hike.startTime.truncatedTo(ChronoUnit.MINUTES))
        return untilStart == REMINDER_LEAD_TIME
    }

    companion object {
        const val SYSTEM = "System"
        val REMINDER_LEAD_TIME: Duration = Duration.ofHours(24)
    }
}
