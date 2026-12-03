package seg3102.hikingapp.infrastructure.web.hikers

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.PostMapping
import seg3102.hikingapp.application.dtos.queries.UpdateHikerCertificationDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification
import seg3102.hikingapp.application.dtos.queries.UpdateHikerMembershipStatusDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver

@RestController
@RequestMapping("/api/admin/hikers")
class AdminHikerController(
    private val hikers: HikerFacade,
    private val actors: CurrentActorResolver
) {

    @GetMapping
    fun getAllHikers(request: HttpServletRequest): List<HikerProfileResponse> {
        val actor = actors.require(request)

        val allHikers = hikers.allHikers(actor)
            ?: throw ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Only administrators can view all hikers."
            )

        return allHikers.map { HikerProfileResponse.from(it) }
    }

    @PutMapping("/membership-status")
    fun updateMembershipStatus(
        request: HttpServletRequest,
        @RequestBody information: UpdateHikerMembershipStatusDto
    ): HikerProfileResponse {
        val actor = actors.require(request)

        val updated = hikers.updateMembershipStatus(
            actor,
            information.hikerId,
            information.membershipStatus
        )

        if (!updated) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Hiker not found or membership status could not be updated."
            )
        }

        val hiker = hikers.allHikers(actor)
            ?.find { it.id == information.hikerId }
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Hiker not found."
            )

        return HikerProfileResponse.from(hiker)
    }

    @PostMapping("/certification")
    fun recordCertification(
        request: HttpServletRequest,
        @RequestBody information: UpdateHikerCertificationDto
    ): HikerProfileResponse {
        val actor = actors.require(request)

        val certification = LeaderCertification.create(
            information.certificateNumber,
            information.issueDate,
            information.expiryDate
        )

        val recorded = hikers.recordLeaderCertification(
            actor,
            information.hikerId,
            certification,
            information.organizerLevel
        )

        if (!recorded) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Certification could not be recorded. Check the hiker and certification details."
            )
        }

        val hiker = hikers.allHikers(actor)
            ?.find { it.id == information.hikerId }
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Hiker not found."
            )

        return HikerProfileResponse.from(hiker)
    }
}
