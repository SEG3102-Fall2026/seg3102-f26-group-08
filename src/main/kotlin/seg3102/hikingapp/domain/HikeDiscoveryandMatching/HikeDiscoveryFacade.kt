package seg3102.hikingapp.domain.HikeDiscoveryandMatching

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import java.time.Clock
import java.time.LocalDateTime

/** Facade of the Hike Discovery and Matching sub-domain (diagram 5.5, level 2: searching and flagging eligibility). */
class HikeDiscoveryFacade(
    private val listings: HikeListingRepository,
    private val eligibilityPolicy: EligibilityPolicy,
    private val clock: Clock
) {
    /**
     * Browsable listings that match the criteria, sorted by start time (ties keep repository order),
     * each flagged with the eligibility of [hikerSkill] (null for a visitor). Non-eligible hikes stay listed.
     */
    fun browse(criteria: HikeSearchCriteria, hikerSkill: SkillLevel?): List<BrowsedHike> {
        val now = LocalDateTime.now(clock)
        return listings.findAll()
            .filter { it.isBrowsable(now) && criteria.matches(it) }
            .sortedWith(compareBy<HikeListing> { it.startTime })
            .map { BrowsedHike(it, eligibilityPolicy.isEligible(hikerSkill, it.difficulty)) }
    }
}
