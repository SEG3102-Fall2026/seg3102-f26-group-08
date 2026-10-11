package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import java.util.UUID

interface CreateHike {
    fun createHike(actor: AuthenticatedActor, hikeInfo: CreateHikeDto): UUID?
}
