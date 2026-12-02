package seg3102.hikingapp.infrastructure.registration

import org.springframework.stereotype.Component
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Invitation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.InvitationRepository

@Component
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