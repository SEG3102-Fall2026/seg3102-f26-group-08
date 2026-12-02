package seg3102.hikingapp.infrastructure.web.hikers

import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import java.time.LocalDate

data class HikerProfileResponse(
    val id: String,
    val names: String,
    val email: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel,
    val membershipStatus: MembershipStatus,
    val isOrganizer: Boolean,
    val organizerLevel: SkillLevel?
) {
    companion object {
        fun from(hiker: Hiker) = HikerProfileResponse(
            id = hiker.id.toString(),
            names = hiker.personalInformation.names,
            email = hiker.email,
            phone = hiker.personalInformation.phone,
            homeAddress = hiker.personalInformation.homeAddress,
            dateOfBirth = hiker.dateOfBirth,
            emergencyContactName = hiker.personalInformation.emergencyContactName,
            emergencyContactPhone = hiker.personalInformation.emergencyContactPhone,
            skillLevel = hiker.skillLevel,
            membershipStatus = hiker.membershipStatus,
            isOrganizer = hiker.isOrganizer(),
            organizerLevel = hiker.organizerLevel
        )
    }
}