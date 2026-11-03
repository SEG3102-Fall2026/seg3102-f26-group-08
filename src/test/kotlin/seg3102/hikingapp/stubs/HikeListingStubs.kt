package seg3102.hikingapp.stubs

import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListing
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingRepository

class InMemoryHikeListingRepository : HikeListingRepository {
    val listings: MutableList<HikeListing> = mutableListOf()

    override fun findAll(): List<HikeListing> = listings.toList()
}
