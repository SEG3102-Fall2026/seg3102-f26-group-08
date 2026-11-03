package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.BrowseHikeResultDto
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto
import seg3102.hikingapp.application.usecases.BrowseHikes
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.BrowsedHike
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeDiscoveryFacade
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeSearchCriteria
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade

/** Application command implementation of Browse Hikes (diagram 5.5, level 1). */
class BrowseHikesApplication(
    private val hikerFacade: HikerFacade,
    private val hikeDiscoveryFacade: HikeDiscoveryFacade
) : BrowseHikes {

    override fun browseHikes(query: BrowseHikesDto): List<BrowseHikeResultDto> {
        val skillLevel = query.actor?.let { hikerFacade.skillLevelOf(it) }
        val criteria = HikeSearchCriteria(query.trailName, query.startDate, query.difficulty)
        return hikeDiscoveryFacade.browse(criteria, skillLevel).map { toResult(it) }
    }

    private fun toResult(browsed: BrowsedHike): BrowseHikeResultDto {
        val listing = browsed.listing
        return BrowseHikeResultDto(
            hikeId = listing.hikeId,
            title = listing.title,
            description = listing.description,
            trailName = listing.trailName,
            difficulty = listing.difficulty,
            startTime = listing.startTime,
            expectedDurationMinutes = listing.expectedDurationMinutes,
            registrationDeadline = listing.registrationDeadline,
            startingPoint = listing.startingPoint,
            organizerName = listing.organizerName,
            remainingSpots = listing.remainingSpots(),
            eligible = browsed.eligible
        )
    }
}
