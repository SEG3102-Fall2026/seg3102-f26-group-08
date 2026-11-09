package seg3102.hikingapp.contracts.signup

import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.stubs.RecordingSignUpEmailService
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Steps of cancel_sign_up.feature. Steps worded the same as in sign_up_for_hike.feature are in SignUpSteps;
 * "hike ... has registration deadline ..." and "no promotion email is attempted" are shared with the hike features.
 */
class CancelSignUpSteps : En {

    private val f get() = SignUpFixture.current

    private val alexSignUpId =
        UUID.fromString("20000000-0000-0000-0000-000000000001")

    private var selectedSignUpId: UUID? = null

    init {
        Given("hike {string} is full with capacity {int} and {int} confirmed sign-ups") {
                name: String, capacity: Int, confirmed: Int ->
            // The Background then adds Alex's confirmed sign-up, which fills the hike.
            f.addHike(
                name = name,
                capacity = capacity,
                confirmed = (confirmed - 1).coerceAtLeast(0)
            )
        }

        Given("sign-up {string} belongs to {string} and {string} and is CONFIRMED") {
                signUpId: String, hikerName: String, hikeName: String ->
            f.addSignUp(
                id = UUID.fromString(signUpId),
                hikerName = hikerName,
                hikeName = hikeName,
                status = SignUpStatus.CONFIRMED
            )
        }

        Given("the CancelSignUpDto has signUpId {string}") {
                signUpId: String ->
            selectedSignUpId = UUID.fromString(signUpId)
        }


        Given("{string} and {string} are waitlisted for {string} in that order") {
                firstName: String, secondName: String, hikeName: String ->
            f.setWaitlistOrder(hikeId(hikeName), listOf(firstName, secondName))
        }

        Given("hike {string} has no waitlisted sign-ups") {
                hikeName: String ->
            require(
                f.signUpsFor(hikeId(hikeName))
                    .none { it.status == SignUpStatus.WAITLISTED }
            ) {
                "Hike $hikeName already has waitlisted sign-ups"
            }
        }

        Given("hike {string} is open with capacity {int} and {int} confirmed sign-ups") { name: String, capacity: Int, confirmed: Int ->
            f.rebuildHike(hikeId(name), capacity = capacity)
            f.setConfirmed(hikeId(name), confirmed)
            assertEquals(HikeStatus.OPEN, f.hikeStatus(hikeId(name)))
        }

        Given("^hike \"([^\"]*)\" has status \"([^\"]*)\"$") { name: String, status: String ->
            f.setHikeStatus(hikeId(name), status)
        }

        Given("the {int} confirmed sign-ups belong to other hikers") { count: Int ->
            val hikeId = f.currentHikeId()
            f.setConfirmed(hikeId, count)
            val alex = f.hikerId("Alex")
            assertTrue(f.signUpsFor(hikeId).none { it.status == SignUpStatus.CONFIRMED && it.hikerId == alex })
        }

        When("the application command cancelSignUp is invoked with that actor and CancelSignUpDto") {
            val actor = f.currentActor()

            val signUpId = requireNotNull(selectedSignUpId) {
                "No sign-up ID has been selected"
            }
            f.hikeIds.keys.forEach { f.applySharedDeadline(it) }

            f.beforeCommand()
            val result = f.cancelApplication.cancelSignUp(
                actor,
                CancelSignUpDto(signUpId)
            )
            f.afterCommand()

            ScenarioContext.recordResult(result)
        }


        Then("Alex's sign-up becomes CANCELLED and remains associated with Alex and Ridge") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))

            assertEquals(SignUpStatus.CANCELLED, signUp.status)
            assertEquals(f.hikerId("Alex"), signUp.hikerId)
            assertEquals(f.hikeIds["Ridge"], signUp.hikeId)
        }

        Then("Bea's existing sign-up becomes CONFIRMED and remains associated with Bea and Ridge") {
            val beaId = f.hikerId("Bea")
            val hikeId = hikeId("Ridge")

            val signUp = assertNotNull(
                f.signUps.findActiveByHikerAndHike(beaId, hikeId)
            )

            assertEquals(SignUpStatus.CONFIRMED, signUp.status)
            assertEquals(beaId, signUp.hikerId)
            assertEquals(hikeId, signUp.hikeId)
            assertTrue(signUp.id in f.beforeState().signUps, "Bea's existing sign-up is promoted, not a new one")
        }

        Then("^(\\w+)'s original sign-up time is preserved$") { name: String ->
            val signUp = f.activeSignUp(name, hikeId("Ridge"))
            assertEquals(f.setupTimes[signUp.id], signUp.signedUpAt)
        }

        Then("Cam remains WAITLISTED at position {int}") {
                position: Int ->
            val signUp = f.activeSignUp("Cam", hikeId("Ridge"))

            assertEquals(SignUpStatus.WAITLISTED, signUp.status)
            assertEquals(position, signUp.waitlistPosition?.position)
        }

        Then("hike {string} remains full with {int} confirmed sign-ups") {
                hikeName: String, expectedCount: Int ->
            val hikeId = hikeId(hikeName)

            assertEquals(expectedCount, f.confirmedCount(hikeId))
            assertEquals(HikeStatus.FULL, f.hikeStatus(hikeId))
        }

        Then("an email notifying {word} of promotion is attempted") { name: String ->
            assertEquals(
                listOf(RecordingSignUpEmailService.Attempt(RecordingSignUpEmailService.PROMOTION, f.hikerId(name), hikeId("Ridge"))),
                f.emails.attempts
            )
        }

        Then("a lifecycle record for hike {string} stores the transition from {string} to {string}") { name: String, from: String, to: String ->
            SignUpSteps.assertTransition(hikeId(name), from, to)
        }

        Then("hike {string} has {int} confirmed sign-up and becomes open") { name: String, count: Int ->
            assertEquals(count, f.confirmedCount(hikeId(name)))
            assertEquals(HikeStatus.OPEN, f.hikeStatus(hikeId(name)))
        }

        Then("hike {string} becomes open") { name: String ->
            assertEquals(HikeStatus.FULL, f.beforeState().hikes[hikeId(name)]?.status)
            assertEquals(HikeStatus.OPEN, f.hikeStatus(hikeId(name)))
        }

        Then("hike {string} remains open with {int} confirmed sign-up") { name: String, count: Int ->
            assertEquals(count, f.confirmedCount(hikeId(name)))
            assertEquals(HikeStatus.OPEN, f.hikeStatus(hikeId(name)))
        }

        Then("no waitlisted sign-up is promoted") {
            f.beforeState().signUps.filterValues { it.status == SignUpStatus.WAITLISTED }.keys.forEach { id ->
                assertTrue(f.signUps.findById(id)?.status != SignUpStatus.CONFIRMED, "a waitlisted sign-up was promoted")
            }
            assertTrue(f.emails.promotions().isEmpty())
        }

        Then("Bea's sign-up remains CONFIRMED") {
            assertEquals(SignUpStatus.CONFIRMED, f.activeSignUp("Bea", hikeId("Ridge")).status)
        }

        Given("{string} is waitlisted for {string}") { name: String, hikeName: String ->
            val hikeId = hikeId(hikeName)
            f.setWaitlistOrder(hikeId, f.waitlistOrder(hikeId) + name)
        }

        Given("{string} is first on the waitlist for {string}") { name: String, hikeName: String ->
            val hikeId = hikeId(hikeName)
            require(f.waitlistOrder(hikeId).isEmpty()) { "The waitlist of $hikeName is not empty" }
            f.setWaitlistOrder(hikeId, listOf(name))
        }

        Given("Alex's sign-up is WAITLISTED") {
            f.addSignUp(
                id = alexSignUpId,
                hikerName = "Alex",
                hikeName = "Ridge",
                status = SignUpStatus.WAITLISTED,
                position = 1
            )
        }

        Given("Alex's sign-up is already CANCELLED") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))
            signUp.cancel()
            f.signUps.save(signUp)
        }

        Given("sign-up {string} does not exist") { signUpId: String ->
            val id = UUID.fromString(signUpId)
            f.signUps.records.remove(id)
            selectedSignUpId = id
        }

        Then("Alex's sign-up becomes CANCELLED") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))
            assertEquals(SignUpStatus.CANCELLED, signUp.status)
        }

        Then("Alex remains CONFIRMED and Bea remains WAITLISTED") {
            val alex = assertNotNull(f.signUps.findById(alexSignUpId))
            val bea = f.activeSignUp("Bea", hikeId("Ridge"))

            assertEquals(SignUpStatus.CONFIRMED, alex.status)
            assertEquals(SignUpStatus.WAITLISTED, bea.status)
        }

        Then("Alex's sign-up remains CANCELLED") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))
            assertEquals(SignUpStatus.CANCELLED, signUp.status)
        }

        Then("hike {string} remains full") { hikeName: String ->
            assertEquals(HikeStatus.FULL, f.hikeStatus(hikeId(hikeName)))
        }
    }

    private fun hikeId(name: String): UUID {
        val id = requireNotNull(f.hikeIds[name]) { "Hike $name has not been created" }
        f.applySharedDeadline(name)
        return id
    }
}
