package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.BrowseHikeResultDto
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto
import java.util.UUID

interface BrowseHikes {
    fun browseHikes(query: BrowseHikesDto): List<BrowseHikeResultDto>
    fun hikeDetails(hikeId: UUID, actor: AuthenticatedActor?): BrowseHikeResultDto?
}
