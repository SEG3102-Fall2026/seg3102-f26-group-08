package seg3102.hikingapp.domain.NotificationsandReminders

import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.stubs.InMemoryHikeLookup
import seg3102.hikingapp.stubs.InMemoryHikeReminderRepository
import seg3102.hikingapp.stubs.InMemoryHikerLookup
import seg3102.hikingapp.stubs.InMemoryTrailLookup
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.StubHikeReminderFactory
import seg3102.hikingapp.stubs.StubWeatherService
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Option (b): a manual reminder skips the 24-hour timing rule but keeps the other rules. */
class ManualReminderTest {
    private val zone = ZoneId.of("America/Toronto")
    private val now = ZonedDateTime.of(2026, 12, 5, 10, 0, 0, 0, zone)
    private val hikes = InMemoryHikeLookup()
    private val trails = InMemoryTrailLookup()
    private val reminders = InMemoryHikeReminderRepository()
    private val facade = NotificationFacade(Clock.fixed(now.toInstant(), zone), hikes, reminders, trails,
        WeatherForecastingFacade(StubWeatherService()), InMemoryHikerLookup(), StubHikeReminderFactory(), RecordingDomainEventEmitter())

    private fun hike(start: ZonedDateTime): UUID {
        val trail = Trail(UUID.randomUUID(), "T", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND, Route(listOf(RoutePoint(45.0, -75.0))))
        trails.trails[trail.id] = trail
        val hike = Hike(UUID.randomUUID(), "H", "D", trail.id, UUID.randomUUID(), start, 60, start.minusHours(1), 5)
        hikes.hikes[hike.id] = hike
        return hike.id
    }

    @Test
    fun `manual reminder works for a hike in 3 days, scheduled one does not`() {
        val id = hike(now.plusDays(3))
        assertNull(facade.prepareHikeReminder(id))
        assertNotNull(facade.prepareHikeReminder(id, manual = true))
    }

    @Test
    fun `manual reminder is refused once the hike started or after a reminder was recorded`() {
        assertNull(facade.prepareHikeReminder(hike(now.minusMinutes(1)), manual = true))
        val id = hike(now.plusDays(2))
        facade.recordReminder(id, UUID.randomUUID(), ReminderDeliveryStatus.SENT)
        assertNull(facade.prepareHikeReminder(id, manual = true))
    }
}
