package seg3102.hikingapp.contracts.browsing

import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.BrowseHikeResultDto
import seg3102.hikingapp.application.dtos.queries.BrowseHikesDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingStatus
import java.time.Clock
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Step definitions of browse_hikes.feature. The clock step is worded "the browse clock is ..." because
 * other features use "the application clock is ..." and Cucumber glue is global.
 */
class BrowseHikesSteps : En {
    private val f = BrowseHikesFixture()

    private fun titles(): List<String> = f.results.map { it.title }
    private fun result(title: String): BrowseHikeResultDto =
        assertNotNull(f.results.find { it.title == title }, "\"$title\" is missing from the results")

    init {
        // ---------------------------------------------------------------- background
        Given("the browse clock is {string} in {string}") { time: String, zone: String ->
            f.clock = Clock.fixed(OffsetDateTime.parse(time).toInstant(), ZoneId.of(zone))
        }
        Given("upcoming {word} hike {string} on trail {string} with difficulty {word} and start date {string}") { status: String, title: String, trail: String, difficulty: String, date: String ->
            f.addListing(title, trail, SkillLevel.valueOf(difficulty), LocalDate.parse(date), HikeListingStatus.valueOf(status.uppercase()))
        }
        Given("a cancelled hike {string} is not browseable") { title: String ->
            f.addListing(title, "Ridge Trail", SkillLevel.ADVANCED, LocalDate.parse("2026-11-10"), HikeListingStatus.CANCELLED)
        }

        // ---------------------------------------------------------------- givens
        Given("the BrowseHikesDto has no search criteria and no authenticated actor") {
            f.dto = BrowseHikesDto()
        }
        Given("the BrowseHikesDto trail name is {string}, start date is {string}, and difficulty is {word}") { trail: String, date: String, difficulty: String ->
            f.dto = BrowseHikesDto(trailName = trail, startDate = LocalDate.parse(date), difficulty = SkillLevel.valueOf(difficulty))
        }
        Given("authenticated actor subject {string} resolves to a hiker with {word} skill") { subject: String, skill: String ->
            f.seedHiker(subject, SkillLevel.valueOf(skill))
            f.dto = f.dto.copy(actor = AuthenticatedActor(subject))
        }
        Given("the BrowseHikesDto has that actor and no search criteria") {
            assertTrue(f.dto.actor != null, "the actor must be given first")
        }
        Given("the BrowseHikesDto has that actor") {
            assertTrue(f.dto.actor != null, "the actor must be given first")
        }

        // ---------------------------------------------------------------- when
        When("the application command browseHikes is invoked with BrowseHikesDto") {
            f.results = f.command.browseHikes(f.dto)
        }

        // ---------------------------------------------------------------- thens
        Then("the results include {string}, {string}, and {string} sorted by start time") { a: String, b: String, c: String ->
            assertEquals(listOf(a, b, c), titles())
            val startTimes = f.results.map { it.startTime }
            assertEquals(startTimes.sorted(), startTimes, "results must be sorted by start time")
        }
        Then("the results include {string}, {string}, and {string}") { a: String, b: String, c: String ->
            assertTrue(titles().containsAll(listOf(a, b, c)), "expected $a, $b and $c in ${titles()}")
        }
        Then("the results do not include {string}") { title: String ->
            assertFalse(title in titles())
        }
        Then("the full hike {string} shows {int} remaining spots") { title: String, spots: Int ->
            assertEquals(spots, result(title).remainingSpots)
        }
        Then("each result includes its eligibility flag") {
            assertTrue(f.results.isNotEmpty())
            // A visitor has no skill level, so no hike is flagged eligible (design decision).
            assertTrue(f.results.none { it.eligible })
        }
        Then("the results include only {string}") { title: String ->
            assertEquals(listOf(title), titles())
        }
        Then("trail name matching is case-insensitive and partial") {
            val expected = titles()
            assertTrue(expected.isNotEmpty())
            assertEquals(expected, f.command.browseHikes(f.dto.copy(trailName = "RIDGE")).map { it.title })
            assertEquals(expected, f.command.browseHikes(f.dto.copy(trailName = "idg")).map { it.title })
        }
        Then("{string} is marked eligible") { title: String ->
            assertTrue(result(title).eligible)
        }
        Then("{string} is marked not eligible") { title: String ->
            assertFalse(result(title).eligible)
        }
        Then("the results include hikes no more than one difficulty level above {word}") { skill: String ->
            val level = SkillLevel.valueOf(skill)
            val withinReach = f.listings.listings
                .filter { it.status == HikeListingStatus.OPEN || it.status == HikeListingStatus.FULL }
                .filter { it.difficulty.ordinal <= level.ordinal + 1 }
                .map { it.title }
            assertTrue(titles().containsAll(withinReach), "expected $withinReach in ${titles()}")
            f.results.forEach { assertEquals(it.difficulty.ordinal <= level.ordinal + 1, it.eligible, it.title) }
        }
    }
}
