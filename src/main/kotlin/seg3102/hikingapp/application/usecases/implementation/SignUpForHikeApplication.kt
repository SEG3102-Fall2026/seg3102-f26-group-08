package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.dtos.queries.HikeSignUpResultDto
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.application.usecases.SignUpForHike
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejectedException
import java.util.UUID
import java.util.logging.Logger

class SignUpForHikeApplication(
    private val signUpFacade: SignUpFacade,
    private val emailService: SignUpEmailService
) : SignUpForHike {

    override fun signUpForHike(
        actor: AuthenticatedActor,
        signUpInfo: SignUpForHikeDto
    ): UUID? = try {
        registerForHike(actor, signUpInfo).signUpId
    } catch (_: SignUpRejectedException) {
        null
    }

    override fun registerForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto): HikeSignUpResultDto {
        val signUp = signUpFacade.signUpForHike(actor, signUpInfo)

        // The sign-up is already saved: an email failure is logged and does not undo it.
        try {
            val position = signUp.waitlistPosition
            if (signUp.status == SignUpStatus.WAITLISTED && position != null) {
                emailService.sendWaitlistPosition(signUp.hikerId, signUp.hikeId, position.position)
            } else {
                emailService.sendSignUpConfirmation(signUp.hikerId, signUp.hikeId)
            }
        } catch (e: Exception) {
            logger.warning("Sign-up result email failed for sign-up ${signUp.id}: ${e.message}")
        }
        return HikeSignUpResultDto(signUp.id, signUp.hikeId, signUp.status.name, signUp.waitlistPosition?.position)
    }

    companion object {
        private val logger: Logger = Logger.getLogger(SignUpForHikeApplication::class.java.name)
    }
}
