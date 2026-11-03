package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.UpdateHikerCertificationDto
import seg3102.hikingapp.application.dtos.queries.UpdateHikerMembershipStatusDto
import seg3102.hikingapp.application.dtos.queries.UpdateHikerPersonalInformationDto
import seg3102.hikingapp.application.usecases.UpdateHiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification

/** Application command implementation of Update Hiker (level 1 diagrams 5.2, 5.3 and 5.4). */
class UpdateHikerApplication(private val hikerFacade: HikerFacade) : UpdateHiker {

    /**
     * TEAM NOTE: Update Personal Information (diagram 5.2) belongs to its owner. Replace this body with
     * the call to HikerFacade; the contract step bindings for it are in HikerContractFixture.
     */
    override fun updateHikerPersonalInformation(
        actor: AuthenticatedActor,
        hikerInfo: UpdateHikerPersonalInformationDto
    ): Boolean = TODO("Update Personal Information is implemented by its owner (diagram 5.2)")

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
