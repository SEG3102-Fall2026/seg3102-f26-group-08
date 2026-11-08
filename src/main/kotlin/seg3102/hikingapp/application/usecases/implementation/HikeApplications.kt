package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CancelHikeDto
import seg3102.hikingapp.application.dtos.queries.CloseHikeDto
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.application.usecases.CancelHike
import seg3102.hikingapp.application.usecases.CloseHike
import seg3102.hikingapp.application.usecases.CreateHike
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import java.util.UUID

class CreateHikeApplication(private val hikes: HikeFacade) : CreateHike {
    override fun createHike(actor: AuthenticatedActor, hikeInfo: CreateHikeDto): UUID? =
        hikes.create(actor, hikeInfo)
}

class CloseHikeApplication(private val hikes: HikeFacade) : CloseHike {
    override fun closeHike(hikeInfo: CloseHikeDto): Boolean = hikes.close(hikeInfo.hikeId)
}

class CancelHikeApplication(private val hikes: HikeFacade) : CancelHike {
    override fun cancelHike(actor: AuthenticatedActor, cancellationInfo: CancelHikeDto): Boolean =
        hikes.cancel(actor, cancellationInfo.hikeId, cancellationInfo.reason)
}
