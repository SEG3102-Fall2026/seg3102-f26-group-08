
package seg3102.hikingapp.contracts.signup

import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class CancelSignUpSteps : En {

    private val f = SignUpFixture()

    private val alexSignUpId =
        UUID.fromString("20000000-0000-0000-0000-000000000001")

    private var selectedSignUpId: UUID? = null

    init {
        Given("the cancellation fixture authenticates subject {string} as hiker {string}") {
                subject: String, name: String ->
            f.setupActor(subject, name)
        }

        Given("hike {string} is full with capacity {int} and {int} confirmed sign-ups") {
                name: String, capacity: Int, confirmed: Int ->
            f.addHike(
                name = name,
                capacity = capacity,
                confirmed = (confirmed - 1).coerceAtLeast(0)
            )
        }

        Given("hike {string} has registration deadline {string}") {
                name: String, deadline: String ->
            require(f.hikeIds.containsKey(name)) {
                "Hike $name has not been created"
            }
            require(deadline == "2026-10-11T12:00:00-04:00") {
                "Unsupported fixture deadline: $deadline"
            }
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

            if (firstName !in f.hikerIds) {
                f.addHiker(firstName, "fixture-${firstName.lowercase()}")
            }

            if (secondName !in f.hikerIds) {
                f.addHiker(secondName, "fixture-${secondName.lowercase()}")
            }

            f.addSignUp(
                UUID.randomUUID(),
                firstName,
                hikeName,
                SignUpStatus.WAITLISTED,
                position = 1
            )

            f.addSignUp(
                UUID.randomUUID(),
                secondName,
                hikeName,
                SignUpStatus.WAITLISTED,
                position = 2
            )
        }

        Given("hike {string} has no waitlisted sign-ups") {
                hikeName: String ->
            require(
                f.signUpsFor(requireNotNull(f.hikeIds[hikeName]))
                    .none { it.status == SignUpStatus.WAITLISTED }
            ) {
                "Hike $hikeName already has waitlisted sign-ups"
            }
        }

        When("the application command cancelSignUp is invoked with that actor and CancelSignUpDto") {
            val actor = requireNotNull(f.currentActor) {
                "No authenticated actor has been configured"
            }

            val signUpId = requireNotNull(selectedSignUpId) {
                "No sign-up ID has been selected"
            }

            val result = f.cancelApplication.cancelSignUp(
                actor,
                CancelSignUpDto(signUpId)
            )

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
            val hikeId = requireNotNull(f.hikeIds["Ridge"])

            val signUp = assertNotNull(
                f.signUps.findActiveByHikerAndHike(beaId, hikeId)
            )

            assertEquals(SignUpStatus.CONFIRMED, signUp.status)
            assertEquals(beaId, signUp.hikerId)
            assertEquals(hikeId, signUp.hikeId)
        }

        Then("Cam remains WAITLISTED at position {int}") {
                position: Int ->
            val camId = f.hikerId("Cam")
            val hikeId = requireNotNull(f.hikeIds["Ridge"])

            val signUp = assertNotNull(
                f.signUps.findActiveByHikerAndHike(camId, hikeId)
            )

            assertEquals(SignUpStatus.WAITLISTED, signUp.status)
            assertEquals(position, signUp.waitlistPosition?.position)
        }

        Then("hike {string} remains full with {int} confirmed sign-ups") {
                hikeName: String, expectedCount: Int ->
            val hikeId = requireNotNull(f.hikeIds[hikeName])

            assertEquals(expectedCount, f.confirmedCount(hikeId))
            assertEquals(
                seg3102.hikingapp.domain.HikeManagement.HikeStatus.FULL,
                f.hikeStatus(hikeId)
            )
        }

        Given("{string} is waitlisted for {string}") { name: String, hikeName: String ->
            if (name !in f.hikerIds) {
                f.addHiker(name, "fixture-${name.lowercase()}")
            }

            val hikeId = requireNotNull(f.hikeIds[hikeName])
            val nextPosition = f.signUpsFor(hikeId)
                .mapNotNull { it.waitlistPosition?.position }
                .maxOrNull()?.plus(1) ?: 1

            f.addSignUp(
                id = UUID.randomUUID(),
                hikerName = name,
                hikeName = hikeName,
                status = SignUpStatus.WAITLISTED,
                position = nextPosition
            )
        }

        Given("{string} is first on the waitlist for {string}") { name: String, hikeName: String ->
            if (name !in f.hikerIds) {
                f.addHiker(name, "fixture-${name.lowercase()}")
            }

            f.addSignUp(
                id = UUID.randomUUID(),
                hikerName = name,
                hikeName = hikeName,
                status = SignUpStatus.WAITLISTED,
                position = 1
            )
        }

        Given("Alex's sign-up is WAITLISTED") {
            f.addSignUp(
                id = alexSignUpId,
                hikerName = "Alex",
                hikeName = "Ridge",
                status = SignUpStatus.WAITLISTED,
                position = 2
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

        Given("the cancellation fixture's authenticated session has expired") {
            val actor = requireNotNull(f.currentActor)
            f.resolver.expiredSessions.add(actor.subject)
        }

        Then("Alex's sign-up becomes CANCELLED") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))
            assertEquals(SignUpStatus.CANCELLED, signUp.status)
        }

        Then("Alex remains CONFIRMED and Bea remains WAITLISTED") {
            val hikeId = requireNotNull(f.hikeIds["Ridge"])

            val alex = assertNotNull(f.signUps.findById(alexSignUpId))
            val bea = assertNotNull(
                f.signUps.findActiveByHikerAndHike(f.hikerId("Bea"), hikeId)
            )

            assertEquals(SignUpStatus.CONFIRMED, alex.status)
            assertEquals(SignUpStatus.WAITLISTED, bea.status)
        }

        Then("the cancellation records remain unchanged") {
            val signUp = f.signUps.findById(alexSignUpId)
            assertNotNull(signUp)
            assertEquals(SignUpStatus.CONFIRMED, signUp.status)
        }

        Then("Alex's sign-up remains CANCELLED") {
            val signUp = assertNotNull(f.signUps.findById(alexSignUpId))
            assertEquals(SignUpStatus.CANCELLED, signUp.status)
        }

        Then("hike {string} remains full") { hikeName: String ->
            val hikeId = requireNotNull(f.hikeIds[hikeName])
            assertEquals(
                seg3102.hikingapp.domain.HikeManagement.HikeStatus.FULL,
                f.hikeStatus(hikeId)
            )
        }
    }
}