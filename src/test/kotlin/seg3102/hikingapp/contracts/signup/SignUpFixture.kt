package seg3102.hikingapp.contracts.signup

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.implementation.SignUpForHikeApplication
import seg3102.hikingapp.application.usecases.implementation.CancelSignUpApplication
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.CancelSignUpFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.WaitlistPosition
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.EligibilityPolicy
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListing
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingStatus
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeFactory
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleRecord
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikeManagement.OrganizerResolver
import seg3102.hikingapp.domain.HikeManagement.TrailHikePolicy
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpFacade
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.stubs.InMemoryHikerRepository
import seg3102.hikingapp.stubs.InMemoryHikeListingRepository
import seg3102.hikingapp.stubs.InMemorySignUpRepository
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.RecordingSignUpEmailService
import seg3102.hikingapp.stubs.StubAdministratorAuthority
import seg3102.hikingapp.stubs.StubAuthenticatedHikerResolver
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Fixture shared by the Sign Up for Hike and Cancel Sign-Up steps. Both features use some of the same step
 * wording ("the waitlist order is ...", "the email service will fail on the next attempt", ...), so one instance
 * per scenario is kept in [current] and replaced before every scenario.
 */
class SignUpFixture {

    val signUps = InMemorySignUpRepository()
    val hikers = InMemoryHikerRepository()
    val listings = InMemoryHikeListingRepository()

    val resolver = StubAuthenticatedHikerResolver()
    val administratorAuthority = StubAdministratorAuthority()
    val events = RecordingDomainEventEmitter()
    val emails = RecordingSignUpEmailService()

    /** Hike the scenario works on: the selected hike of sign-up, or "Ridge" in cancel sign-up. */
    var selectedHikeId: UUID? = null
    var resultId: UUID? = null

    /** True once the When step has run, so a step worded the same as a Given and a Then can tell which it is. */
    var invoked = false
    private var before: Snapshot? = null

    val application
        get() = SignUpForHikeApplication(command, emails)

    private val hikeRecords = linkedMapOf<UUID, Hike>()

    private val hikeRepository = object : HikeRepository {
        override fun findById(id: UUID): Hike? = hikeRecords[id]

        override fun save(hike: Hike) {
            hikeRecords[hike.id] = hike
        }

        override fun findAll(): List<Hike> = hikeRecords.values.toList()
    }

    private val hikeFactory = object : HikeFactory {
        override fun create(
            info: seg3102.hikingapp.application.dtos.queries.CreateHikeDto,
            organizerId: UUID,
            startTime: ZonedDateTime,
            registrationDeadline: ZonedDateTime,
            createdAt: ZonedDateTime,
            meetingPoint: seg3102.hikingapp.domain.HikeManagement.MeetingPoint?
        ): Hike {
            throw UnsupportedOperationException("Hike creation is not used in sign-up contracts")
        }
    }

    private val organizerResolver = object : OrganizerResolver {
        override fun resolve(actor: AuthenticatedActor): UUID? = null
    }

    private val hikeHikerLookup =
        object : seg3102.hikingapp.domain.HikeManagement.HikerLookup {
            override fun findById(id: UUID): Hiker? = hikers.findById(id)
        }

    private val trailPolicy = object : TrailHikePolicy {
        override fun allowsHike(trailId: UUID, date: LocalDate): Boolean = true
    }


    private val hikeFacade: HikeFacade
        get() = HikeFacade(
            hikes = hikeRepository,
            factory = hikeFactory,
            organizers = organizerResolver,
            hikerLookup = hikeHikerLookup,
            trails = trailPolicy,
            events = events,
            clock = ScenarioContext.clock
        )

    private val hikerFacade: HikerFacade
        get() = HikerFacade(
            hikers = hikers,
            administratorAuthority = administratorAuthority,
            hikerResolver = resolver,
            events = events,
            clock = ScenarioContext.clock
        )

    val command: SignUpFacade
        get() = SignUpFacade(
            signUps = signUps,
            hikers = hikerFacade,
            hikes = hikeFacade,
            listings = listings,
            eligibility = EligibilityPolicy(),
            clock = ScenarioContext.clock
        )

    private val cancelCommand: CancelSignUpFacade
        get() = CancelSignUpFacade(
            signUps = signUps,
            hikers = hikerFacade,
            hikes = hikeFacade,
            clock = ScenarioContext.clock
        )

    val cancelApplication: CancelSignUpApplication
        get() = CancelSignUpApplication(cancelCommand, emails)

