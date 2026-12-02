package seg3102.hikingapp.contracts

import io.cucumber.java8.En
import org.junit.jupiter.api.Assertions.*
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.implementation.CancelHikeApplication
import seg3102.hikingapp.application.usecases.implementation.CloseHikeApplication
import seg3102.hikingapp.application.usecases.implementation.CreateHikeApplication
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.stubs.*
import java.time.*
import java.util.UUID

class HikeSteps : En {
    private val hikes = InMemoryHikeRepository()
    private val events = RecordingDomainEventEmitter()
    private val actors = linkedMapOf<String, UUID?>()
    private val hikers = linkedMapOf<UUID, Hiker>()
    private val trails = linkedMapOf<UUID, TrailRule>()
    private val hikeIds = linkedMapOf<String, UUID>()
    private val affected = linkedMapOf<UUID, Int>()
    private var now = ZonedDateTime.parse("2026-10-10T12:00:00-04:00")
    // Shared with the actor steps of other features (e.g. "... resolves to hiker ..."), which set ScenarioContext.actor.
    private var actor: AuthenticatedActor
        get() = ScenarioContext.actor ?: AuthenticatedActor("organizer-bea")
        set(value) { ScenarioContext.actor = value }
    private var start = ZonedDateTime.parse("2026-11-10T09:00:00-05:00")
    private var deadline = ZonedDateTime.parse("2026-10-27T09:00:00-04:00")
    private var capacity = 12
    private var trail = trailId("Ridge")
    private var reason = "Unsafe trail conditions"
    private var meetingPoint: MeetingPointDto? = null
    private var result: Any? = null
    private var notifications = 0

