package seg3102.hikingapp.infrastructure.web.hikers

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import seg3102.hikingapp.application.dtos.queries.UpdateHikerPersonalInformationDto
import seg3102.hikingapp.application.usecases.UpdateHiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver

@RestController
@RequestMapping("/api/hikers/me")
class HikerProfileController(
    private val hikers: HikerFacade,
    private val updateHiker: UpdateHiker,
    private val actors: CurrentActorResolver
) {

    @GetMapping
    fun getMyProfile(request: HttpServletRequest): HikerProfileResponse {
        val actor = actors.require(request)
        val hiker = hikers.hikerFor(actor)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Hiker profile not found.")

        return HikerProfileResponse.from(hiker)
    }

    @PutMapping
    fun updateMyProfile(
        request: HttpServletRequest,
        @RequestBody information: UpdateHikerPersonalInformationDto
    ): HikerProfileResponse {
        val actor = actors.require(request)

        val updated = updateHiker.updateHikerPersonalInformation(actor, information)

        if (!updated) {
            throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not allowed to update this profile."
            )
        }

        val hiker = hikers.hikerFor(actor)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Hiker profile not found.")

        return HikerProfileResponse.from(hiker)
    }
}