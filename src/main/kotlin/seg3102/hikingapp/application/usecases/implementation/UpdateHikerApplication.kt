package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.UpdateHikerCertificationDto
import seg3102.hikingapp.application.dtos.queries.UpdateHikerMembershipStatusDto
import seg3102.hikingapp.application.dtos.queries.UpdateHikerPersonalInformationDto
import seg3102.hikingapp.application.usecases.UpdateHiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation

/** Application command implementation of Update Hiker (level 1 diagrams 5.2, 5.3 and 5.4). */
class UpdateHikerApplication(private val hikerFacade: HikerFacade) : UpdateHiker {

    override fun updateHikerPersonalInformation(
        actor: AuthenticatedActor,
        hikerInfo: UpdateHikerPersonalInformationDto
    ): Boolean = hikerFacade.updatePersonalInformation(actor,
        PersonalInformation(
            hikerInfo.names, hikerInfo.phone, hikerInfo.homeAddress, hikerInfo.emergencyContactName,
            hikerInfo.emergencyContactPhone, hikerInfo.skillLevel))

    /** Diagram 5.3, level 1. */
    override fun updateHikerMembershipStatus(
        actor: AuthenticatedActor,
        membershipInfo: UpdateHikerMembershipStatusDto
    ): Boolean = hikerFacade.updateMembershipStatus(actor, membershipInfo.hikerId, membershipInfo.membershipStatus)

    /** Diagram 5.4, level 1. */
    override fun updateHikerCertification(
        actor: AuthenticatedActor,
        certificationInfo: UpdateHikerCertificationDto
    ): Boolean {
        val certification = LeaderCertification.create(
            certificationInfo.certificateNumber,
            certificationInfo.issueDate,
            certificationInfo.expiryDate
        )
        return hikerFacade.recordLeaderCertification(
            actor,
            certificationInfo.hikerId,
            certification,
            certificationInfo.organizerLevel
        )
    }
}
