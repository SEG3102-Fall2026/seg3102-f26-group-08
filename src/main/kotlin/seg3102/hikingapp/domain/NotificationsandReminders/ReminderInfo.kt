package seg3102.hikingapp.domain.NotificationsandReminders

import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.WeatherForecasting.WeatherWarning
import java.util.UUID

/** Value object: a confirmed hiker who receives the reminder. */
data class Recipient(val hikerId: UUID, val email: String)

/**
 * Value object returned by NotificationFacade.prepareHikeReminder: everything the application layer
 * needs to send the reminder emails. The warning is null when no rain or snow is forecast or the
 * forecast is unavailable.
 */
data class ReminderInfo(
    val hike: Hike,
    val trail: Trail,
    val warning: WeatherWarning?,
    val recipients: List<Recipient>
)
