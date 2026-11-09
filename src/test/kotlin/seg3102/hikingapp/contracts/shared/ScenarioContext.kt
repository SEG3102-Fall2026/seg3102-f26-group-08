package seg3102.hikingapp.contracts.shared

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * State shared by steps that several features use with the same wording
 * ("the application clock is ...", "the command returns true/false"). Cucumber step text is global,
 * so those steps are defined once in SharedSteps and each feature's steps read or write this context.
 * Reset before every scenario.
 */
object ScenarioContext {
    private val DEFAULT_CLOCK: Clock = Clock.fixed(Instant.parse("2026-10-10T16:00:00Z"), ZoneId.of("America/Toronto"))

    /** Set by "the application clock is ..."; read when a feature builds its command. */
    var clock: Clock = DEFAULT_CLOCK

    /** Set by each feature's When step that returns a Boolean. */
    var commandResult: Boolean? = null

    /** Optional extra checks a feature runs when "the command returns true". */
    var onSuccess: (() -> Unit)? = null

    fun reset() {
        clock = DEFAULT_CLOCK
        commandResult = null
        onSuccess = null
    }

    /** Called by a feature's When step after invoking its command. */
    fun recordResult(result: Boolean, successChecks: (() -> Unit)? = null) {
        commandResult = result
        onSuccess = successChecks
    }
}
