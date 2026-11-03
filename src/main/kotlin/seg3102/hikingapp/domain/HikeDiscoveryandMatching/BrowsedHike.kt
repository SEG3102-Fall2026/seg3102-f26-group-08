package seg3102.hikingapp.domain.HikeDiscoveryandMatching

/** Value object: one browse result and whether the signed-in hiker is eligible for it. */
data class BrowsedHike(val listing: HikeListing, val eligible: Boolean)