    val actors = linkedMapOf<String, AuthenticatedActor>()
    val hikerIds = linkedMapOf<String, UUID>()
    val hikeIds = linkedMapOf<String, UUID>()

    /** Sign-up times recorded at setup, to check that a promotion keeps the original time. */
    val setupTimes = linkedMapOf<UUID, ZonedDateTime>()

    fun addHiker(
        name: String,
        subject: String,
        skill: SkillLevel = SkillLevel.BEGINNER,
        membership: MembershipStatus = MembershipStatus.ACTIVE
    ): UUID {
        val id = UUID.nameUUIDFromBytes("hiker:$name".toByteArray())

        hikers.save(buildHiker(id, name, skill, membership))
        resolver.accounts[subject] = id

        actors[name] = AuthenticatedActor(subject)
        hikerIds[name] = id

        return id
    }

    /** Returns the hiker's id, creating an ACTIVE BEGINNER hiker the first time the name is used. */
    fun ensureHiker(name: String): UUID =
        hikerIds[name] ?: addHiker(name, "fixture-${name.lowercase()}")

    /** Replaces the stored hiker with one that has the given skill and membership. */
    fun changeHiker(name: String, skill: SkillLevel? = null, membership: MembershipStatus? = null) {
        val current = requireNotNull(hikers.findById(ensureHiker(name)))
        hikers.save(
            buildHiker(
                current.id, name,
                skill ?: current.skillLevel,
                membership ?: current.membershipStatus
            )
        )
    }

    private fun buildHiker(id: UUID, name: String, skill: SkillLevel, membership: MembershipStatus) = Hiker(
        id = id,
        email = "${name.lowercase()}@example.com",
        dateOfBirth = LocalDate.of(2000, 1, 1),
        personalInformation = PersonalInformation(
            names = name,
            phone = "6135550100",
            homeAddress = "Ottawa",
            emergencyContactName = "Emergency Contact",
            emergencyContactPhone = "6135550101",
            skillLevel = skill,
            dateOfBirth = LocalDate.of(2000, 1, 1)
        ),
        passwordHash = "test-hash",
        waiverAcceptance = WaiverAcceptance(
            ZonedDateTime.now(ScenarioContext.clock)
        ),
        membershipStatus = membership
    )

    /**
     * The actor set by the shared "trusted authenticated actor subject ..." steps, mapped onto this fixture's
     * resolver: a hiker name gets an account here, an administrator gets none, and an expired session resolves to nothing.
     */
    fun currentActor(): AuthenticatedActor {
        val actor = requireNotNull(ScenarioContext.actor) { "No authenticated actor was configured" }
        ScenarioContext.actorHikerName?.let { name ->
            resolver.accounts[actor.subject] = ensureHiker(name)
            actors[name] = actor
        }
        if (ScenarioContext.sessionExpired) resolver.expiredSessions.add(actor.subject)
        return actor
    }

    fun addHike(
        name: String,
        id: UUID = UUID.randomUUID(),
        capacity: Int = 2,
        confirmed: Int = 0,
        difficulty: SkillLevel = SkillLevel.BEGINNER,
        deadline: String = "2026-10-11T12:00:00-04:00"
    ): UUID {
        val start = ZonedDateTime.parse("2026-10-12T12:00:00-04:00")
        val registrationDeadline = ZonedDateTime.parse(deadline)

        val hike = Hike(
            id = id,
            title = name,
            description = "Test hike",
            trailId = UUID.randomUUID(),
            organizerId = UUID.nameUUIDFromBytes("organizer:$name".toByteArray()),
            startTime = start,
            expectedDurationMinutes = 120,
            registrationDeadline = registrationDeadline,
            capacity = capacity
        )
        hikeRepository.save(hike)
        hikeIds[name] = id
        selectedHikeId = id

        listings.listings.add(
            HikeListing(
                hikeId = id,
                title = name,
                description = "Test hike",
                trailName = "Test trail",
                difficulty = difficulty,
                startTime = start.toLocalDateTime(),
                expectedDurationMinutes = 120,
                registrationDeadline = registrationDeadline.toLocalDateTime(),
                startingPoint = "Ottawa",
                organizerName = "Organizer",
                capacity = capacity,
                confirmedParticipants = confirmed,
                status = if (confirmed >= capacity) HikeListingStatus.FULL else HikeListingStatus.OPEN,
                trailId = hike.trailId
            )
        )

        // Create actual confirmed sign-up records; the hike becomes FULL when they fill it.
        setConfirmed(id, confirmed)
        return id
    }

