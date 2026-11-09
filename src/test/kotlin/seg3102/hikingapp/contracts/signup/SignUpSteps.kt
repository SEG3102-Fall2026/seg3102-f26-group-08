package seg3102.hikingapp.contracts.signup

import io.cucumber.java8.En
import io.cucumber.java8.Scenario
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.implementation.CancelSignUpApplication
import seg3102.hikingapp.application.usecases.implementation.SignUpForHikeApplication
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleAction
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.WaitlistPosition
import seg3102.hikingapp.stubs.RecordingSignUpEmailService
import java.util.UUID
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Steps of sign_up_for_hike.feature, and the steps worded the same in sign_up_for_hike.feature and
 * cancel_sign_up.feature (waitlist order, membership, email failure, unchanged state, lifecycle records).
 */
class SignUpSteps : En {

    private val f get() = SignUpFixture.current

    private var earlierSignUpId: UUID? = null
    private var existingSignUpId: UUID? = null

    // The application layer logs email failures; these loggers are captured for "the notification failure is logged".
    private val loggers = listOf(
        Logger.getLogger(SignUpForHikeApplication::class.java.name),
        Logger.getLogger(CancelSignUpApplication::class.java.name)
    )
    private val warnings = mutableListOf<LogRecord>()
    private val logCapture = object : Handler() {
        override fun publish(record: LogRecord) {
            if (record.level.intValue() >= Level.WARNING.intValue()) warnings.add(record)
        }
        override fun flush() {}
        override fun close() {}
    }

