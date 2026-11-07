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
    /** Generate a fresh UUID, hash the supplied password, and build the ACTIVE aggregate and value objects. */
    fun create(hikerInfo: RegisterHikerDto, now: ZonedDateTime): Hiker
}

/** Transaction boundary shared by HikerRepository and InvitationRepository.
 * Reads/checks and both saves in the block must be isolated from competing registrations.
 * Return only after commit; roll back both repositories on any exception (including commit failure).
 * Production adapters must enforce unique email and single invitation use under concurrency.
 */
interface RegistrationTransaction {
    fun <T> atomic(operation: () -> T): T
}

class RegistrationValidationService {
    fun validate(info: RegisterHikerDto, invitation: Invitation?, emailExists: Boolean, today: LocalDate): Boolean {
        if (invitation == null || invitation.used || emailExists) return false
        if (listOf(info.invitationCode, info.names, info.email, info.password, info.phone,
                info.homeAddress, info.emergencyContactName, info.emergencyContactPhone).any { it.isBlank() }) return false
        if (!info.waiverAccepted) return false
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
    val transaction: RegistrationTransaction,
    val validation: RegistrationValidationService = RegistrationValidationService())
