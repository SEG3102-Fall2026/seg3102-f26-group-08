package seg3102.hikingapp.application.services

import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderInfo

/** External email service, outside the domain. Stubbed in the test sources until deliverable 3. */
interface EmailService {
    /** Sends the reminder for [info] to [email]; the weather warning is included when present. */
    fun sendReminder(email: String, info: ReminderInfo): ReminderDeliveryStatus
}
