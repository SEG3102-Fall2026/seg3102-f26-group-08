package seg3102.hikingapp.infrastructure.persistence

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.TrailCatalog.*
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID

@Component
class DemoSeedData(private val administrators: JpaAdministratorRepository, private val hikers: HikerRepository,
    private val invitations: InvitationRepository, private val trails: TrailRepository, private val hikes: HikeRepository,
    private val signUps: SignUpRepository, private val clock: Clock,
    @Value("\${app.seed.demo:false}") private val demoEnabled: Boolean,
    @Value("\${hiking.security.admin.email}") private val adminEmail: String,
    @Value("\${hiking.security.admin.password-hash:}") private val adminHash: String) : ApplicationRunner {
    @Transactional
    override fun run(args: ApplicationArguments) {
        val existingAdmin = administrators.findByEmail(adminEmail)
        if (adminHash.isNotBlank() && existingAdmin?.passwordHash != adminHash) {
            administrators.save(adminEmail, adminHash)
        } else if (demoEnabled && existingAdmin == null) {
            administrators.save(adminEmail, BCryptPasswordEncoder().encode("abcd1234"))
        }
        if (!demoEnabled || invitations.findByCode("CARHMS-2026-DEMO") != null) return
        val password = BCryptPasswordEncoder().encode("abcd1234")
        val now = ZonedDateTime.now(clock).withSecond(0).withNano(0)
        fun id(n: Long) = UUID(0L, n)
        val accounts = SampleData.hikers(clock, password)
        accounts.forEach(hikers::save)
        SampleData.trails.forEach { if (trails.findById(it.id) == null) trails.save(it) }
        SampleData.hikes(clock).forEach(hikes::save)
        SampleData.signUps(clock).forEach(signUps::save)
        val organizer = accounts.first { it.id == SampleData.ORGANIZER_BEA }
        val member = accounts.first { it.id == SampleData.HIKER_ALEX }
        val second = accounts.first { it.id == SampleData.HIKER_DANA }
        listOf(Invitation("CARHMS-2026-DEMO"), Invitation("CARHMS-2026-DEMO-2"), Invitation("DEMO-USED", true)).forEach(invitations::save)
        // Synthetic fixture only; Person 5 imports the actual NCC trail catalogue independently.
        val trail = Trail(id(201), "Demo Trail (synthetic)", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND,
            Route(listOf(RoutePoint(45.5, -75.8), RoutePoint(45.501, -75.801))))
        trails.save(trail)
        fun hike(n: Long, title: String, start: ZonedDateTime, status: HikeStatus, capacity: Int = 5): Hike {
            val created = start.minusDays(10)
            val records = mutableListOf(HikeLifecycleRecord(HikeLifecycleAction.CREATED, organizer.id.toString(), occurredAt = created))
            when (status) {
                HikeStatus.CLOSED -> records += HikeLifecycleRecord(HikeLifecycleAction.CLOSED, "System", occurredAt = start.minusHours(2))
                HikeStatus.CANCELLED -> records += HikeLifecycleRecord(HikeLifecycleAction.CANCELLED, organizer.id.toString(), "Demo cancellation", start.minusDays(1))
                HikeStatus.FULL -> records += HikeLifecycleRecord(HikeLifecycleAction.MARKED_FULL, "System", occurredAt = now)
                HikeStatus.OPEN -> Unit
            }
            return Hike(id(n), title, "Sample hike for demonstration", trail.id, organizer.id, start, 120, start.minusHours(2), capacity, records, meetingPoint = null, initialStatus = status)
        }
        val past = hike(301, "Past demo hike", now.minusDays(7), HikeStatus.CLOSED)
        val cancelled = hike(302, "Cancelled demo hike", now.minusDays(3), HikeStatus.CANCELLED)
        val future = hike(303, "Upcoming demo hike", now.plusDays(3), HikeStatus.OPEN)
        val full = hike(304, "Full demo hike", now.plusDays(4), HikeStatus.FULL, 1)
        listOf(past, cancelled, future, full).forEach(hikes::save)
        fun sign(n: Long, hike: Hike, hiker: Hiker, status: SignUpStatus, position: Int? = null) =
            SignUp(id(n), hike.id, hiker.id, hike.startTime.minusDays(5), status, position?.let(::WaitlistPosition))
        listOf(sign(401, past, member, SignUpStatus.CONFIRMED), sign(402, past, second, SignUpStatus.CONFIRMED),
            sign(403, cancelled, member, SignUpStatus.CANCELLED), sign(404, future, member, SignUpStatus.CONFIRMED),
            sign(405, full, second, SignUpStatus.CONFIRMED)).forEach(signUps::save)
    }
}
