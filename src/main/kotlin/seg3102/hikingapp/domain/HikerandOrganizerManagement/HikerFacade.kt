package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import java.time.Clock
import java.util.UUID

/**
 * Facade of the Hiker and Organizer Management sub-domain.
 *
 * TEAM NOTE: registerHiker and updatePersonalInformation (Register Hiker and Update Personal Information)
 * are added here by their owner. Extra collaborators (InvitationRepository, HikerFactory, ...) are added to the
 * constructor, and the construction in the tests (see AdministrationFixture and BrowseHikesFixture) is updated.
 */
class HikerFacade(
    private val hikers: HikerRepository,
    private val administratorAuthority: AdministratorAuthority,
    private val hikerResolver: AuthenticatedHikerResolver,
    private val events: DomainEventEmitter,
    private val clock: Clock,
    private val registration: RegistrationServices? = null
) {
    fun registerHiker(info: RegisterHikerDto): UUID? {
        val services = checkNotNull(registration) { "Registration services are required" }
        val today = java.time.LocalDate.now(clock)
        if (!services.validation.isValid(info, today)) return null
        val invitation = services.invitations.findByCode(info.invitationCode) ?: return null
        if (invitation.used || hikers.findByEmail(info.email) != null) return null
        val now = clock.instant()
        val minor = info.dateOfBirth.plusYears(18).isAfter(today)
        val personal = PersonalInformation(info.names, info.phone, info.homeAddress,
            info.emergencyContactName, info.emergencyContactPhone, info.skillLevel)
        val waiver = WaiverAcceptance(now, if (minor) info.guardianName else null, if (minor) now else null)
        val hiker = services.factory.create(info.email, info.dateOfBirth, personal,
            services.passwords.hash(info.password), waiver)
        invitation.markUsed()
        if (!services.registrations.register(hiker, invitation)) return null
        events.emit(HikerRegistered(hiker.id, personal, waiver, now))
        events.emit(InvitationUsed(invitation.code, hiker.id, now))
        return hiker.id
    }

    fun updatePersonalInformation(actor: AuthenticatedActor, information: PersonalInformation): Boolean {
        val id = hikerResolver.resolve(actor) ?: return false
        val hiker = hikers.findById(id) ?: return false
        hiker.updatePersonalInformation(information)
        hikers.save(hiker)
        events.emit(HikerPersonalInformationUpdated(id, information, clock.instant()))
        return true
    }

    /** Diagram 5.3. False for a non-administrator or invalid session, and for an unknown target hiker. */
    fun updateMembershipStatus(actor: AuthenticatedActor, hikerId: UUID, newStatus: MembershipStatus): Boolean {
        if (!administratorAuthority.isAdministrator(actor)) return false
        val hiker = hikers.findById(hikerId) ?: return false

        val previousStatus = hiker.changeMembershipStatus(newStatus)
        hikers.save(hiker)
        events.emit(
            HikerMembershipStatusUpdated(
                hikerId = hiker.id,
                previousStatus = previousStatus,
                newStatus = newStatus,
                updatedBy = actor.subject,
                occurredAt = clock.instant()
            )
        )
        return true
    }

    /** Diagram 5.4. False for a non-administrator, a malformed certification or an unknown target hiker. */
    fun recordLeaderCertification(
        actor: AuthenticatedActor,
        hikerId: UUID,
        certification: LeaderCertification,
        organizerLevel: SkillLevel
    ): Boolean {
        if (!administratorAuthority.isAdministrator(actor)) return false
        if (!certification.isWellFormed()) return false
        val hiker = hikers.findById(hikerId) ?: return false

        hiker.recordCertification(certification, organizerLevel)
        hikers.save(hiker)
        events.emit(
            HikerCertificationRecorded(
                hikerId = hiker.id,
                certificateNumber = certification.certificateNumber,
                issueDate = certification.issueDate,
                expiryDate = certification.expiryDate,
                organizerLevel = organizerLevel,
                recordedBy = actor.subject,
                occurredAt = clock.instant()
            )
        )
        return true
    }

    /** Diagram 5.5, level 2 (resolving the skill). Null when the actor has no hiker account or the hiker is missing. */
    fun skillLevelOf(actor: AuthenticatedActor): SkillLevel? {
        val hikerId = hikerResolver.resolve(actor) ?: return null
        return hikers.findById(hikerId)?.skillLevel
    }
}
