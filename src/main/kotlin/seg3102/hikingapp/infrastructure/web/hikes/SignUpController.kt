package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.usecases.SignUpForHike
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver
import java.util.UUID

@RestController
@RequestMapping("/api/hikes")
class SignUpController(private val signUps: SignUpForHike, private val actors: CurrentActorResolver) {
    @PostMapping("/{hikeId}/sign-ups")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@PathVariable hikeId: UUID, request: HttpServletRequest) =
        signUps.registerForHike(actors.require(request), SignUpForHikeDto(hikeId))
}