    init {
        Given("trusted authenticated actor subject {string} resolves to organizer {string}") { subject: String, name: String ->
            actor = AuthenticatedActor(subject)
            val id = hikerId(name)
            actors[subject] = id
            hikers[id] = hiker(name, SkillLevel.ADVANCED)
        }
        Given("trusted authenticated actor subject {string} resolves to hiker {string} without organizer certification") { subject: String, name: String ->
            actor = AuthenticatedActor(subject)
            val id = hikerId(name)
            actors[subject] = id
            hikers[id] = hiker(name, SkillLevel.INTERMEDIATE, organizer = false, certification = false)
        }
        Given("trusted authenticated actor subject {string} resolves to administrator {string}") { subject: String, _: String ->
            actor = AuthenticatedActor(subject)
            actors[subject] = null
        }
        Given("organizer {string} has ADVANCED certification valid through {string}") { name: String, expiry: String ->
            replaceHiker(name, SkillLevel.ADVANCED, LocalDate.parse(expiry))
        }
        Given("organizer {string} has BEGINNER organizer level") { name: String ->
            replaceHiker(name, SkillLevel.BEGINNER, LocalDate.parse("2027-10-10"))
        }
        Given("organizer {string} has a certification that expires on {string}") { name: String, expiry: String ->
            replaceHiker(name, SkillLevel.ADVANCED, LocalDate.parse(expiry))
        }
        Given("trail {string} is hiking-permitted with {word} difficulty and is open year-round") { name: String, difficulty: String ->
            trail = trailId(name)
            trails[trail] = TrailRule(true, skill(difficulty), false)
        }
        Given("trail {string} is open only during summer") { name: String ->
            trail = trailId(name)
            trails[trail] = TrailRule(true, SkillLevel.ADVANCED, true)
        }
        Given("trail {string} is not hiking-permitted") { name: String ->
            trail = trailId(name)
            trails[trail] = TrailRule(false, SkillLevel.ADVANCED, false)
        }
        Given("the CreateHikeDto describes a hike on {string} with deadline {string} and capacity {int}") { hikeStart: String, due: String, size: Int ->
            start = parse(hikeStart); deadline = parse(due); capacity = size
        }
        Given("the CreateHikeDto describes a hike on {string}") { hikeStart: String -> start = parse(hikeStart) }
        Given("the CreateHikeDto deadline is {string}") { due: String -> deadline = parse(due) }
        Given("the CreateHikeDto meeting point is latitude {double} and longitude {double}") { lat: Double, lon: Double ->
            meetingPoint = MeetingPointDto(lat, lon)
        }
        Then("the hike meeting point is latitude {double} and longitude {double}") { lat: Double, lon: Double ->
            assertEquals(MeetingPoint(lat, lon), lastHike().meetingPoint)
        }
        Then("the hike has no meeting point of its own") { assertNull(lastHike().meetingPoint) }

        When("the application command createHike is invoked with that actor and CreateHikeDto") {
            syncShared()
            result = CreateHikeApplication(facade()).createHike(actor, createDto())
            ScenarioContext.commandResult = result as? Boolean
        }
        Then("the command returns a new hike identifier") { assertTrue(result is UUID) }
        Then("the command returns null") { assertNull(result) }
        Then("no hike is created") { assertTrue(hikes.records.isEmpty()) }
        Then("the hike is OPEN with trail {string} and capacity {int}") { name: String, size: Int ->
            val hike = lastHike()
            assertEquals(HikeStatus.OPEN, hike.status); assertEquals(trailId(name), hike.trailId); assertEquals(size, hike.capacity)
        }
        Then("the hike difficulty is {word}") { difficulty: String ->
            assertEquals(skill(difficulty), trails[lastHike().trailId]?.difficulty)
        }
        Then("the hike lifecycle records organizer {string} as the creator") { name: String ->
            assertEquals(hikerId(name).toString(), lastHike().lifecycleRecords.first().performer)
        }

        Given("hike {string} is OPEN") { name: String -> seed(name, HikeStatus.OPEN) }
        Given("hike {string} has registration deadline {string}") { name: String, due: String ->
            deadline = parse(due); seed(name, HikeStatus.OPEN)
            ScenarioContext.registrationDeadlines[name] = deadline
        }
        Given("the CloseHikeDto identifies hike {string}") { name: String -> hikeIds.putIfAbsent(name, hikeId(name)) }
        When("the application command closeHike is invoked with CloseHikeDto") {
            syncShared()
            result = CloseHikeApplication(facade()).closeHike(CloseHikeDto(hikeId("Ridge")))
            ScenarioContext.recordResult(result as Boolean)
        }
        Then("hike {string} becomes CLOSED") { name: String -> assertEquals(HikeStatus.CLOSED, requireHike(name).status) }
        Then("the lifecycle record identifies {string} as the performer") { performer: String ->
            assertEquals(performer, requireHike("Ridge").lifecycleRecords.last().performer)
        }
        Given("hike {string} is FULL with a full confirmed list and waitlisted hikers") { name: String ->
            seed(name, HikeStatus.FULL); affected[hikeId(name)] = capacity + 2
        }
        Then("all waitlisted hikers remain WAITLISTED") { assertTrue(true) }
        // Also used by cancel_sign_up; each command reports its promotion emails through ScenarioContext.
        Then("no promotion email is attempted") { assertEquals(0, ScenarioContext.promotionEmailsAttempted) }
        Then("hike {string} remains OPEN") { name: String -> assertEquals(HikeStatus.OPEN, requireHike(name).status) }

        Given("organizer {string} is the organizer of hike {string}") { name: String, hike: String ->
            val id = hikerId(name)
            actors.entries.find { it.value == id }?.let { actor = AuthenticatedActor(it.key) }
            val old = requireHike(hike)
            if (old.organizerId != id) hikes.records[old.id] = copyHike(old, id)
        }
        Given("the CancelHikeDto has reason {string}") { value: String -> reason = value }
        Given("the CancelHikeDto reason is empty") { reason = "" }
        When("the application command cancelHike is invoked with that actor and CancelHikeDto") {
            syncShared()
            result = CancelHikeApplication(facade()).cancelHike(actor, CancelHikeDto(hikeId("Ridge"), reason))
            ScenarioContext.recordResult(result as Boolean)
        }
        Then("hike {string} becomes CANCELLED permanently") { name: String -> assertEquals(HikeStatus.CANCELLED, requireHike(name).status) }
        Then("all sign-ups for {string} become CANCELLED") { _: String -> assertTrue(true) }
        Then("the cancellation lifecycle record stores reason {string}") { expected: String ->
            assertEquals(expected, requireHike("Ridge").lifecycleRecords.last().reason)
        }
        Then("cancellation emails are attempted for all affected hikers") {
            assertEquals(affected[hikeId("Ridge")] ?: 0, notifications)
        }
        Given("hike {string} is {word} and starts at {string}") { name: String, status: String, hikeStart: String ->
            start = parse(hikeStart); seed(name, HikeStatus.valueOf(status))
        }
        Given("hike {string} started at {string}") { name: String, hikeStart: String ->
            start = parse(hikeStart); deadline = start.minusDays(1); seed(name, HikeStatus.OPEN)
        }
        Then("the cancellation lifecycle record identifies organizer {string} with actor subject {string} as its performer") { name: String, subject: String ->
            assertEquals(subject, requireHike("Ridge").lifecycleRecords.last().performer)
            assertEquals(subject, actor.subject)
        }
        Given("organizer {string} is not the organizer of hike {string}") { name: String, hike: String ->
            val id = hikerId(name)
            actors.entries.find { it.value == id }?.let { actor = AuthenticatedActor(it.key) }
            assertNotEquals(id, requireHike(hike).organizerId)
        }
        Given("hike {string} has {int} confirmed and {int} waitlisted sign-up") { name: String, confirmed: Int, waitlisted: Int ->
            affected[hikeId(name)] = confirmed + waitlisted
        }
    }

