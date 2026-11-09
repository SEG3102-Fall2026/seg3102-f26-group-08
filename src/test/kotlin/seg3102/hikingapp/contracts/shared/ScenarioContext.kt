package seg3102.hikingapp.contracts.shared

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * State shared by steps that several features use with the same wording
 * ("the application clock is ...", "the command returns true/false", "trusted authenticated actor subject ...").
 * Cucumber step text is global, so those steps are defined once and each feature's steps read or write this context.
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

    /** Set by "trusted authenticated actor subject ... resolves to ..."; null until a step sets it. */
    var actor: AuthenticatedActor? = null

    /** Hiker name the actor resolves to, or null for an administrator with no hiker account. */
    var actorHikerName: String? = null

    /** Set by "the trusted actor's authenticated session has expired". */
    var sessionExpired: Boolean = false

    /** Check a feature registers for "no domain records change and no notification is attempted". */
    var noChangeCheck: (() -> Unit)? = null

    /** Promotion emails attempted by the command, read by "no promotion email is attempted". */
    var promotionEmailsAttempted: Int = 0

    /** Set by "hike ... has registration deadline ..."; read by features that build that hike. */
    val registrationDeadlines: MutableMap<String, ZonedDateTime> = linkedMapOf()

    fun reset() {
        clock = DEFAULT_CLOCK
        commandResult = null
        onSuccess = null
        actor = null
        actorHikerName = null
        sessionExpired = false
        noChangeCheck = null
        promotionEmailsAttempted = 0
        registrationDeadlines.clear()
    }

    /** Called by a feature's When step after invoking its command. */
    fun recordResult(result: Boolean, successChecks: (() -> Unit)? = null) {
        commandResult = result
        onSuccess = successChecks
    }

    /** Called by the steps that set the trusted actor. */
    fun setActor(subject: String, hikerName: String?) {
        actor = AuthenticatedActor(subject)
        actorHikerName = hikerName
    }
}