    init {
        Before { _: Scenario ->
            SignUpFixture.reset()
            loggers.forEach { it.addHandler(logCapture) }
        }
        After { _: Scenario -> loggers.forEach { it.removeHandler(logCapture) } }

        // ---- Background ----

        Given("hiker {string} has ACTIVE membership and BEGINNER skill") { name: String ->
            f.changeHiker(name, SkillLevel.BEGINNER, MembershipStatus.ACTIVE)
        }

        Given(
            "hike {string} has difficulty {string}, status {string}, capacity {int} and {int} confirmed sign-ups"
        ) { id: String, difficulty: String, status: String, capacity: Int, confirmed: Int ->
            val hikeId = UUID.fromString(id)

            f.addHike(
                name = id,
                id = hikeId,
                capacity = capacity,
                confirmed = confirmed,
                difficulty = difficultyLevel(difficulty)
            )
            f.setHikeStatus(hikeId, status)
        }

        Given("that hike has registration deadline {string}") { deadline: String ->
            val hikeId = f.currentHikeId()
            if (!f.hike(hikeId).registrationDeadline.isEqual(f.parse(deadline))) {
                f.rebuildHike(hikeId, registrationDeadline = f.parse(deadline))
            }
        }

        Given("hiker {string} is not its organizer and has no active sign-up for it") { name: String ->
            val hikeId = f.currentHikeId()
            val hikerId = f.ensureHiker(name)
            assertTrue(f.hike(hikeId).organizerId != hikerId)
            assertNull(f.signUps.findActiveByHikerAndHike(hikerId, hikeId))
        }

        Given("the SignUpForHikeDto has hikeId {string}") { id: String ->
            f.selectedHikeId = UUID.fromString(id)
        }

        When("the application command signUpForHike is invoked with that actor and SignUpForHikeDto") {
            val actor = f.currentActor()
            val hikeId = f.currentHikeId()

            f.beforeCommand()
            f.resultId = f.application.signUpForHike(
                actor,
                SignUpForHikeDto(hikeId)
            )
            f.afterCommand()
        }

        // ---- Arrange ----

        Given("^the hike has (\\d+) confirmed sign-ups?$") { count: Int ->
            f.setConfirmed(f.currentHikeId(), count)
        }

        Given("the hike is full with {int} confirmed sign-ups") { count: Int ->
            f.setConfirmed(f.currentHikeId(), count)
            assertEquals(HikeStatus.FULL, f.hikeStatus(f.currentHikeId()))
        }

        Given("{string} and {string} are waitlisted in that order") { first: String, second: String ->
            f.setWaitlistOrder(f.currentHikeId(), listOf(first, second))
        }

        Given("hiker {string} has an earlier CANCELLED sign-up for that hike") { name: String ->
            val signUp = SignUp(UUID.randomUUID(), f.currentHikeId(), f.ensureHiker(name), f.now().minusDays(1), SignUpStatus.CANCELLED)
            f.saveSignUp(signUp)
            earlierSignUpId = signUp.id
        }

        Given("^hiker \"([^\"]*)\" has (BEGINNER|INTERMEDIATE|ADVANCED|EXPERT) skill$") { name: String, skill: String ->
            f.changeHiker(name, skill = SkillLevel.valueOf(skill))
        }

        Given("the hike has difficulty {string}") { difficulty: String ->
            f.changeDifficulty(f.currentHikeId(), difficultyLevel(difficulty))
        }

        // Used by both features.
        Given("^hiker \"([^\"]*)\" has (ACTIVE|EXPIRED|SUSPENDED) membership$") { name: String, membership: String ->
            f.changeHiker(name, membership = MembershipStatus.valueOf(membership))
        }

        Given("^hiker \"([^\"]*)\" already has a (CONFIRMED|WAITLISTED) sign-up for that hike$") { name: String, status: String ->
            val hikeId = f.currentHikeId()
            val signUp = if (status == "CONFIRMED") {
                SignUp(UUID.randomUUID(), hikeId, f.ensureHiker(name), f.now().minusHours(1), SignUpStatus.CONFIRMED)
            } else {
                val position = f.signUpsFor(hikeId).count { it.status == SignUpStatus.WAITLISTED } + 1
                SignUp(UUID.randomUUID(), hikeId, f.ensureHiker(name), f.now().minusHours(1), SignUpStatus.WAITLISTED, WaitlistPosition(position))
            }
            f.saveSignUp(signUp)
            existingSignUpId = signUp.id
        }

        Given("hiker {string} is the organizer of that hike") { name: String ->
            f.rebuildHike(f.currentHikeId(), organizerId = f.ensureHiker(name))
        }

        // Used by both features: the registration deadline has passed but the hike has not been closed.
        Given("the scheduled Close Hike action has not yet run") {
            val hikeId = f.currentHikeId()
            assertTrue(f.hikeStatus(hikeId) == HikeStatus.OPEN || f.hikeStatus(hikeId) == HikeStatus.FULL)
            assertFalse(f.now().isBefore(f.hike(hikeId).registrationDeadline), "the deadline has passed")
        }

        // Given before the command, Then after it.
        Given("^the hike status is \"([^\"]*)\"$") { status: String ->
            if (f.invoked) {
                assertEquals(status.uppercase(), f.hikeStatus(f.currentHikeId()).name)
            } else {
                f.setHikeStatus(f.currentHikeId(), status)
            }
        }

        Given("^the hike has status \"([^\"]*)\" and (\\d+) confirmed sign-ups$") { status: String, count: Int ->
            f.setConfirmed(f.currentHikeId(), count)
            assertEquals(status.uppercase(), f.hikeStatus(f.currentHikeId()).name)
        }

        // Used by both features.
        Given("the email service will fail on the next attempt") {
            f.emails.failNextAttempt = true
        }

        // Used by both features. Given before the command, Then after it.
        Given("the waitlist order is {string}") { order: String ->
            val names = order.split(",").map { it.trim() }
            if (f.invoked) {
                assertEquals(names, f.waitlistOrder(f.currentHikeId()))
            } else {
                f.setWaitlistOrder(f.currentHikeId(), names)
            }
        }

        // ---- Outcomes ----

        Then("^a new (CONFIRMED|WAITLISTED) sign-up is created with a returned UUID$") { status: String ->
            val signUp = createdSignUp()
            assertEquals(SignUpStatus.valueOf(status), signUp.status)
        }

        Then("the sign-up is associated with hiker {string} and the selected hike") { name: String ->
            val signUp = createdSignUp()
            assertEquals(f.hikerId(name), signUp.hikerId)
            assertEquals(f.currentHikeId(), signUp.hikeId)
        }

        Then("^(?:its|the new) sign-up time is \"([^\"]*)\"$") { time: String ->
            assertEquals(f.parse(time).toInstant(), createdSignUp().signedUpAt.toInstant())
        }

        Then("^the hike has (\\d+) confirmed sign-ups? and status \"([^\"]*)\"$") { count: Int, status: String ->
            val hikeId = f.currentHikeId()
            assertEquals(count, f.confirmedCount(hikeId))
            assertEquals(status.uppercase(), f.hikeStatus(hikeId).name)
        }

        Then("the hike remains full with {int} confirmed sign-ups") { count: Int ->
            assertEquals(count, f.confirmedCount(f.currentHikeId()))
            assertEquals(HikeStatus.FULL, f.hikeStatus(f.currentHikeId()))
        }

        Then("the hike remains open with {int} confirmed sign-up") { count: Int ->
            assertEquals(count, f.confirmedCount(f.currentHikeId()))
            assertEquals(HikeStatus.OPEN, f.hikeStatus(f.currentHikeId()))
        }

        Then("a lifecycle record for the selected hike stores the transition from {string} to {string}") { from: String, to: String ->
            assertTransition(f.currentHikeId(), from, to)
        }

        // Used by both features ("cancelling" appears in cancel_sign_up).
        Then("^that lifecycle record identifies (?:cancelling )?authenticated hiker \"([^\"]*)\" with actor subject \"([^\"]*)\" as its performer$") { name: String, subject: String ->
            assertEquals(subject, f.hike(f.currentHikeId()).lifecycleRecords.last().performer)
            assertEquals(f.hikerId(name), f.resolver.resolve(AuthenticatedActor(subject)))
        }

        Then("an email confirming the sign-up is attempted to hiker {string}") { name: String ->
            assertEquals(
                listOf(RecordingSignUpEmailService.Attempt(RecordingSignUpEmailService.CONFIRMATION, f.hikerId(name), f.currentHikeId())),
                f.emails.attempts
            )
        }

        Then("an email giving waitlist position {int} is attempted to hiker {string}") { position: Int, name: String ->
            assertWaitlistEmail(position, f.hikerId(name))
        }

        Then("an email giving waitlist position {int} is attempted") { position: Int ->
            assertWaitlistEmail(position, createdSignUp().hikerId)
        }

        Then("a new WAITLISTED sign-up is created for {string} at position {int}") { name: String, position: Int ->
            val signUp = createdSignUp()
            assertEquals(SignUpStatus.WAITLISTED, signUp.status)
            assertEquals(f.hikerId(name), signUp.hikerId)
            assertEquals(position, signUp.waitlistPosition?.position)
        }

        Then("the earlier sign-up remains CANCELLED") {
            val earlier = assertNotNull(f.signUps.findById(assertNotNull(earlierSignUpId)))
            assertEquals(SignUpStatus.CANCELLED, earlier.status)
            assertTrue(earlier.id != f.resultId)
        }

        Then("^the sign-up is confirmed and associated with (\\w+)$") { name: String ->
            val signUp = createdSignUp()
            assertEquals(SignUpStatus.CONFIRMED, signUp.status)
            assertEquals(f.hikerId(name), signUp.hikerId)
        }

        Then("the sign-up is rejected without changing state") {
            assertNull(f.resultId)
            assertStateUnchanged()
        }

        Then("sign-up is rejected with a null result") { assertNull(f.resultId) }

        Then("no sign-up is created and hike state is unchanged") { assertStateUnchanged() }

        Then("the existing sign-up and hike state are unchanged") {
            assertStateUnchanged()
            assertTrue(f.signUps.findById(assertNotNull(existingSignUpId)) != null)
        }

        Then("no sign-up is created and the organizer occupies no participant place") {
            assertStateUnchanged()
            val hike = f.hike(f.currentHikeId())
            assertNull(f.signUps.findActiveByHikerAndHike(hike.organizerId, hike.id))
        }

        // Used by both features.
        Then("all sign-ups and hike state are unchanged") { assertStateUnchanged() }

        Then("no result email is attempted") { assertEquals(emptyList(), f.emails.attempts) }

        Then("^the created sign-up remains (CONFIRMED|WAITLISTED) and its UUID is returned$") { status: String ->
            assertEquals(SignUpStatus.valueOf(status), createdSignUp().status)
        }

        // Used by both features.
        Then("the notification failure is logged") {
            assertEquals(1, f.emails.attempts.size, "one email was attempted")
            assertTrue(warnings.isNotEmpty(), "the email failure must be logged")
        }
    }

