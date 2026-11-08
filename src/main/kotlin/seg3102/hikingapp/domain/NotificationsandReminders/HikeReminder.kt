package seg3102.hikingapp.domain.NotificationsandReminders

import java.time.ZonedDateTime
import java.util.UUID

/** Outcome of one reminder email attempt. */
enum class ReminderDeliveryStatus { SENT, FAILED }

/**
 * Entity and aggregate root: the record of one reminder attempt for one confirmed hiker of a hike.
 * Hike and hiker are other aggregates, so they are referenced by id. Identity is the id.
 */
class HikeReminder(
    val id: UUID,
    val hikeId: UUID,
    val hikerId: UUID,
    val attemptedAt: ZonedDateTime,
    val status: ReminderDeliveryStatus
) {
    override fun equals(other: Any?): Boolean = other is HikeReminder && other.id == id

    override fun hashCode(): Int = id.hashCode()
}
