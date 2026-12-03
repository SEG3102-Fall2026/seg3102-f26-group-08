package seg3102.hikingapp.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import seg3102.hikingapp.domain.TrailCatalog.*
import seg3102.hikingapp.domain.NotificationsandReminders.*
import java.util.UUID

@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {
    @Bean fun trailFactory(): TrailFactory = object : TrailFactory {
        override fun create(name: String, hikingPermitted: Boolean, difficulty: seg3102.hikingapp.application.dtos.queries.SkillLevel,
            openSeason: OpenSeason, route: Route) = Trail(UUID.randomUUID(), name, hikingPermitted, difficulty, openSeason, route)
    }
    @Bean @ConditionalOnMissingBean
    fun hikeReminderFactory(): HikeReminderFactory = object : HikeReminderFactory {
        override fun create(hikeId: UUID, hikerId: UUID, attemptedAt: java.time.ZonedDateTime,
            status: ReminderDeliveryStatus) = HikeReminder(UUID.randomUUID(), hikeId, hikerId, attemptedAt, status)
    }
}
