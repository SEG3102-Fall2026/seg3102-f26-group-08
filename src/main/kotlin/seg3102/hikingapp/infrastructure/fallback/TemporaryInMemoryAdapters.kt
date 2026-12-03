package seg3102.hikingapp.infrastructure.fallback

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.hikingapp.application.services.SignUpEmailService
import java.util.UUID

/** Temporary email adapter until Person 5's implementation is merged. No in-memory repositories. */
@Configuration
class TemporaryInMemoryAdapters {
    @Bean
    @ConditionalOnMissingBean
    fun fallbackSignUpEmailService(): SignUpEmailService = object : SignUpEmailService {
        private val log = LoggerFactory.getLogger("TemporaryEmail")
        override fun sendSignUpConfirmation(hikerId: UUID, hikeId: UUID) = log.info("[email] confirmation to {} for {}", hikerId, hikeId)
        override fun sendWaitlistPosition(hikerId: UUID, hikeId: UUID, position: Int) =
            log.info("[email] waitlist position {} to {} for {}", position, hikerId, hikeId)
        override fun sendPromotion(hikerId: UUID, hikeId: UUID) = log.info("[email] promotion to {} for {}", hikerId, hikeId)
        override fun sendHikeCancellation(hikerId: UUID, hikeId: UUID, reason: String) =
            log.info("[email] hike {} cancelled to {}: {}", hikeId, hikerId, reason)
    }
}

