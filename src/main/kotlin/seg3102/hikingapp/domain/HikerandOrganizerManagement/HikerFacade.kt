package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import java.time.Clock
import java.util.UUID

/**
 * Facade of the Hiker and Organizer Management sub-domain.
 *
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
        // All reads and writes share the transaction's isolation, including duplicate/reuse checks.
        val hiker = services.transaction.atomic {
            val invitation = services.invitations.findByCode(info.invitationCode)
            val emailExists = hikers.existsByEmail(info.email)
            val now = java.time.ZonedDateTime.now(clock)
            val valid = services.validation.validate(
                info, invitation, emailExists, now.toLocalDate()
            )
            if (!valid) {
                println("REGISTRATION DEBUG:")
                println("Invitation found: ${invitation != null}")
                println("Invitation used: ${invitation?.used}")
                println("Email already exists: $emailExists")
                println("Invitation code received: '${info.invitationCode}'")
                println("Waiver accepted: ${info.waiverAccepted}")
                println("Date of birth: ${info.dateOfBirth}")
                println("Today: ${now.toLocalDate()}")
                println("Guardian name provided: ${!info.guardianName.isNullOrBlank()}")
                println("Guardian waiver accepted: ${info.guardianWaiverAccepted}")
                return@atomic null
            }
            val newHiker = services.factory.create(info, now)
            hikers.save(newHiker)
            checkNotNull(invitation).markUsed()
            services.invitations.save(invitation)
            newHiker
        } ?: return null
        // atomic returns only after both saves have committed.
        val registeredAt = hiker.waiverAcceptance.acceptedAt.toInstant()
        events.emit(HikerRegistered(hiker.id, hiker.personalInformation, hiker.waiverAcceptance, registeredAt))
        events.emit(InvitationUsed(info.invitationCode, hiker.id, registeredAt))
        return hiker.id
    }

    fun updatePersonalInformation(actor: AuthenticatedActor,
        information: seg3102.hikingapp.application.dtos.queries.UpdateHikerPersonalInformationDto): Boolean {
        val id = hikerResolver.resolveValidHikerId(actor) ?: return false
        val hiker = hikers.findById(id) ?: return false
        // The diagrams/contracts specify no additional invalid-input rules for this typed DTO.
        hiker.updatePersonalInformation(information)
        hikers.save(hiker)
        events.emit(HikerPersonalInformationUpdated(id, hiker.personalInformation, clock.instant()))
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

    /**
     * Returns the hiker associated with a trusted actor.
     * Returns null when the session is invalid or the actor has no hiker account.
     */
    fun hikerFor(actor: AuthenticatedActor): Hiker? {
        val hikerId = hikerResolver.resolveValidHikerId(actor) ?: return null
        return hikers.findById(hikerId)
    }

    fun allHikers(actor: AuthenticatedActor): List<Hiker>? {
        if (!administratorAuthority.isAdministrator(actor)) return null
        return hikers.findAll()
    }
}