    /** The sign-up whose id the command returned; it must be new. */
    private fun createdSignUp(): SignUp {
        val id = assertNotNull(f.resultId, "Expected a sign-up UUID, but the result was null")
        assertFalse(id in f.beforeState().signUps, "The returned UUID must identify a new sign-up")
        return assertNotNull(f.signUps.findById(id), "The returned UUID must identify a stored sign-up")
    }

    private fun assertStateUnchanged() {
        val before = f.beforeState()
        val after = f.snapshot()
        assertEquals(before.signUps, after.signUps, "No sign-up may be created or changed")
        assertEquals(before.hikes, after.hikes, "The hike state may not change")
    }

    private fun assertWaitlistEmail(position: Int, hikerId: UUID) {
        assertEquals(
            listOf(RecordingSignUpEmailService.Attempt(RecordingSignUpEmailService.WAITLIST_POSITION, hikerId, f.currentHikeId(), position)),
            f.emails.attempts
        )
    }

    private fun difficultyLevel(difficulty: String) = when (difficulty.lowercase()) {
        "easy" -> SkillLevel.BEGINNER
        "moderate" -> SkillLevel.INTERMEDIATE
        "difficult" -> SkillLevel.ADVANCED
        "most difficult" -> SkillLevel.EXPERT
        else -> error("Unknown hike difficulty: $difficulty")
    }

    companion object {
        /** Checks that the command added a lifecycle record for the given status change. */
        fun assertTransition(hikeId: UUID, from: String, to: String) {
            val f = SignUpFixture.current
            val expected = when (from.lowercase() to to.lowercase()) {
                "open" to "full" -> HikeLifecycleAction.MARKED_FULL
                "full" to "open" -> HikeLifecycleAction.REOPENED
                else -> error("Unsupported transition $from -> $to")
            }
            val before = assertNotNull(f.beforeState().hikes[hikeId])
            val hike = f.hike(hikeId)
            assertEquals(from.uppercase(), before.status.name)
            assertEquals(to.uppercase(), hike.status.name)
            assertEquals(before.lifecycle.size + 1, hike.lifecycleRecords.size, "one lifecycle record is added")
            assertEquals(expected, hike.lifecycleRecords.last().action)
        }
    }
}
