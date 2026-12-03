package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto

interface CancelSignUp {
    fun cancelSignUp(actor: AuthenticatedActor, cancellationInfo: CancelSignUpDto): Boolean
    fun cancelRegistration(actor: AuthenticatedActor, cancellationInfo: CancelSignUpDto)
}
