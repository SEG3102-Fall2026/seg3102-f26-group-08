package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CancelHikeDto

interface CancelHike {
    fun cancelHike(actor: AuthenticatedActor, cancellationInfo: CancelHikeDto): Boolean
}
