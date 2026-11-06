package seg3102.hikingapp.application.usecases.implementation
import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.application.usecases.RegisterHiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import java.util.UUID

class RegisterHikerApplication(private val hikerFacade: HikerFacade) : RegisterHiker {
    override fun registerHiker(hikerInfo: RegisterHikerDto): UUID? = hikerFacade.registerHiker(hikerInfo)
}
