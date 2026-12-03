package seg3102.hikingapp.infrastructure.registration

import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Legacy in-memory adapter; no longer a Spring bean. PostgreSQL is used instead. */
class TemporaryRegistrationStore(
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