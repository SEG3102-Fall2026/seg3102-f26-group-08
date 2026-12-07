package seg3102.hikingapp.application.usecases

import seg3102.hikingapp.application.dtos.queries.HikeJobInfoDto
import java.util.UUID

interface GetHikeJobInfo {
    /** Null when no hike has this id. */
    fun hikeJobInfo(hikeId: UUID): HikeJobInfoDto?
}