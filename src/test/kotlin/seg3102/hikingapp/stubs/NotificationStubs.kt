package seg3102.hikingapp.stubs

import seg3102.hikingapp.application.services.EmailService
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.NotificationsandReminders.HikeLookup
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminder
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderFactory
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderRepository
import seg3102.hikingapp.domain.NotificationsandReminders.HikerLookup
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderInfo
import seg3102.hikingapp.domain.NotificationsandReminders.TrailLookup
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.WeatherForecasting.WeatherWarning
import java.time.ZonedDateTime
import java.util.UUID

/** In-memory HikeReminder repository. */
class InMemoryHikeReminderRepository : HikeReminderRepository {
    val reminders: MutableList<HikeReminder> = mutableListOf()

    override fun existsForHike(hikeId: UUID): Boolean = reminders.any { it.hikeId == hikeId }

    override fun save(reminder: HikeReminder) {
        reminders.removeIf { it.id == reminder.id }
        reminders.add(reminder)
    }
}

/** Factory stub giving each reminder a fresh random id. */
class StubHikeReminderFactory : HikeReminderFactory {
    override fun create(hikeId: UUID, hikerId: UUID, attemptedAt: ZonedDateTime, status: ReminderDeliveryStatus): HikeReminder =
        HikeReminder(UUID.randomUUID(), hikeId, hikerId, attemptedAt, status)
}

/** In-memory read access to hikes and their confirmed hikers, keyed by hike id. */
class InMemoryHikeLookup : HikeLookup {
    val hikes: MutableMap<UUID, Hike> = mutableMapOf()
    val confirmed: MutableMap<UUID, MutableList<UUID>> = mutableMapOf()

    override fun findById(hikeId: UUID): Hike? = hikes[hikeId]

    override fun confirmedHikers(hikeId: UUID): List<UUID> = confirmed[hikeId].orEmpty().toList()
}

/** In-memory read access to trails, keyed by id. */
class InMemoryTrailLookup : TrailLookup {
    val trails: MutableMap<UUID, Trail> = mutableMapOf()

    override fun findById(trailId: UUID): Trail? = trails[trailId]
}

/** In-memory read access to hikers, keyed by id. */
class InMemoryHikerLookup : HikerLookup {
    val hikers: MutableMap<UUID, Hiker> = mutableMapOf()

    override fun findById(hikerId: UUID): Hiker? = hikers[hikerId]
}

/** Email service stub: records every attempted reminder and reports it as SENT. */
class RecordingEmailService : EmailService {
    data class SentReminder(val email: String, val hikeId: UUID, val warning: WeatherWarning?)

    val sent: MutableList<SentReminder> = mutableListOf()

    override fun sendReminder(email: String, info: ReminderInfo): ReminderDeliveryStatus {
        sent.add(SentReminder(email, info.hike.id, info.warning))
        return ReminderDeliveryStatus.SENT
    }
}
