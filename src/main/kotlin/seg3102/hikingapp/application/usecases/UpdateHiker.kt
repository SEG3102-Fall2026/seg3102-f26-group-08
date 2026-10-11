package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.*

interface UpdateHiker {
    fun updateHikerPersonalInformation(actor: AuthenticatedActor, hikerInfo: UpdateHikerPersonalInformationDto): Boolean

    fun updateHikerMembershipStatus(actor: AuthenticatedActor, membershipInfo: UpdateHikerMembershipStatusDto): Boolean

    fun updateHikerCertification(actor: AuthenticatedActor, certificationInfo: UpdateHikerCertificationDto): Boolean
}
