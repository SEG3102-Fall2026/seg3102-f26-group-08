package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.application.usecases.CancelSignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.CancelSignUpFacade

class CancelSignUpApplication(
    private val cancelSignUpFacade: CancelSignUpFacade
) : CancelSignUp {

    override fun cancelSignUp(
        actor: AuthenticatedActor,
        cancellationInfo: CancelSignUpDto
    ): Boolean {
        return cancelSignUpFacade.cancelSignUp(
            actor,
            cancellationInfo.signUpId
        )
    }
}