package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Value object of the Hiker aggregate: the profile fields a hiker may edit. */
data class PersonalInformation(
    val names: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)

/** Value object of the Hiker aggregate. Guardian fields are null for adults. */
data class WaiverAcceptance(
    val acceptedAt: Instant,
    val guardianName: String? = null,
    val guardianAcceptedAt: Instant? = null
)

/**
 * Entity and aggregate root. Identity is the id.
 *
 * TEAM NOTE (Register Hiker / Update Personal Information): this class holds the state and the behaviour
 * needed by Update Membership Status, Record Leader Certification and Browse Hikes. Add the behaviour of your
 * own use cases here (for example updatePersonalInformation) and add a HikerFactory next to it.
 * The mutable state has a private setter so it can only change through behaviour methods.
 */
class Hiker(
    val id: UUID,
    val email: String,
    val dateOfBirth: LocalDate,
    personalInformation: PersonalInformation,
    val passwordHash: String,
    val waiverAcceptance: WaiverAcceptance,
    membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    certification: LeaderCertification? = null,
    organizerLevel: SkillLevel? = null
) {
    var personalInformation: PersonalInformation = personalInformation
        private set

    var membershipStatus: MembershipStatus = membershipStatus
        private set

    var certification: LeaderCertification? = certification
        private set

    var organizerLevel: SkillLevel? = organizerLevel
        private set

    val skillLevel: SkillLevel
        get() = personalInformation.skillLevel

    /** Diagram 5.3: returns the previous status so the facade can describe the change in the event. */
    fun changeMembershipStatus(newStatus: MembershipStatus): MembershipStatus {
        val previous = membershipStatus
        membershipStatus = newStatus
        return previous
    }

    /** Diagram 5.4: replaces any earlier certification and organizer level. */
    fun recordCertification(newCertification: LeaderCertification, newOrganizerLevel: SkillLevel) {
        certification = newCertification
        organizerLevel = newOrganizerLevel
    }

    /** A hiker with a recorded certification and organizer level is an organizer. */
    fun isOrganizer(): Boolean = certification != null && organizerLevel != null

    /** D1 assumption 5: only ACTIVE membership allows new sign-ups. */
    fun isActiveMember(): Boolean = membershipStatus == MembershipStatus.ACTIVE

    override fun equals(other: Any?): Boolean = other is Hiker && other.id == id

    override fun hashCode(): Int = id.hashCode()
}
