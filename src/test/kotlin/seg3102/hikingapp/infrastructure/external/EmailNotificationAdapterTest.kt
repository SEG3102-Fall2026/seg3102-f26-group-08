package seg3102.hikingapp.infrastructure.external

import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.NotificationsandReminders.Recipient
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderInfo
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.WeatherForecasting.PrecipitationType
import seg3102.hikingapp.domain.WeatherForecasting.WeatherWarning
import seg3102.hikingapp.stubs.InMemoryHikeRepository
import seg3102.hikingapp.stubs.InMemoryHikerRepository
import seg3102.hikingapp.stubs.InMemoryTrailRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class EmailNotificationAdapterTest {
    private data class Mail(val to: String, val subject: String, val body: String)

    private val sent = mutableListOf<Mail>()
    private val transport = object : MailTransport {
        var fail = false
        override fun send(to: String, subject: String, body: String) {
            if (fail) throw IllegalStateException("SMTP down")
            sent += Mail(to, subject, body)
        }
    }
    private val hikers = InMemoryHikerRepository()
    private val hikes = InMemoryHikeRepository()
    private val trails = InMemoryTrailRepository()
    private val adapter = EmailNotificationAdapter(transport, hikers, hikes, trails)

    private val trail = Trail(UUID.randomUUID(), "Pink Lake Trail", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND,
        Route(listOf(RoutePoint(45.4664, -75.8098), RoutePoint(45.47, -75.81))))
    private val start = ZonedDateTime.of(2026, 12, 7, 9, 30, 0, 0, ZoneId.of("America/Toronto"))
    private val hike = Hike(UUID.randomUUID(), "Morning loop", "Easy walk", trail.id, UUID.randomUUID(), start, 120, start.minusDays(1), 5)
    private val hiker = Hiker(UUID.randomUUID(), "alex@example.com", LocalDate.of(1990, 1, 1),
        PersonalInformation("Alex Hiker", "555", "Addr", "Sam", "555", SkillLevel.BEGINNER, LocalDate.of(1990, 1, 1)),
        "hash", WaiverAcceptance(Instant.parse("2026-01-01T00:00:00Z")))

    init {
        trails.save(trail); hikes.save(hike); hikers.save(hiker)
    }

    @Test
    fun `reminder has hike, date, time, trail, starting point and warning`() {
        val info = ReminderInfo(hike, trail, WeatherWarning(PrecipitationType.SNOW, "Snow is forecast."), listOf(Recipient(hiker.id, hiker.email)))
        assertEquals(ReminderDeliveryStatus.SENT, adapter.sendReminder(hiker.email, info))
        val mail = sent.single()
        assertEquals("alex@example.com", mail.to)
        listOf("Morning loop", "Monday, December 7, 2026", "9:30", "Pink Lake Trail", "45.46640, -75.80980", "WEATHER WARNING: Snow is forecast.")
            .forEach { assertTrue(it in mail.body, "missing \"$it\" in\n${mail.body}") }
    }

    @Test
    fun `reminder without warning says so`() {
        adapter.sendReminder(hiker.email, ReminderInfo(hike, trail, null, emptyList()))
        assertTrue("No rain or snow warning" in sent.single().body)
    }

    @Test
    fun `sign-up messages are addressed to the hiker`() {
        adapter.sendSignUpConfirmation(hiker.id, hike.id)
        adapter.sendWaitlistPosition(hiker.id, hike.id, 3)
        adapter.sendPromotion(hiker.id, hike.id)
        adapter.sendHikeCancellation(hiker.id, hike.id, "Storm warning")
        assertEquals(4, sent.size)
        assertTrue(sent.all { it.to == "alex@example.com" && "Hello Alex Hiker" in it.body && "Morning loop" in it.body })
        assertTrue("waitlist position is 3" in sent[1].body)
        assertTrue("Reason: Storm warning" in sent[3].body)
    }

    @Test
    fun `failures are not swallowed`() {
        transport.fail = true
        assertFailsWith<IllegalStateException> { adapter.sendSignUpConfirmation(hiker.id, hike.id) }
        assertFailsWith<IllegalStateException> { adapter.sendReminder(hiker.email, ReminderInfo(hike, trail, null, emptyList())) }
        transport.fail = false
        assertFailsWith<IllegalStateException> { adapter.sendPromotion(UUID.randomUUID(), hike.id) }
    }
}
