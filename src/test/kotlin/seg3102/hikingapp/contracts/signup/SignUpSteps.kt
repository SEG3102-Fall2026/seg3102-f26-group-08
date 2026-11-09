
package seg3102.hikingapp.contracts.signup

import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import java.time.Instant
import java.time.ZonedDateTime
import java.util.UUID

class SignUpSteps : En {

    private val f = SignUpFixture()

    init {
        Given("the sign-up fixture authenticates subject {string} as hiker {string}") {
                subject: String, name: String ->
            if (!f.hikerIds.containsKey(name)) {
                f.addHiker(name, subject)
            }
            f.currentActor = f.actors[name]
        }

        Given("hiker {string} has ACTIVE membership and BEGINNER skill") {
                name: String ->
            require(f.hikerIds.containsKey(name)) {
                "Hiker $name has not been created"
            }
        }

        Given(
            "hike {string} has difficulty {string}, status {string}, capacity {int} and {int} confirmed sign-ups"
        ) { id: String, difficulty: String, status: String, capacity: Int, confirmed: Int ->

            require(status.equals("open", ignoreCase = true)) {
                "This initial step implementation only supports open hikes; status was $status"
            }

            val skill = when (difficulty.lowercase()) {
                "easy" -> SkillLevel.BEGINNER
                "moderate" -> SkillLevel.INTERMEDIATE
                "difficult" -> SkillLevel.ADVANCED
                "most difficult" -> SkillLevel.EXPERT
                else -> error("Unknown hike difficulty: $difficulty")
            }

            val hikeId = UUID.fromString(id)

            f.addHike(
                name = id,
                id = hikeId,
                capacity = capacity,
                confirmed = confirmed,
                difficulty = skill
            )
        }

        Given("that hike has registration deadline {string}") {
                deadline: String ->
            // The fixture's default deadline matches the Background deadline:
            // 2026-10-11T12:00:00-04:00.
            require(deadline == "2026-10-11T12:00:00-04:00") {
                "Custom registration deadlines will be implemented in the next step"
            }
        }

        Given("hiker {string} is not its organizer and has no active sign-up for it") {
                name: String ->
            require(f.hikerIds.containsKey(name)) {
                "Hiker $name has not been created"
            }
        }

        Given("the SignUpForHikeDto has hikeId {string}") {
                id: String ->
            f.selectedHikeId = UUID.fromString(id)
        }

        When("the application command signUpForHike is invoked with that actor and SignUpForHikeDto") {
            val actor = requireNotNull(f.currentActor) {
                "No authenticated actor was configured"
            }
            val hikeId = requireNotNull(f.selectedHikeId) {
                "No hike ID was configured"
            }

            f.resultId = f.application.signUpForHike(
                actor,
                SignUpForHikeDto(hikeId)
            )
        }

        Then("the sign-up result is a UUID") {
            requireNotNull(f.resultId) {
                "Expected a sign-up UUID, but the result was null"
            }
        }

        Then("the sign-up is associated with hiker {string} and hike {string}") {
                hikerName: String, hikeId: String ->

            val signUpId = requireNotNull(f.resultId)
            val signUp = requireNotNull(f.signUps.findById(signUpId))

            check(signUp.hikerId == f.hikerId(hikerName))
            check(signUp.hikeId == UUID.fromString(hikeId))
        }

        Then("the sign-up status is CONFIRMED") {
            val signUp = requireNotNull(f.resultId?.let { f.signUps.findById(it) })
            check(signUp.status == SignUpStatus.CONFIRMED)
        }

        Then("the sign-up timestamp matches the application clock") {
            val signUp = requireNotNull(f.resultId?.let { f.signUps.findById(it) })
            val expected = ZonedDateTime.now(
                seg3102.hikingapp.contracts.shared.ScenarioContext.clock
            )

            check(signUp.signedUpAt.toInstant() == expected.toInstant())
        }

        Then("the hike has {int} confirmed sign-ups and status {string}") {
                expectedCount: Int, expectedStatus: String ->

            val hikeId = requireNotNull(f.selectedHikeId)

            check(f.confirmedCount(hikeId) == expectedCount)

            val actualStatus = f.hikeStatus(hikeId)
            check(actualStatus.name.equals(expectedStatus, ignoreCase = true))
        }
    }
}