    fun hike(hikeId: UUID): Hike = requireNotNull(hikeRepository.findById(hikeId)) { "Unknown hike $hikeId" }

    fun currentHikeId(): UUID = requireNotNull(selectedHikeId) { "No hike was configured" }

    /** Adds confirmed sign-ups of other hikers until the hike has [count], marking it FULL when that fills it. */
    fun setConfirmed(hikeId: UUID, count: Int) {
        require(confirmedCount(hikeId) <= count) { "The hike already has more than $count confirmed sign-ups" }
        while (confirmedCount(hikeId) < count) {
            saveSignUp(SignUp(UUID.randomUUID(), hikeId, UUID.randomUUID(), now(), SignUpStatus.CONFIRMED))
        }
        val hike = hike(hikeId)
        if (confirmedCount(hikeId) >= hike.capacity && hike.status == HikeStatus.OPEN) {
            hike.markFull(now(), "Test setup")
            hikeRepository.save(hike)
        }
    }

    /**
     * Rebuilds the hike with the same id and sign-ups but other attributes; used for setups the Hike entity
     * cannot reach through its own operations (a different capacity, organizer or dates). The hike starts OPEN.
     */
    fun rebuildHike(
        hikeId: UUID,
        capacity: Int? = null,
        organizerId: UUID? = null,
        startTime: ZonedDateTime? = null,
        registrationDeadline: ZonedDateTime? = null
    ): Hike {
        val old = hike(hikeId)
        val hike = Hike(
            old.id, old.title, old.description, old.trailId,
            organizerId ?: old.organizerId,
            startTime ?: old.startTime,
            old.expectedDurationMinutes,
            registrationDeadline ?: old.registrationDeadline,
            capacity ?: old.capacity,
            old.lifecycleRecords
        )
        hikeRepository.save(hike)
        return hike
    }

    /** Puts the hike in the given state ("open", "full", "closed", "cancelled" or "completed"). */
    fun setHikeStatus(hikeId: UUID, status: String) {
        when (status.lowercase()) {
            "open" -> check(hike(hikeId).status == HikeStatus.OPEN) { "Hike is ${hike(hikeId).status}" }
            "full" -> {
                setConfirmed(hikeId, hike(hikeId).capacity)
                check(hike(hikeId).status == HikeStatus.FULL)
            }
            "closed" -> {
                val hike = hike(hikeId)
                check(hike.close(hike.registrationDeadline, "System"))
                hikeRepository.save(hike)
            }
            "cancelled" -> {
                val hike = hike(hikeId)
                check(hike.cancel(now(), "Test setup", "Test cancellation"))
                hikeRepository.save(hike)
            }
            // HikeStatus has no COMPLETED value: a completed hike is one that already took place, so it was
            // closed at its deadline and its start time is in the past.
            "completed" -> {
                val start = now().minusDays(2)
                val hike = rebuildHike(hikeId, startTime = start, registrationDeadline = start.minusDays(1))
                check(hike.close(hike.registrationDeadline, "System"))
                hikeRepository.save(hike)
            }
            else -> error("Unknown hike status: $status")
        }
    }

    private val appliedDeadlines = mutableSetOf<String>()

    /**
     * Applies, once, a deadline given by the shared "hike ... has registration deadline ..." step (defined with the
     * hike steps), so later setup steps of the scenario can still change the hike's dates.
     */
    fun applySharedDeadline(name: String) {
        val deadline = ScenarioContext.registrationDeadlines[name] ?: return
        val hikeId = hikeIds[name] ?: return
        if (!appliedDeadlines.add(name)) return
        if (!hike(hikeId).registrationDeadline.isEqual(deadline)) {
            val wasFull = hike(hikeId).status == HikeStatus.FULL
            rebuildHike(hikeId, registrationDeadline = deadline)
            if (wasFull) setHikeStatus(hikeId, "full")
        }
    }

    fun changeDifficulty(hikeId: UUID, difficulty: SkillLevel) {
        val listing = listings.listings.first { it.hikeId == hikeId }
        listings.listings[listings.listings.indexOf(listing)] = listing.copy(difficulty = difficulty)
    }

    fun signUpsFor(hikeId: UUID) = signUps.findByHikeId(hikeId)

    fun confirmedCount(hikeId: UUID) =
        signUps.countConfirmedByHikeId(hikeId)

    fun hikerId(name: String): UUID =
        requireNotNull(hikerIds[name]) { "Unknown hiker: $name" }

