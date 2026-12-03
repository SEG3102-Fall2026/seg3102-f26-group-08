package seg3102.hikingapp.infrastructure.web.auth

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.authentication.AnonymousAuthenticationToken
import org.springframework.security.core.context.SecurityContext
import org.springframework.security.web.context.HttpSessionSecurityContextRepository
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository

data class LoginRequest(
    @field:Email
    @field:NotBlank
    val email: String,

    @field:NotBlank
    val password: String
)

data class SessionResponse(
    val subject: String,
    val displayName: String,
    val roles: List<String>
)

@RestController
@RequestMapping("/api/auth")
class AuthenticationController(
    private val authenticationManager: AuthenticationManager,
    private val hikers: HikerRepository,
    @Value("\${hiking.security.admin.email}")
    private val adminEmail: String
) {
    private val securityContextRepository: SecurityContextRepository =
        HttpSessionSecurityContextRepository()

    @PostMapping("/login")
    fun login(
        @Valid @RequestBody body: LoginRequest,
        request: HttpServletRequest,
        response: HttpServletResponse
    ): ResponseEntity<Any> {
        return try {
            val authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken(
                    body.email.trim(),
                    body.password
                )
            )

            val context: SecurityContext =
                SecurityContextHolder.createEmptyContext()

            context.authentication = authentication
            SecurityContextHolder.setContext(context)

            // Persist authentication in the HTTP session.
            securityContextRepository.saveContext(context, request, response)

            ResponseEntity.ok(sessionResponse(authentication))
        } catch (ex: Exception) {
            SecurityContextHolder.clearContext()
            ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("message" to "Invalid email or password."))
        }
    }

    @GetMapping("/me")
    fun currentUser(): ResponseEntity<Any> {
        val authentication = SecurityContextHolder.getContext().authentication

        if (authentication == null ||
            !authentication.isAuthenticated ||
            authentication is AnonymousAuthenticationToken
        ) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(mapOf("message" to "Not signed in."))
        }

        return ResponseEntity.ok(sessionResponse(authentication))
    }

    @PostMapping("/logout")
    fun logout(
        request: HttpServletRequest,
        response: HttpServletResponse
    ): ResponseEntity<Void> {
        SecurityContextHolder.clearContext()
        request.getSession(false)?.invalidate()

        return ResponseEntity.noContent().build()
    }

    private fun sessionResponse(authentication: Authentication): SessionResponse {
        val email = authentication.name

        val roles = authentication.authorities
            .map { it.authority.removePrefix("ROLE_") }

        val displayName = if (email.equals(adminEmail, ignoreCase = true)) {
            "Administrator"
        } else {
            hikers.findByEmail(email)?.personalInformation?.names ?: email
        }

        return SessionResponse(
            subject = email,
            displayName = displayName,
            roles = roles
        )
    }
}
