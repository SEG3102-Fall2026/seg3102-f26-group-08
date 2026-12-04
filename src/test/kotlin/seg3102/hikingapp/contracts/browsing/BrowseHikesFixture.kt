package seg3102.hikingapp.contracts.browsing

import seg3102.hikingapp.application.dtos.queries.BrowseHikeResultDto
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.BrowseHikes
import seg3102.hikingapp.application.usecases.implementation.BrowseHikesApplication
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.EligibilityPolicy
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeDiscoveryFacade
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListing
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingStatus
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.stubs.InMemoryHikeListingRepository
import seg3102.hikingapp.stubs.InMemoryHikerRepository
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.StubAdministratorAuthority
import seg3102.hikingapp.stubs.StubAuthenticatedHikerResolver
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class BrowseHikesFixture {
    // Replaced by the clock step of the Background before the command is first built.
    var clock: Clock = Clock.fixed(Instant.parse("2026-10-10T16:00:00Z"), ZoneId.of("America/Toronto"))

    val hikers = InMemoryHikerRepository()
    val resolver = StubAuthenticatedHikerResolver()
    val listings = InMemoryHikeListingRepository()

    var dto = BrowseHikesDto()
    var results: List<BrowseHikeResultDto> = emptyList()

    /** Built on first use so that it sees the clock chosen by the Background. */
    val command: BrowseHikes by lazy {
        val hikerFacade = HikerFacade(hikers, StubAdministratorAuthority(), resolver, RecordingDomainEventEmitter(), clock)
        BrowseHikesApplication(hikerFacade, HikeDiscoveryFacade(listings, EligibilityPolicy(), clock))
    }

    fun addListing(title: String, trailName: String, difficulty: SkillLevel, startDate: LocalDate, status: HikeListingStatus) {
        val startTime = startDate.atTime(9, 0)
        val capacity = if (status == HikeListingStatus.FULL) 5 else 10
        val confirmed = if (status == HikeListingStatus.FULL) 5 else 4
        listings.listings.add(
            HikeListing(
                hikeId = UUID.nameUUIDFromBytes(title.toByteArray()),
                title = title,
                description = "Description of $title",
                trailName = trailName,
                difficulty = difficulty,
                startTime = startTime,
                expectedDurationMinutes = 120,
                registrationDeadline = startTime.minusDays(1),
                startingPoint = "45.4215,-75.6972",
                organizerName = "Bea",
                capacity = capacity,
                confirmedParticipants = confirmed,
                status = status,
                trailId = UUID.nameUUIDFromBytes(trailName.toByteArray())
            )
        )
    }

    fun seedHiker(subject: String, skill: SkillLevel) {
        val id = UUID.nameUUIDFromBytes(subject.toByteArray())
        hikers.save(
            Hiker(
                id = id,
                email = "$subject@example.com",
                dateOfBirth = LocalDate.parse("2000-10-10"),
                personalInformation = PersonalInformation("Alex", "613-555-0101", "10 Bank Street", "Sam", "613-555-0102", skill, LocalDate.parse("2000-10-10")),
                passwordHash = "hash-of-existing-password",
                waiverAcceptance = WaiverAcceptance(Instant.parse("2026-01-01T12:00:00Z"))
            )
        )
        resolver.accounts[subject] = id
    }
}
