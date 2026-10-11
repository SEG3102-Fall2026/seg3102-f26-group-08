package seg3102.hikingapp.application.dtos.queries

import java.time.LocalDate
import java.util.UUID

data class UpdateHikerPersonalInformationDto(
    val names: String,
    val phone: String,
    val homeAddress: String,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel
)

data class UpdateHikerMembershipStatusDto(val hikerId: UUID, val membershipStatus: MembershipStatus)

data class UpdateHikerCertificationDto(
    val hikerId: UUID,
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: SkillLevel
)
