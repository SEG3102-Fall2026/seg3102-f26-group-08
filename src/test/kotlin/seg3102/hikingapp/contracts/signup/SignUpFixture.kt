package seg3102.hikingapp.contracts.signup

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.dtos.queries.SignUpForHikeDto
import seg3102.hikingapp.application.usecases.implementation.SignUpForHikeApplication
import seg3102.hikingapp.application.dtos.queries.CancelSignUpDto
import seg3102.hikingapp.application.usecases.implementation.CancelSignUpApplication
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.CancelSignUpFacade
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.WaitlistPosition
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.EligibilityPolicy
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListing
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeFactory
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.OrganizerResolver
import seg3102.hikingapp.domain.HikeManagement.TrailHikePolicy
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpFacade
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.stubs.InMemoryHikerRepository
import seg3102.hikingapp.stubs.InMemoryHikeListingRepository
import seg3102.hikingapp.stubs.InMemorySignUpRepository
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.StubAdministratorAuthority
import seg3102.hikingapp.stubs.StubAuthenticatedHikerResolver
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.UUID

class SignUpFixture {

    val signUps = InMemorySignUpRepository()
    val hikers = InMemoryHikerRepository()
    val listings = InMemoryHikeListingRepository()

    val resolver = StubAuthenticatedHikerResolver()
    val administratorAuthority = StubAdministratorAuthority()
    val events = RecordingDomainEventEmitter()

    var currentActor: AuthenticatedActor? = null
    var selectedHikeId: UUID? = null
    var resultId: UUID? = null

    val application
        get() = SignUpForHikeApplication(command)

    private val hikeRecords = linkedMapOf<UUID, Hike>()

    private val hikeRepository = object : HikeRepository {
        override fun findById(id: UUID): Hike? = hikeRecords[id]

        override fun save(hike: Hike) {
            hikeRecords[hike.id] = hike
        }
    }

    private val hikeFactory = object : HikeFactory {
        override fun create(
            info: seg3102.hikingapp.application.dtos.queries.CreateHikeDto,
            organizerId: UUID,
            startTime: ZonedDateTime,
            registrationDeadline: ZonedDateTime,
            createdAt: ZonedDateTime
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
        get() = CancelSignUpApplication(cancelCommand)

    val actors = linkedMapOf<String, AuthenticatedActor>()
    val hikerIds = linkedMapOf<String, UUID>()
    val hikeIds = linkedMapOf<String, UUID>()

    fun addHiker(
        name: String,
        subject: String,
        skill: SkillLevel = SkillLevel.BEGINNER,
        membership: MembershipStatus = MembershipStatus.ACTIVE
    ): UUID {
        val id = UUID.randomUUID()

        val hiker = Hiker(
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

        hikers.save(hiker)
        resolver.accounts[subject] = id

        actors[name] = AuthenticatedActor(subject)
        hikerIds[name] = id

        return id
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
            organizerId = UUID.randomUUID(),
            startTime = start,
            expectedDurationMinutes = 120,
            registrationDeadline = registrationDeadline,
            capacity = capacity
        )

        // Create actual confirmed sign-up records.
        repeat(confirmed) {
            signUps.save(
                seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp(
                    id = UUID.randomUUID(),
                    hikeId = id,
                    hikerId = UUID.randomUUID(),
                    signedUpAt = ZonedDateTime.now(ScenarioContext.clock),
                    initialStatus = seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus.CONFIRMED
                )
            )
        }

        // Only mark the hike FULL when capacity is reached.
        if (confirmed >= capacity) {
            hike.markFull(
                ZonedDateTime.now(ScenarioContext.clock),
                "Test setup"
            )
        }

        hikeRepository.save(hike)

        listings.listings.add(
            HikeListing(
                hikeId = id,
                title = name,
                description = "Test hike",
                trailName = "Test trail",
                difficulty = difficulty,
                startTime = LocalDateTime.of(2026, 10, 12, 12, 0),
                expectedDurationMinutes = 120,
                registrationDeadline = LocalDateTime.of(2026, 10, 11, 12, 0),
                startingPoint = "Ottawa",
                organizerName = "Organizer",
                capacity = capacity,
                confirmedParticipants = confirmed,
                status = if (confirmed >= capacity)
                    seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingStatus.FULL
                else
                    seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingStatus.OPEN
            )
        )

        hikeIds[name] = id
        return id
    }

    fun signUpsFor(hikeId: UUID) = signUps.findByHikeId(hikeId)

    fun confirmedCount(hikeId: UUID) =
        signUps.countConfirmedByHikeId(hikeId)

    fun hikerId(name: String): UUID =
        requireNotNull(hikerIds[name]) { "Unknown hiker: $name" }

    fun hikeStatus(hikeId: UUID) =
        requireNotNull(hikeRepository.findById(hikeId)).status

    fun setupActor(subject: String, name: String) {
        val id = hikerIds[name] ?: addHiker(name, subject)

        resolver.accounts[subject] = id

        val actor = AuthenticatedActor(subject)
        actors[name] = actor
        currentActor = actor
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
            hikerId = hikerId(hikerName),
            signedUpAt = ZonedDateTime.now(ScenarioContext.clock),
            initialStatus = status,
            initialWaitlistPosition = position?.let { WaitlistPosition(it) }
        )

        signUps.save(signUp)

        // Mark the hike full if this sign-up fills its last available place.
        val hike = requireNotNull(hikeRepository.findById(hikeId))
        if (
            status == SignUpStatus.CONFIRMED &&
            signUps.countConfirmedByHikeId(hikeId) >= hike.capacity &&
            hike.status != seg3102.hikingapp.domain.HikeManagement.HikeStatus.FULL
        ) {
            hike.markFull(ZonedDateTime.now(ScenarioContext.clock), "Test setup")
            hikeRepository.save(hike)
        }

        return signUp
    }
}