    fun hikerName(id: UUID): String? = hikerIds.entries.firstOrNull { it.value == id }?.key

    fun hikeStatus(hikeId: UUID) = hike(hikeId).status

    fun activeSignUp(name: String, hikeId: UUID): SignUp =
        requireNotNull(signUps.findActiveByHikerAndHike(hikerId(name), hikeId)) { "$name has no active sign-up" }

    /** Waitlisted hikers of the hike, by position. */
    fun waitlistOrder(hikeId: UUID): List<String> = signUpsFor(hikeId)
        .filter { it.status == SignUpStatus.WAITLISTED }
        .sortedBy { requireNotNull(it.waitlistPosition).position }
        .map { hikerName(it.hikerId) ?: it.hikerId.toString() }

    /** Makes the waitlist of the hike exactly [names] in that order, reusing a hiker's existing waitlisted sign-up. */
    fun setWaitlistOrder(hikeId: UUID, names: List<String>) {
        names.forEachIndexed { index, name ->
            val existing = signUps.findActiveByHikerAndHike(ensureHiker(name), hikeId)
            if (existing != null && existing.status == SignUpStatus.WAITLISTED) {
                existing.updateWaitlistPosition(index + 1)
                signUps.save(existing)
            } else {
                check(existing == null) { "$name already has a ${existing?.status} sign-up" }
                saveSignUp(SignUp(UUID.randomUUID(), hikeId, hikerId(name), now(), SignUpStatus.WAITLISTED, WaitlistPosition(index + 1)))
            }
        }
    }

    fun addSignUp(
        id: UUID,
        hikerName: String,
        hikeName: String,
        status: SignUpStatus,
        position: Int? = null
    ): SignUp {
        val hikeId = requireNotNull(hikeIds[hikeName])

        val signUp = SignUp(
            id = id,
            hikeId = hikeId,
            hikerId = ensureHiker(hikerName),
            signedUpAt = now(),
            initialStatus = status,
            initialWaitlistPosition = position?.let { WaitlistPosition(it) }
        )

        saveSignUp(signUp)

        // Mark the hike full if this sign-up fills its last available place.
        if (status == SignUpStatus.CONFIRMED) setConfirmed(hikeId, confirmedCount(hikeId))

        return signUp
    }

    fun saveSignUp(signUp: SignUp) {
        signUps.save(signUp)
        setupTimes[signUp.id] = signUp.signedUpAt
    }

    fun now(): ZonedDateTime = ZonedDateTime.now(ScenarioContext.clock)

    fun parse(value: String): ZonedDateTime = OffsetDateTime.parse(value).toZonedDateTime()

    // ---- Snapshot used by the "unchanged" checks ----

    data class SignUpState(val hikerId: UUID, val hikeId: UUID, val status: SignUpStatus, val position: Int?, val signedUpAt: ZonedDateTime)
    data class HikeState(val status: HikeStatus, val capacity: Int, val lifecycle: List<HikeLifecycleRecord>)
    data class Snapshot(val signUps: Map<UUID, SignUpState>, val hikes: Map<UUID, HikeState>, val hikers: Map<UUID, String>)

    fun snapshot() = Snapshot(
        signUps.records.mapValues { (_, s) -> SignUpState(s.hikerId, s.hikeId, s.status, s.waitlistPosition?.position, s.signedUpAt) },
        hikeRecords.mapValues { (_, h) -> HikeState(h.status, h.capacity, h.lifecycleRecords) },
        hikers.records.mapValues { (_, h) -> "${h.membershipStatus} ${h.skillLevel}" }
    )

    /** Called by the When steps just before invoking the command. */
    fun beforeCommand() {
        before = snapshot()
        emails.attempts.clear()
        ScenarioContext.noChangeCheck = { assertNothingChanged() }
    }

    /** Called by the When steps just after invoking the command. */
    fun afterCommand() {
        invoked = true
        ScenarioContext.promotionEmailsAttempted = emails.promotions().size
    }

    fun beforeState(): Snapshot = requireNotNull(before) { "The command has not been invoked" }

    fun assertNothingChanged() {
        kotlin.test.assertEquals(beforeState(), snapshot(), "No domain record may change")
        kotlin.test.assertEquals(emptyList(), emails.attempts, "No notification may be attempted")
    }

    companion object {
        /** The fixture of the running scenario; replaced by [reset] before every scenario. */
        var current = SignUpFixture()
            private set

        fun reset() {
            current = SignUpFixture()
        }
    }
}
