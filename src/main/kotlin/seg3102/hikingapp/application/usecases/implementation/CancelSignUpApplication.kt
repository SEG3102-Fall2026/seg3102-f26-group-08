package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.application.usecases.CancelSignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.CancelSignUpFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejectedException
import java.util.logging.Logger

class CancelSignUpApplication(
    private val cancelSignUpFacade: CancelSignUpFacade,
    private val emailService: SignUpEmailService
) : CancelSignUp {

    override fun cancelSignUp(
        actor: AuthenticatedActor,
        cancellationInfo: CancelSignUpDto
    ): Boolean = try {
        cancelRegistration(actor, cancellationInfo)
        true
    } catch (_: SignUpRejectedException) {
        false
    }

    override fun cancelRegistration(actor: AuthenticatedActor, cancellationInfo: CancelSignUpDto) {
        val cancellation = cancelSignUpFacade.cancelSignUp(actor, cancellationInfo.signUpId)

        // The cancellation and promotion are already saved: an email failure is logged and does not undo them.
        cancellation.promoted?.let { promoted ->
            try {
                emailService.sendPromotion(promoted.hikerId, promoted.hikeId)
            } catch (e: Exception) {
                logger.warning("Promotion email failed for sign-up ${promoted.id}: ${e.message}")
            }
        }
    }

    companion object {
        private val logger: Logger = Logger.getLogger(CancelSignUpApplication::class.java.name)
    }
}
