package seg3102.hikingapp.domain.NotificationsandReminders

import seg3102.hikingapp.domain.shared.DomainEvent

/**
 * Emitted once per recorded reminder attempt (postcondition: the reminder is recorded as sent).
 * recordedBy is "System" because reminders are triggered by the scheduler, not by a user.
 */
data class HikeReminderSent(val reminder: HikeReminder, val recordedBy: String) : DomainEvent
