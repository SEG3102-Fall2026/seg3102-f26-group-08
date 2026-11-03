package seg3102.hikingapp.domain.HikeDiscoveryandMatching

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.LocalDate

/**
 * Value object. Every criterion is optional and criteria are combined with AND.
 * D1 assumption 15: trail matching is partial and case-insensitive, date matching is exact.
 */
data class HikeSearchCriteria(
    val trailName: String? = null,
    val startDate: LocalDate? = null,
    val difficulty: SkillLevel? = null
) {
    fun matches(listing: HikeListing): Boolean {
        val trailOk = trailName.isNullOrBlank() || listing.trailName.contains(trailName.trim(), ignoreCase = true)
        val dateOk = startDate == null || listing.startTime.toLocalDate() == startDate
        val difficultyOk = difficulty == null || listing.difficulty == difficulty
        return trailOk && dateOk && difficultyOk
    }
}
