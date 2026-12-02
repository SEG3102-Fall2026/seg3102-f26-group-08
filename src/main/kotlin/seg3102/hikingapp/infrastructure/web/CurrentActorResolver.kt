package seg3102.hikingapp.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor

/**
 * Turns the signed-in user into the AuthenticatedActor the application layer expects.
 * The subject is the principal name (the account email) once Spring Security is in place.
 *
 * TEMPORARY (Person 3): until Person 1 merges Spring Security, the X-Actor-Subject header is accepted
 * when hiking.dev.actor-header-enabled=true. Person 1: remove the header branch with the property.
 */
@Component
class CurrentActorResolver(
    @Value("\${hiking.dev.actor-header-enabled:false}") private val devHeaderEnabled: Boolean
) {
    fun current(request: HttpServletRequest): AuthenticatedActor? {
        request.userPrincipal?.name?.takeIf { it.isNotBlank() }?.let { return AuthenticatedActor(it) }
        if (devHeaderEnabled) {
            request.getHeader(DEV_ACTOR_HEADER)?.trim()?.takeIf { it.isNotEmpty() }?.let { return AuthenticatedActor(it) }
        }
        return null
    }

    fun require(request: HttpServletRequest): AuthenticatedActor = current(request) ?: throw NotAuthenticatedException()

    companion object {
        const val DEV_ACTOR_HEADER = "X-Actor-Subject"
    }
}

class NotAuthenticatedException : RuntimeException("Sign in to continue.")
