package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.servlet.http.HttpServletRequest
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.usecases.ListMySignUps
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver

@RestController
@RequestMapping("/api/hikers/me/sign-ups")
class MySignUpsController(private val signUps: ListMySignUps, private val actors: CurrentActorResolver) {
    @GetMapping
    fun mine(request: HttpServletRequest) = signUps.listMySignUps(actors.require(request))
}
