package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.shared.DomainEventEmitter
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
    private val clock: Clock
) {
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
