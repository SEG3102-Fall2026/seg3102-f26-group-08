package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.services.EmailService
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.domain.NotificationsandReminders.NotificationFacade
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus

/** Send Hike Reminder (5.11 Level 1): prepare in the domain, email here, record each attempt in the domain. */
class SendHikeReminderApplication(
    private val notifications: NotificationFacade,
    private val emailService: EmailService
) : SendHikeReminder {
    override fun sendHikeReminder(hikeInfo: SendHikeReminderDto): Boolean {
        val info = notifications.prepareHikeReminder(hikeInfo.hikeId, hikeInfo.manual) ?: return false
        for (recipient in info.recipients) {
            // A failing email provider must not stop the other reminders; the attempt is recorded as FAILED.
            val status = try {
                emailService.sendReminder(recipient.email, info)
            } catch (e: Exception) {
                ReminderDeliveryStatus.FAILED
            }
            notifications.recordReminder(info.hike.id, recipient.hikerId, status)
        }
        return true
    }
}
