package seg3102.hikingapp.infrastructure.fallback

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleAction
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleRecord
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.MeetingPoint
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AdministratorAuthority
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AuthenticatedHikerResolver
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.WaitlistPosition
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.TrailCatalog.TrailFactory
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import seg3102.hikingapp.infrastructure.registration.TemporaryRegistrationStore
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * TEMPORARY (Person 3). In-memory adapters so Create Hike, Cancel Hike and the trail picker can run
 * before the real adapters are merged. Every bean here is @ConditionalOnMissingBean: as soon as a teammate
 * adds a @Component/@Repository for the same port, theirs is used and this one is skipped.
 *
 * - HikeRepository, HikerRepository, SignUpRepository, TrailRepository, TrailFactory: Person 2 (PostgreSQL)
 * - AuthenticatedHikerResolver, AdministratorAuthority: Person 1 (Spring Security)
 * - SignUpEmailService: Person 5 (Mailtrap/SMTP)
 * - Trail data: Person 5 (NCC adapter). The three trails below are sample data only.
 *
 * Delete this file once all of those exist.
 */
@Configuration
class TemporaryInMemoryAdapters {

    @Bean
    @ConditionalOnMissingBean
    fun fallbackTrailRepository(): TrailRepository = object : TrailRepository {
        private val trails = ConcurrentHashMap(SampleData.trails.associateBy { it.id })
        override fun findById(id: UUID): Trail? = trails[id]
        override fun findAll(): List<Trail> = trails.values.sortedBy { it.name }
        override fun save(trail: Trail) { trails[trail.id] = trail }
    }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackTrailFactory(): TrailFactory = object : TrailFactory {
        override fun create(name: String, hikingPermitted: Boolean, difficulty: SkillLevel, openSeason: OpenSeason, route: Route) =
            Trail(UUID.randomUUID(), name, hikingPermitted, difficulty, openSeason, route)
    }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackHikerRepository(
        clock: Clock,
        store: TemporaryRegistrationStore
    ): HikerRepository {
        SampleData.hikers(clock).forEach { hiker ->
            store.hikers.putIfAbsent(hiker.id, hiker)
        }

        return object : HikerRepository {
            override fun findById(id: UUID): Hiker? =
                store.hikers[id]

            override fun findAll(): List<Hiker> =
                store.hikers.values.toList()

            override fun findByEmail(email: String): Hiker? =
                store.hikers.values.find {
                    it.email.equals(email, ignoreCase = true)
                }

            override fun existsByEmail(email: String): Boolean =
                store.hikers.values.any {
                    it.email.equals(email, ignoreCase = true)
                }

            override fun save(hiker: Hiker) {
                store.hikers[hiker.id] = hiker
            }
        }
    }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackHikeRepository(clock: Clock): HikeRepository = object : HikeRepository {
        private val hikes = ConcurrentHashMap(SampleData.hikes(clock).associateBy { it.id })
        override fun findById(id: UUID): Hike? = hikes[id]
        override fun save(hike: Hike) { hikes[hike.id] = hike }
        override fun findAll(): List<Hike> = hikes.values.toList()
    }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackSignUpRepository(clock: Clock): SignUpRepository = object : SignUpRepository {
        private val signUps = ConcurrentHashMap(SampleData.signUps(clock).associateBy { it.id })
        override fun findById(id: UUID): SignUp? = signUps[id]
        override fun findByHikeId(hikeId: UUID): List<SignUp> = signUps.values.filter { it.hikeId == hikeId }
        override fun findActiveByHikerAndHike(hikerId: UUID, hikeId: UUID): SignUp? =
            signUps.values.find { it.hikerId == hikerId && it.hikeId == hikeId && it.status != SignUpStatus.CANCELLED }
        override fun save(signUp: SignUp) { signUps[signUp.id] = signUp }
    }

    /** The actor subject is the account email, matching what Spring Security's username will be. */
    @Bean
    @ConditionalOnMissingBean
    fun fallbackAuthenticatedHikerResolver(hikers: HikerRepository): AuthenticatedHikerResolver =
        object : AuthenticatedHikerResolver {
            override fun resolve(actor: AuthenticatedActor): UUID? = hikers.findByEmail(actor.subject)?.id
        }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackAdministratorAuthority(
        @Value("\${hiking.dev.admin-subjects:}") adminSubjects: List<String>
    ): AdministratorAuthority = object : AdministratorAuthority {
        override fun isAdministrator(actor: AuthenticatedActor): Boolean =
            adminSubjects.any { it.isNotBlank() && it.equals(actor.subject, ignoreCase = true) }
    }

    @Bean
    @ConditionalOnMissingBean
    fun fallbackSignUpEmailService(): SignUpEmailService = object : SignUpEmailService {
        private val log = LoggerFactory.getLogger("TemporaryEmail")
        override fun sendSignUpConfirmation(hikerId: UUID, hikeId: UUID) = log.info("[email] confirmation to {} for {}", hikerId, hikeId)
        override fun sendWaitlistPosition(hikerId: UUID, hikeId: UUID, position: Int) =
            log.info("[email] waitlist position {} to {} for {}", position, hikerId, hikeId)
        override fun sendPromotion(hikerId: UUID, hikeId: UUID) = log.info("[email] promotion to {} for {}", hikerId, hikeId)
        override fun sendHikeCancellation(hikerId: UUID, hikeId: UUID, reason: String) =
            log.info("[email] hike {} cancelled to {}: {}", hikeId, hikerId, reason)
    }
}

