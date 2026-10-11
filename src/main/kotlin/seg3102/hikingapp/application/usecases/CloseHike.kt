package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.CloseHikeDto

interface CloseHike {
    fun closeHike(hikeInfo: CloseHikeDto): Boolean
}
