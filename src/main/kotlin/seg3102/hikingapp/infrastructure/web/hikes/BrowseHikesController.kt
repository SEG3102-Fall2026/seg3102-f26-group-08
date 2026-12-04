package seg3102.hikingapp.infrastructure.web.hikes

import jakarta.servlet.http.HttpServletRequest
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.BrowseHikes
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/hikes")
class BrowseHikesController(private val browseHikes: BrowseHikes, private val actors: CurrentActorResolver) {
    @GetMapping
    fun browse(
        @RequestParam(required = false) trailName: String?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate?,
        @RequestParam(required = false) difficulty: SkillLevel?,
        request: HttpServletRequest
    ) = browseHikes.browseHikes(BrowseHikesDto(trailName, startDate, difficulty, actors.current(request)))

    @GetMapping("/{hikeId}")
    fun details(@PathVariable hikeId: UUID, request: HttpServletRequest) =
        browseHikes.hikeDetails(hikeId, actors.current(request)) ?: throw HikeNotFoundException(hikeId)
}
