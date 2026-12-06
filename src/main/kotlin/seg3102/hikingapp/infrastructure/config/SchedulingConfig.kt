package seg3102.hikingapp.infrastructure.config

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/**
 * Turns on the @Scheduled jobs (see infrastructure/scheduling/HikeJobsScheduler).
 * Disabled with app.scheduling.enabled=false; the test suite does this so jobs never run during tests.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = ["app.scheduling.enabled"], havingValue = "true", matchIfMissing = true)
class SchedulingConfig
