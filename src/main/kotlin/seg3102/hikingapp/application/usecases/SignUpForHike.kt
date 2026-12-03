package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.dtos.queries.HikeSignUpResultDto
import java.util.UUID

interface SignUpForHike {
    fun signUpForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto): UUID?
    fun registerForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto): HikeSignUpResultDto
}
