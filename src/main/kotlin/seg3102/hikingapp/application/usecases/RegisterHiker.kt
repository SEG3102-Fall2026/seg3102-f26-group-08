package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import java.util.UUID

//receive this registration info and return the new hiker’s identifier if registration succeeds
interface RegisterHiker {
    fun registerHiker(hikerInfo: RegisterHikerDto): UUID?
}
