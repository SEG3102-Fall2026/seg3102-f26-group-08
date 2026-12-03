package seg3102.hikingapp.infrastructure.registration

import seg3102.hikingapp.domain.HikerandOrganizerManagement.Invitation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.InvitationRepository

/** Legacy in-memory adapter; no longer a Spring bean. PostgreSQL is used instead. */
class TemporaryInvitationRepository(
    private val store: TemporaryRegistrationStore
) : InvitationRepository {

    override fun findByCode(code: String): Invitation? {
        val used = store.invitations[code] ?: return null
        return Invitation(code, used)
    }

    override fun save(invitation: Invitation) {
        store.invitations[invitation.code] = invitation.used
    }
}