/** Sample accounts, trails, hikes and sign-ups. Fixed identifiers so the data lines up across repositories. */
internal object SampleData {
    val PINK_LAKE: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a001")
    val KING_MOUNTAIN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a002")
    val LUSKVILLE_FALLS: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a003")

    val ORGANIZER_BEA: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b001")
    val ORGANIZER_CAL: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b002")
    val HIKER_ALEX: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b003")
    val HIKER_DANA: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b004")
    val HIKER_EVAN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b005")

    val HIKE_PINK_LAKE: UUID = UUID.fromString("00000000-0000-0000-0000-00000000c001")
    val HIKE_KING_MOUNTAIN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000c002")

    val trails = listOf(
        Trail(
            PINK_LAKE, "Pink Lake Trail", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND,
            Route(
                listOf(
                    RoutePoint(45.4664, -75.8098), RoutePoint(45.4681, -75.8121), RoutePoint(45.4697, -75.8150),
                    RoutePoint(45.4690, -75.8186), RoutePoint(45.4668, -75.8195), RoutePoint(45.4650, -75.8170),
                    RoutePoint(45.4652, -75.8128), RoutePoint(45.4664, -75.8098)
                )
            )
        ),
        Trail(
            KING_MOUNTAIN, "King Mountain Trail", true, SkillLevel.INTERMEDIATE, OpenSeason.SUMMER_ONLY,
            Route(
                listOf(
                    RoutePoint(45.4868, -75.8607), RoutePoint(45.4885, -75.8630), RoutePoint(45.4902, -75.8664),
                    RoutePoint(45.4893, -75.8701), RoutePoint(45.4870, -75.8690), RoutePoint(45.4861, -75.8648),
                    RoutePoint(45.4868, -75.8607)
                )
            )
        ),
        Trail(
            LUSKVILLE_FALLS, "Luskville Falls Trail", true, SkillLevel.ADVANCED, OpenSeason.YEAR_ROUND,
            Route(
                listOf(
                    RoutePoint(45.5303, -76.0091), RoutePoint(45.5330, -76.0080), RoutePoint(45.5361, -76.0062),
                    RoutePoint(45.5392, -76.0048), RoutePoint(45.5420, -76.0031)
                )
            )
        )
    )

    fun hikers(clock: Clock): List<Hiker> {
        val now = ZonedDateTime.now(clock)
        fun hiker(id: UUID, email: String, name: String, level: SkillLevel, organizer: Boolean) = Hiker(
            id, email, LocalDate.of(1990, 1, 1),
            PersonalInformation(name, "613-555-0101", "1 Sussex Drive, Ottawa", "Emergency Contact", "613-555-0102", level, LocalDate.of(1990, 1, 1)),
            "not-a-real-hash", WaiverAcceptance(now),
            certification = if (organizer) LeaderCertification("CERT-$name", LocalDate.of(2024, 1, 1), LocalDate.of(2029, 12, 31)) else null,
            organizerLevel = if (organizer) level else null
        )
        return listOf(
            hiker(ORGANIZER_BEA, "organizer@cairn.example", "Bea Organizer", SkillLevel.ADVANCED, true),
            hiker(ORGANIZER_CAL, "organizer2@cairn.example", "Cal Organizer", SkillLevel.EXPERT, true),
            hiker(HIKER_ALEX, "hiker@cairn.example", "Alex Hiker", SkillLevel.INTERMEDIATE, false),
            hiker(HIKER_DANA, "dana@cairn.example", "Dana Hiker", SkillLevel.BEGINNER, false),
            hiker(HIKER_EVAN, "evan@cairn.example", "Evan Hiker", SkillLevel.ADVANCED, false)
        )
    }

    fun hikes(clock: Clock): List<Hike> {
        val today = ZonedDateTime.now(clock).truncatedTo(ChronoUnit.DAYS)
        fun hike(id: UUID, title: String, trail: UUID, organizer: UUID, inDays: Long, capacity: Int, meetingPoint: MeetingPoint?) =
            today.plusDays(inDays).withHour(9).let { start ->
                Hike(
                    id, title, "Sample hike for the demo.", trail, organizer, start, 180, start.minusDays(7), capacity,
                    listOf(HikeLifecycleRecord(HikeLifecycleAction.CREATED, organizer.toString(), occurredAt = today)),
                    meetingPoint
                )
            }
        return listOf(
            hike(HIKE_PINK_LAKE, "Pink Lake morning loop", PINK_LAKE, ORGANIZER_BEA, 12, 2, MeetingPoint(45.4659, -75.8089))
                .also { it.markFull(today, "System") },
            hike(HIKE_KING_MOUNTAIN, "King Mountain lookout", KING_MOUNTAIN, ORGANIZER_CAL, 20, 10, null)
        )
    }

    /** Pink Lake is full: two confirmed and one waitlisted, so Cancel Hike has sign-ups to cancel. */
    fun signUps(clock: Clock): List<SignUp> {
        val now = ZonedDateTime.now(clock)
        return listOf(
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d001"), HIKE_PINK_LAKE, HIKER_ALEX, now.minusDays(3), SignUpStatus.CONFIRMED),
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d002"), HIKE_PINK_LAKE, HIKER_DANA, now.minusDays(2), SignUpStatus.CONFIRMED),
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d003"), HIKE_PINK_LAKE, HIKER_EVAN, now.minusDays(1), SignUpStatus.WAITLISTED, WaitlistPosition(1))
        )
    }
}
