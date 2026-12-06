package seg3102.hikingapp.infrastructure.scheduling

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import seg3102.hikingapp.application.dtos.queries.CloseHikeDto
import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.usecases.CloseHike
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.NotificationsandReminders.NotificationFacade
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Runs every minute (club time). It only reads hikes to decide what to do; every change goes through
 * the application commands CloseHike and SendHikeReminder, which apply the domain rules again.
 */
@Component
@ConditionalOnProperty(name = ["app.scheduling.enabled"], havingValue = "true", matchIfMissing = true)
class HikeJobsScheduler(
    private val hikes: HikeRepository,
    private val closeHike: CloseHike,
    private val sendHikeReminder: SendHikeReminder,
    private val clock: Clock
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "\${app.scheduling.cron:0 * * * * *}", zone = "America/Toronto")
    fun runJobs() {
        val now = ZonedDateTime.now(clock)
        val all = try {
            hikes.findAll()
        } catch (e: Exception) {
            log.warn("Scheduled jobs skipped: could not read hikes: {}", e.message)
            return
        }
        closeHikesPastDeadline(all, now)
        sendDueReminders(all, now)
    }

    private fun closeHikesPastDeadline(all: List<Hike>, now: ZonedDateTime) {
        all.filter { (it.status == HikeStatus.OPEN || it.status == HikeStatus.FULL) && !now.isBefore(it.registrationDeadline) }
            .forEach { hike ->
                try {
                    if (closeHike.closeHike(CloseHikeDto(hike.id))) {
                        log.info("[scheduler] Closed hike {} \"{}\" (registration deadline passed)", hike.id, hike.title)
                    }
                } catch (e: Exception) {
                    log.warn("[scheduler] Could not close hike {}: {}", hike.id, e.message, e)
                }
            }
    }

    /** Hikes starting about 24 hours from now; the domain checks the exact minute and duplicates. */
    private fun sendDueReminders(all: List<Hike>, now: ZonedDateTime) {
        val nowMinute = now.truncatedTo(ChronoUnit.MINUTES)
        all.filter { it.status != HikeStatus.CANCELLED }
            .filter {
                val untilStart = Duration.between(nowMinute, it.startTime.truncatedTo(ChronoUnit.MINUTES))
                (untilStart - NotificationFacade.REMINDER_LEAD_TIME).abs() <= Duration.ofMinutes(1)
            }
            .forEach { hike ->
                try {
                    if (sendHikeReminder.sendHikeReminder(SendHikeReminderDto(hike.id, manual = false))) {
                        log.info("[scheduler] Sent reminders for hike {} \"{}\"", hike.id, hike.title)
                    }
                } catch (e: Exception) {
                    log.warn("[scheduler] Could not send reminder for hike {}: {}", hike.id, e.message, e)
                }
            }
    }
}
