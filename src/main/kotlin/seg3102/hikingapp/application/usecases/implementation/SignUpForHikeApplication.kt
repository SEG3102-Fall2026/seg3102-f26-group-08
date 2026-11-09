package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.application.usecases.SignUpForHike
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.util.UUID
import java.util.logging.Logger

class SignUpForHikeApplication(
    private val signUpFacade: SignUpFacade,
    private val emailService: SignUpEmailService
) : SignUpForHike {

    override fun signUpForHike(
        actor: AuthenticatedActor,
        signUpInfo: SignUpForHikeDto
    ): UUID? {
        val signUpId = signUpFacade.signUpForHike(actor, signUpInfo) ?: return null
        val signUp = signUpFacade.findSignUp(signUpId) ?: return signUpId

        // The sign-up is already saved: an email failure is logged and does not undo it.
        try {
            val position = signUp.waitlistPosition
            if (signUp.status == SignUpStatus.WAITLISTED && position != null) {
                emailService.sendWaitlistPosition(signUp.hikerId, signUp.hikeId, position.position)
            } else {
                emailService.sendSignUpConfirmation(signUp.hikerId, signUp.hikeId)
            }
        } catch (e: Exception) {
            logger.warning("Sign-up result email failed for sign-up $signUpId: ${e.message}")
        }
        return signUpId
    }

    companion object {
        private val logger: Logger = Logger.getLogger(SignUpForHikeApplication::class.java.name)
    }
}
