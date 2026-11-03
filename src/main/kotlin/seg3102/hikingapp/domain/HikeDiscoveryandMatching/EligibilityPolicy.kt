package seg3102.hikingapp.domain.HikeDiscoveryandMatching

import seg3102.hikingapp.application.dtos.queries.SkillLevel

/** Domain service. D1 assumption 8: difficulty at most one level above the hiker's skill (lower is allowed). */
class EligibilityPolicy {
    /** A visitor has no skill level (null) and is never eligible. */
    fun isEligible(hikerSkill: SkillLevel?, difficulty: SkillLevel): Boolean =
        hikerSkill != null && difficulty.ordinal <= hikerSkill.ordinal + 1
}
