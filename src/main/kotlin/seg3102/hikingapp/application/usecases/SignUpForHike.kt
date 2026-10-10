package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import java.util.UUID

interface SignUpForHike {
    fun signUpForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto): UUID?
}
