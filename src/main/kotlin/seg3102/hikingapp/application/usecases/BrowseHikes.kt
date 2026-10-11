package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.BrowseHikeResultDto
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto

interface BrowseHikes {
    fun browseHikes(query: BrowseHikesDto): List<BrowseHikeResultDto>
}