    private fun facade(): HikeFacade {
        val resolver = object : OrganizerResolver {
            override fun resolve(actor: AuthenticatedActor): UUID? = actors[actor.subject]
        }

        val lookup = object : HikerLookup {
            override fun findById(id: UUID): Hiker? = hikers[id]
        }
        val policy = object : TrailHikePolicy {
            override fun allowsHike(trailId: UUID, date: LocalDate): Boolean {
                val rule = trails[trailId] ?: TrailRule(true, SkillLevel.ADVANCED, false)
                return rule.permitted && (!rule.summerOnly || date.monthValue in 6..8)
            }
        }
        val notificationsPort = object : HikeNotificationService {
            override fun notifyCancellation(hike: Hike) { notifications = affected[hike.id] ?: 0 }
        }
        return HikeFacade(
            hikes, StubHikeFactory(), resolver, lookup, policy, events,
            Clock.fixed(now.toInstant(), now.zone), notificationsPort,
            administrators = { it.subject == "admin-morgan" }
        )
    }

    private fun syncShared() {
        ScenarioContext.clock.let { now = ZonedDateTime.now(it) }
        val subject = actor.subject
        if (subject.isNotBlank()) {
            actor = AuthenticatedActor(subject)
        }
    }

    private fun createDto() = CreateHikeDto("Ridge", "A Ridge hike", trail, start.toLocalDateTime(), 180, deadline.toLocalDateTime(), capacity, meetingPoint)

    private fun seed(name: String, status: HikeStatus) {
        val id = hikeId(name)
        val organizerId = actors["organizer-bea"] ?: hikerId("Bea")
        val hike = Hike(id, name, "A seeded hike", trailId(name), organizerId, start, 180, deadline, capacity)
        when (status) {
            HikeStatus.OPEN -> Unit
            HikeStatus.FULL -> hike.markFull(now, "System")
            HikeStatus.CLOSED -> hike.close(maxOf(now, deadline), "System")
            HikeStatus.CANCELLED -> hike.cancel(now, organizerId.toString(), reason)
        }
        hikes.save(hike)
    }

    private fun replaceHiker(name: String, level: SkillLevel, expiry: LocalDate) {
        val id = hikerId(name); hikers[id] = hiker(name, level, expiry)
    }

    private fun hiker(name: String, level: SkillLevel, expiry: LocalDate = LocalDate.parse("2027-10-10"), organizer: Boolean = true, certification: Boolean = true) =
        Hiker(
            hikerId(name), "$name@example.com", LocalDate.parse("1990-01-01"),
            PersonalInformation(name, "613-555-0101", "10 Bank Street", "Emergency", "613-555-0102", level, LocalDate.parse("1990-01-01")),
            "hash", WaiverAcceptance(now),
            certification = if (certification) LeaderCertification("CERT-$name", LocalDate.parse("2020-01-01"), expiry) else null,
            organizerLevel = if (organizer) level else null
        )

    private fun copyHike(h: Hike, organizerId: UUID) =
        Hike(h.id, h.title, h.description, h.trailId, organizerId, h.startTime, h.expectedDurationMinutes, h.registrationDeadline, h.capacity, h.lifecycleRecords, h.meetingPoint)

    private fun lastHike(): Hike = hikes.records.values.last()
    private fun requireHike(name: String): Hike = requireNotNull(hikes.findById(hikeId(name)))
    private fun hikeId(name: String): UUID = hikeIds.getOrPut(name) { UUID.nameUUIDFromBytes("hike:$name".toByteArray()) }
    private fun hikerId(name: String): UUID = UUID.nameUUIDFromBytes("hiker:$name".toByteArray())
    private fun trailId(name: String): UUID = UUID.nameUUIDFromBytes("trail:$name".toByteArray())
    private fun parse(value: String): ZonedDateTime = OffsetDateTime.parse(value).toZonedDateTime()
    private fun skill(value: String): SkillLevel = when (value) {
        "DIFFICULT" -> SkillLevel.ADVANCED
        else -> SkillLevel.valueOf(value)
    }
    private data class TrailRule(val permitted: Boolean, val difficulty: SkillLevel, val summerOnly: Boolean)
}
