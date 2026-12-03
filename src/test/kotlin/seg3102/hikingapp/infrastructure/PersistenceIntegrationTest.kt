package seg3102.hikingapp.infrastructure

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.GenerateTrailUsageReport
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.TrailCatalog.*
import seg3102.hikingapp.domain.NotificationsandReminders.*
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.HikeListingRepository
import seg3102.hikingapp.infrastructure.persistence.JpaAdministratorRepository
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.time.*
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
class PersistenceIntegrationTest {
    @Autowired lateinit var hikers: HikerRepository
    @Autowired lateinit var invitations: InvitationRepository
    @Autowired lateinit var registration: RegistrationTransaction
    @Autowired lateinit var trails: TrailRepository
    @Autowired lateinit var hikes: HikeRepository
    @Autowired lateinit var signUps: SignUpRepository
    @Autowired lateinit var reminders: HikeReminderRepository
    @Autowired lateinit var listings: HikeListingRepository
    @Autowired lateinit var reports: GenerateTrailUsageReport
    @Autowired lateinit var admins: JpaAdministratorRepository

    private val start = ZonedDateTime.of(2030, 6, 1, 10, 0, 0, 0, ZoneId.of("America/Toronto"))
    private fun hiker(email: String): Hiker {
        val birth = LocalDate.of(1990, 1, 1)
        return Hiker(UUID.randomUUID(), email, birth,
            PersonalInformation("Test hiker", "555", "Address", "Contact", "555", SkillLevel.ADVANCED, birth),
            "hash-for-mapping-test", WaiverAcceptance(start, "Guardian", start, true, true), MembershipStatus.SUSPENDED,
            LeaderCertification("CERT", birth, start.toLocalDate()), SkillLevel.EXPERT)
    }

    @Test fun `aggregate state and report survive database round trips`() {
        val owner = hiker("${UUID.randomUUID()}@example.test")
        hikers.save(owner)
        val loaded = requireNotNull(hikers.findByEmail(owner.email.uppercase()))
        assertEquals(owner.personalInformation, loaded.personalInformation)
        assertEquals(owner.waiverAcceptance, loaded.waiverAcceptance)
        assertEquals(owner.passwordHash, loaded.passwordHash)
        assertEquals(owner.membershipStatus, loaded.membershipStatus)
        assertEquals(owner.certification, loaded.certification)
        assertEquals(owner.organizerLevel, loaded.organizerLevel)
        val trail = Trail(UUID.randomUUID(), "Test trail", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND,
            Route(listOf(RoutePoint(45.5, -75.8), RoutePoint(45.6, -75.9))))
        trails.save(trail)
        assertEquals(trail.route, trails.findById(trail.id)?.route)
        fun newHike(time: ZonedDateTime, status: HikeStatus = HikeStatus.OPEN) = Hike(UUID.randomUUID(), "Test hike", "Description",
            trail.id, owner.id, time, 90, time.minusHours(1), 2,
            listOf(HikeLifecycleRecord(HikeLifecycleAction.CREATED, owner.id.toString(), occurredAt = time.minusDays(1))), meetingPoint = MeetingPoint(45.5, -75.8), initialStatus = status)
        val open = newHike(start)
        open.markFull(start.minusHours(2), "System")
        val cancelled = newHike(start.plusDays(1))
        cancelled.cancel(start, "Admin", "Weather")
        val outside = newHike(start.plusDays(2))
        listOf(open, cancelled, outside).forEach(hikes::save)
        assertEquals(HikeStatus.FULL, hikes.findById(open.id)?.status)
        assertEquals(open.lifecycleRecords, hikes.findById(open.id)?.lifecycleRecords)
        assertEquals(open.startTime, hikes.findById(open.id)?.startTime)
        assertEquals(open.meetingPoint, hikes.findById(open.id)?.meetingPoint)
        val confirmed = SignUp(UUID.randomUUID(), open.id, owner.id, start.minusDays(1), SignUpStatus.CONFIRMED)
        val waitlisted = SignUp(UUID.randomUUID(), open.id, UUID.randomUUID(), start.minusHours(2), SignUpStatus.WAITLISTED, WaitlistPosition(1))
        val cancelledHikeParticipant = SignUp(UUID.randomUUID(), cancelled.id, owner.id, start.minusDays(1), SignUpStatus.CONFIRMED)
        listOf(confirmed, waitlisted, cancelledHikeParticipant).forEach(signUps::save)
        assertEquals(WaitlistPosition(1), signUps.findById(waitlisted.id)?.waitlistPosition)
        assertEquals(1, listings.findAll().single { it.hikeId == open.id }.confirmedParticipants)
        val report = reports.generate(GenerateTrailUsageReportDto(trail.id, start.toLocalDate(), start.plusDays(1).toLocalDate()))
        assertEquals(2, report.totalHikes)
        assertEquals(1, report.cancelledHikes)
        assertEquals(1, report.confirmedParticipants)
        assertThrows(IllegalArgumentException::class.java) {
            reports.generate(GenerateTrailUsageReportDto(trail.id, start.plusDays(1).toLocalDate(), start.toLocalDate()))
        }
        reminders.save(HikeReminder(UUID.randomUUID(), open.id, owner.id, start.minusDays(1), ReminderDeliveryStatus.SENT))
        assertTrue(reminders.existsForHike(open.id))
        assertFalse(reminders.existsForHike(outside.id))
    }

    @Test fun `registration rolls back both writes and prevents invitation reuse`() {
        val code = UUID.randomUUID().toString()
        invitations.save(Invitation(code))
        val candidate = hiker("${UUID.randomUUID()}@example.test")
        assertThrows(IllegalStateException::class.java) {
            registration.atomic {
                val invitation = requireNotNull(invitations.findByCode(code))
                invitation.markUsed()
                invitations.save(invitation)
                hikers.save(candidate)
                error("force rollback")
            }
        }
        assertNull(hikers.findById(candidate.id))
        assertFalse(requireNotNull(invitations.findByCode(code)).used)
        val pool = Executors.newFixedThreadPool(2)
        try {
            val ready = CountDownLatch(2)
            val go = CountDownLatch(1)
            val futures = (1..2).map {
                pool.submit<Boolean> {
                    ready.countDown(); go.await()
                    registration.atomic {
                        val invitation = requireNotNull(invitations.findByCode(code))
                        if (invitation.used) false else {
                            invitation.markUsed(); invitations.save(invitation); true
                        }
                    }
                }
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS)); go.countDown()
            assertEquals(1, futures.count { it.get(10, TimeUnit.SECONDS) })
        } finally { pool.shutdownNow() }
    }

    @Test fun `admin hashes are stored separately from hikers`() {
        val email = "${UUID.randomUUID()}@example.test"
        val encoder = BCryptPasswordEncoder()
        admins.save(email, encoder.encode("DemoTest123!"))
        assertTrue(encoder.matches("DemoTest123!", admins.findByEmail(email)?.passwordHash))
        assertNull(hikers.findByEmail(email))
        assertTrue(hikers.existsByEmail(email))
    }
}
