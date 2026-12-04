package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.application.usecases.CancelSignUp
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver
import java.util.UUID

@RestController
@RequestMapping("/api/sign-ups")
class CancelSignUpController(private val cancellations: CancelSignUp, private val actors: CurrentActorResolver) {
    @PostMapping("/{signUpId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun cancel(@PathVariable signUpId: UUID, request: HttpServletRequest) =
        cancellations.cancelRegistration(actors.require(request), CancelSignUpDto(signUpId))
}
