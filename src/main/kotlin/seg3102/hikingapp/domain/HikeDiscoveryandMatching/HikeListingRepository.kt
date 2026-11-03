package seg3102.hikingapp.domain.HikeDiscoveryandMatching

/** Domain-side port. Stubbed in the test sources until deliverable 3. */
interface HikeListingRepository {
    fun findAll(): List<HikeListing>
}
