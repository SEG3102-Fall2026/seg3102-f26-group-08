package seg3102.hikingapp.domain.NotificationsandReminders

import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.TrailCatalog.Trail
import java.time.ZonedDateTime
import java.util.UUID

/** Repository of the HikeReminder aggregate. Stubbed in the test sources until deliverable 3. */
interface HikeReminderRepository {
    /** True when a reminder was already recorded for this hike (duplicate prevention). */
    fun existsForHike(hikeId: UUID): Boolean
    fun save(reminder: HikeReminder)
}

/** Factory of the HikeReminder aggregate. Stubbed in the test sources until deliverable 3. */
interface HikeReminderFactory {
    fun create(hikeId: UUID, hikerId: UUID, attemptedAt: ZonedDateTime, status: ReminderDeliveryStatus): HikeReminder
}

/** Read access to the hike to remind about and its confirmed participants (4.7 HikeLookup). */
interface HikeLookup {
    fun findById(hikeId: UUID): Hike?
    fun confirmedHikers(hikeId: UUID): List<UUID>
}

/** Read access to the Trail Catalog: the trail whose starting point is used for the forecast. */
interface TrailLookup {
    fun findById(trailId: UUID): Trail?
}

/** Read access to Hiker and Organizer Management: the email address of a recipient. */
interface HikerLookup {
    fun findById(hikerId: UUID): Hiker?
}
