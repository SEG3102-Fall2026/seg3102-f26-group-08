package seg3102.hikingapp.contracts.shared

import io.cucumber.java8.En
import io.cucumber.java8.Scenario
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.test.assertEquals

/**
 * Steps worded identically in several features. Each feature's When step reports its Boolean result
 * with ScenarioContext.recordResult(...), and its command reads ScenarioContext.clock.
 */
class SharedSteps : En {
    init {
        Before(0) { _: Scenario -> ScenarioContext.reset() }

        Given("the application clock is {string} in {string}") { time: String, zone: String ->
            ScenarioContext.clock = Clock.fixed(OffsetDateTime.parse(time).toInstant(), ZoneId.of(zone))
        }
        Then("the command returns true") {
            assertEquals(true, ScenarioContext.commandResult, "the command result")
            ScenarioContext.onSuccess?.invoke()
        }
        Then("the command returns false") {
            assertEquals(false, ScenarioContext.commandResult, "the command result")
        }
    }
}
