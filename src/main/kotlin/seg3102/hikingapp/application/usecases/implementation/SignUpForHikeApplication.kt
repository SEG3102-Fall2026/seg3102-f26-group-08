package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.usecases.SignUpForHike
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpFacade
import java.util.UUID

class SignUpForHikeApplication(
    private val signUpFacade: SignUpFacade
) : SignUpForHike {

    override fun signUpForHike(
        actor: AuthenticatedActor,
        signUpInfo: SignUpForHikeDto
    ): UUID? {
        return signUpFacade.signUpForHike(actor, signUpInfo)
    }
}