package seg3102.hikingapp.domain.Reporting

import java.util.UUID

/** Value object: what the report needs to know about one hike. hikeId is an id reference to Hike (Hike Management). */
data class HikeUsage(
    val hikeId: UUID,
    val cancelled: Boolean,
    val confirmedParticipants: Int
) {
    init {
        require(confirmedParticipants >= 0) { "confirmedParticipants cannot be negative" }
    }
}
