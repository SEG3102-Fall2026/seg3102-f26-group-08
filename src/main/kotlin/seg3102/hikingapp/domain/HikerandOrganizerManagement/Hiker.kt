package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.ZoneOffset
import seg3102.hikingapp.application.dtos.queries.UpdateHikerPersonalInformationDto
import java.util.UUID

/** Profile value object, including the birth date protected from profile updates. */
data class PersonalInformation(
    val names: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel,
    val dateOfBirth: LocalDate
)

/** Value object of the Hiker aggregate. Guardian fields are null for adults. */
data class WaiverAcceptance(
    val acceptedAt: ZonedDateTime,
    val guardianName: String? = null,
    val guardianAcceptedAt: ZonedDateTime? = null,
    val waiverAccepted: Boolean = true,
    val guardianWaiverAccepted: Boolean? = guardianAcceptedAt?.let { true }
) {
    /** Compatibility for existing administration/browsing callers using UTC instants. */
    constructor(acceptedAt: Instant, guardianName: String? = null, guardianAcceptedAt: Instant? = null) :
        this(acceptedAt.atZone(ZoneOffset.UTC), guardianName, guardianAcceptedAt?.atZone(ZoneOffset.UTC))
}

/**
 * Entity and aggregate root. Identity is the id.
 *
 */
class Hiker(
    val id: UUID,
    val email: String,
    dateOfBirth: LocalDate,
    personalInformation: PersonalInformation,
    val passwordHash: String,
    val waiverAcceptance: WaiverAcceptance,
    membershipStatus: MembershipStatus = MembershipStatus.ACTIVE,
    certification: LeaderCertification? = null,
    organizerLevel: SkillLevel? = null
) {
    var personalInformation: PersonalInformation = personalInformation.copy(dateOfBirth = dateOfBirth)
        private set

    var membershipStatus: MembershipStatus = membershipStatus
        private set

    var certification: LeaderCertification? = certification
        private set

    var organizerLevel: SkillLevel? = organizerLevel
        private set

    /** Compatibility accessor; birth date is held by PersonalInformation as in the class diagram. */
    val dateOfBirth: LocalDate
        get() = personalInformation.dateOfBirth

    val skillLevel: SkillLevel
        get() = personalInformation.skillLevel

    fun updatePersonalInformation(information: UpdateHikerPersonalInformationDto) {
        personalInformation = personalInformation.copy(
            names = information.names, phone = information.phone, homeAddress = information.homeAddress,
            emergencyContactName = information.emergencyContactName,
            emergencyContactPhone = information.emergencyContactPhone, skillLevel = information.skillLevel)
    }

    /** Class-diagram names; existing teammate methods remain compatible. */
    fun updateMembershipStatus(status: MembershipStatus): MembershipStatus = changeMembershipStatus(status)

    fun recordLeaderCertification(certification: LeaderCertification, level: SkillLevel) =
        recordCertification(certification, level)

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
