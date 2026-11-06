package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.domain.shared.DomainEvent
import java.time.*
import java.util.UUID

class Invitation(val code: String, used: Boolean = false) {
    var used: Boolean = used
        private set
    fun markUsed() { check(!used); used = true }
}

interface InvitationRepository {
    fun findByCode(code: String): Invitation?
    fun save(invitation: Invitation)
}

interface PasswordService { fun hash(password: String): String }

interface HikerFactory {
    fun create(email: String, dateOfBirth: LocalDate, personalInformation: PersonalInformation,
               passwordHash: String, waiverAcceptance: WaiverAcceptance): Hiker
}

/** Atomically save both aggregates, enforcing unique email and unused invitation.
 * False means a competing registration won and neither supplied change is saved.
 */
interface RegistrationRepository {
    fun register(hiker: Hiker, invitation: Invitation): Boolean
}

class RegistrationValidationService {
    fun isValid(info: RegisterHikerDto, today: LocalDate): Boolean {
        if (listOf(info.invitationCode, info.names, info.email, info.password, info.phone,
                info.homeAddress, info.emergencyContactName, info.emergencyContactPhone).any { it.isBlank() }) return false
        if (!info.waiverAccepted || info.dateOfBirth.isAfter(today)) return false
        return !info.dateOfBirth.plusYears(18).isAfter(today) ||
            (!info.guardianName.isNullOrBlank() && info.guardianWaiverAccepted == true)
    }
}

data class HikerRegistered(val hikerId: UUID, val personalInformation: PersonalInformation,
    val waiverAcceptance: WaiverAcceptance, val occurredAt: Instant) : DomainEvent
data class InvitationUsed(val code: String, val hikerId: UUID, val occurredAt: Instant) : DomainEvent
data class HikerPersonalInformationUpdated(val hikerId: UUID,
    val personalInformation: PersonalInformation, val occurredAt: Instant) : DomainEvent

data class RegistrationServices(val invitations: InvitationRepository, val factory: HikerFactory,
    val passwords: PasswordService, val registrations: RegistrationRepository,
    val validation: RegistrationValidationService = RegistrationValidationService())
