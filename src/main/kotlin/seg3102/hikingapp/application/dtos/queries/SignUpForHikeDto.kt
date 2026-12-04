package seg3102.hikingapp.application.dtos.queries

import java.util.UUID

data class SignUpForHikeDto(val hikeId: UUID)

data class HikeSignUpResultDto(
    val signUpId: UUID,
    val hikeId: UUID,
    val status: String,
    val waitlistPosition: Int?
)
