package seg3102.hikingapp.contracts.reminders

import io.cucumber.java8.En
import io.cucumber.java8.Scenario
import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderSent
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.WeatherForecasting.ForecastLocation
import seg3102.hikingapp.domain.WeatherForecasting.PrecipitationType
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecast
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.domain.WeatherForecasting.WeatherUnavailableException
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.logging.Handler
import java.util.logging.Level
import java.util.logging.LogRecord
import java.util.logging.Logger
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Step definitions of send_hike_reminder.feature. "the application clock is ..." and
 * "the command returns true/false" are shared steps (contracts/shared/SharedSteps).
 */
class SendHikeReminderSteps : En {
    private val f = SendHikeReminderFixture()
    private var hikeName = "Ridge"

    /** Captures the warnings logged by WeatherForecastingFacade when the forecast is unavailable. */
    private val weatherLogger: Logger = Logger.getLogger(WeatherForecastingFacade::class.java.name)
    private val logged = mutableListOf<LogRecord>()
    private val logCapture = object : Handler() {
        override fun publish(record: LogRecord) { logged.add(record) }
        override fun flush() {}
        override fun close() {}
    }

    private fun assertRemindersSentToAllConfirmedHikers() {
        assertEquals(f.confirmedEmails(hikeName), f.emailService.sent.map { it.email }.toSet())
        assertEquals(f.confirmedEmails(hikeName).size, f.emailService.sent.size, "one reminder email per confirmed hiker")
        assertTrue(f.emailService.sent.all { it.hikeId == f.hikeId(hikeName) })
    }

    private fun assertNoReminderAttempted() {
        assertTrue(f.emailService.sent.isEmpty(), "no reminder email may be attempted")
        assertTrue(f.events.events.none { it is HikeReminderSent }, "no reminder may be recorded")
    }

    init {
        Before { _: Scenario -> weatherLogger.addHandler(logCapture) }
        After { _: Scenario -> weatherLogger.removeHandler(logCapture) }

        // ---------------------------------------------------------------- background
        Given("hike {string} is not cancelled and starts at {string}") { name: String, start: String ->
            f.addHike(name, ZonedDateTime.ofInstant(OffsetDateTime.parse(start).toInstant(), ScenarioContext.clock.zone))
        }
        Given("hike {string} has {int} confirmed sign-ups") { name: String, count: Int ->
            f.addConfirmedSignUps(name, count)
        }
        Given("the SendHikeReminderDto identifies hike {string}") { name: String ->
            hikeName = name
            f.dto = SendHikeReminderDto(f.hikeId(name))
        }

        // ---------------------------------------------------------------- givens
        Given("the weather service forecasts snow at the trail starting point") {
            val hike = f.hike(hikeName)
            val start = f.trails.trails.getValue(hike.trailId).startingPoint()
            f.weatherService.forecast = WeatherForecast(
                hike.startTime.toLocalDate(), ForecastLocation(start.latitude, start.longitude), PrecipitationType.SNOW
            )
        }
        Given("the weather service is unavailable") {
            f.weatherService.failure = WeatherUnavailableException("weather service is down")
        }
        Given("the reminder for {string} was already recorded as sent") { name: String ->
            f.recordPreviousReminder(name)
        }
        Given("hike {string} is CANCELLED") { name: String ->
            val hike = f.hike(name)
            assertTrue(hike.cancel(ZonedDateTime.now(ScenarioContext.clock), "Bea", "Trail closed"), "the hike must be cancellable")
        }

        // ---------------------------------------------------------------- when
        When("the application command sendHikeReminder is invoked with SendHikeReminderDto") {
            val result = f.command().sendHikeReminder(assertNotNull(f.dto, "the SendHikeReminderDto must be given"))
            f.result = result
            ScenarioContext.recordResult(result)
        }

        // ---------------------------------------------------------------- thens
        Then("reminder emails are attempted for all confirmed hikers") {
            assertRemindersSentToAllConfirmedHikers()
        }
        Then("each reminder includes a snow warning") {
            assertTrue(f.emailService.sent.isNotEmpty())
            f.emailService.sent.forEach { assertEquals(PrecipitationType.SNOW, assertNotNull(it.warning).type) }
        }
        Then("the reminder is recorded as sent by {string}") { recordedBy: String ->
            val hikeId = f.hikeId(hikeName)
            val confirmed = f.hikes.confirmedHikers(hikeId).toSet()
            val recorded = f.reminders.reminders.filter { it.hikeId == hikeId }
            assertEquals(confirmed, recorded.map { it.hikerId }.toSet(), "one reminder per confirmed hiker")
            assertTrue(recorded.all { it.status == ReminderDeliveryStatus.SENT })
            assertTrue(recorded.all { it.attemptedAt.toInstant() == ScenarioContext.clock.instant() })
            val emitted = f.events.events.filterIsInstance<HikeReminderSent>()
            assertEquals(recorded.toSet(), emitted.map { it.reminder }.toSet(), "one HikeReminderSent per recorded reminder")
            assertTrue(emitted.all { it.recordedBy == recordedBy })
        }
        Then("reminder emails are attempted without a weather warning") {
            assertRemindersSentToAllConfirmedHikers()
            f.emailService.sent.forEach { assertNull(it.warning) }
        }
        Then("the forecast failure is logged") {
            assertTrue(logged.any { it.level == Level.WARNING }, "a warning about the unavailable forecast must be logged")
        }
        Then("no reminder email is attempted") {
            assertNoReminderAttempted()
        }
    }
}
