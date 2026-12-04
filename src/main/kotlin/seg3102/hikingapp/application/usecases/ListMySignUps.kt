package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MySignUpDto

interface ListMySignUps {
    fun listMySignUps(actor: AuthenticatedActor): List<MySignUpDto>
}
