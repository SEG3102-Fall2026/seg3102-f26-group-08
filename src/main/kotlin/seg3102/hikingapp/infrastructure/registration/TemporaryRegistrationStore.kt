package seg3102.hikingapp.infrastructure.registration

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Component
class TemporaryRegistrationStore(
    @Value("\${hiking.dev.registration.invitation-codes:}")
    invitationCodes: List<String>
) {
    val hikers = ConcurrentHashMap<UUID, Hiker>()

    val invitations = ConcurrentHashMap<String, Boolean>().apply {
        invitationCodes
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { put(it, false) }
    }

    val transactionLock = Any()
}