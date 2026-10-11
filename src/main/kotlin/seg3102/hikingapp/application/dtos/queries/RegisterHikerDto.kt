package seg3102.hikingapp.application.dtos.queries

import java.time.LocalDate

data class RegisterHikerDto(
    val invitationCode: String,
    val names: String,
    val email: String,
    val password: String,
    val phone: String,
    val homeAddress: String,
    val dateOfBirth: LocalDate,
    val emergencyContactName: String,
    val emergencyContactPhone: String,
    val skillLevel: SkillLevel,
    val waiverAccepted: Boolean,
    val guardianName: String? = null, // can be null for adults
    val guardianWaiverAccepted: Boolean? = null
)
