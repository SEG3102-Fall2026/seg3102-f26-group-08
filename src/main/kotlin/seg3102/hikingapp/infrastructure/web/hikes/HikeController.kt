package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.support.ServletUriComponentsBuilder
import seg3102.hikingapp.application.dtos.queries.CancelHikeDto
import seg3102.hikingapp.application.usecases.CancelHike
import seg3102.hikingapp.application.usecases.CreateHike
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Create Hike (organizer) and Cancel Hike (organizer of the hike, or administrator).
 * Role rules for SecurityConfig (Person 1):
 *   POST /api/hikes                  ORGANIZER
 *   GET  /api/hikes/organized        ORGANIZER
 *   POST /api/hikes/{hikeId}/cancel  ORGANIZER, ADMIN
 * Whether an organizer may cancel a particular hike is decided by HikeFacade, not here.
 */
@RestController
@RequestMapping("/api/hikes")
class HikeController(
    private val createHike: CreateHike,
    private val cancelHike: CancelHike,
    private val hikes: HikeFacade,
    private val views: HikeViewAssembler,
    private val actors: CurrentActorResolver,
    private val clock: Clock
) {
    @PostMapping
    fun create(@Valid @RequestBody body: CreateHikeRequest, request: HttpServletRequest): ResponseEntity<CreatedHikeResponse> {
        val actor = actors.require(request)
        val hikeId = createHike.createHike(actor, body.toDto()) ?: throw HikeRejectedException(CREATE_REJECTED)
        val location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(hikeId).toUri()
        return ResponseEntity.created(location).body(CreatedHikeResponse(hikeId))
    }

    @GetMapping("/organized")
    fun organized(request: HttpServletRequest): List<HikeSummaryResponse> =
        hikes.organizedBy(actors.require(request)).map(views::summary)

    @PostMapping("/{hikeId}/cancel")
    fun cancel(
        @PathVariable hikeId: UUID,
        @Valid @RequestBody body: CancelHikeRequest,
        request: HttpServletRequest
    ): HikeSummaryResponse {
        val actor = actors.require(request)
        val hike = hikes.findById(hikeId) ?: throw HikeNotFoundException(hikeId)
        if (!cancelHike.cancelHike(actor, CancelHikeDto(hikeId, body.reason!!.trim()))) {
            throw when {
                hike.status == HikeStatus.CANCELLED -> HikeConflictException("This hike is already cancelled.")
                !ZonedDateTime.now(clock).isBefore(hike.startTime) -> HikeConflictException("This hike has already started, so it can no longer be cancelled.")
                else -> HikeForbiddenException("Only the hike's organizer or an administrator can cancel it.")
            }
        }
        return views.summary(hikes.findById(hikeId)!!)
    }

    companion object {
        const val CREATE_REJECTED =
            "The hike could not be created. Check that your leader certification is valid on the hike date and " +
                "your organizer level is Advanced or higher, that the trail allows hiking and is in season on that date, " +
                "that the hike starts in the future, and that the registration deadline is before the start " +
                "and no more than 14 days before it."
    }
}

/**
 * Administrator view of every hike, used to cancel any of them through POST /api/hikes/{hikeId}/cancel.
 * Role rule for SecurityConfig (Person 1): GET /api/admin/hikes  ADMIN
 */
@RestController
@RequestMapping("/api/admin/hikes")
class AdminHikeController(
    private val hikes: HikeFacade,
    private val views: HikeViewAssembler,
    private val actors: CurrentActorResolver
) {
    @GetMapping
    fun all(request: HttpServletRequest): List<HikeSummaryResponse> {
        val all = hikes.allHikes(actors.require(request))
            ?: throw HikeForbiddenException("Only administrators can view all hikes.")
        return all.map(views::summary)
    }
}
