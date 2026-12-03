package seg3102.hikingapp.infrastructure.security

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.infrastructure.web.CurrentActorResolver

@Component
class DevActorHeaderFilter(
    private val hikers: HikerRepository,
    @param:Value("\${hiking.dev.actor-header-enabled:false}")
    private val enabled: Boolean,
    @param:Value("\${hiking.security.admin.email}")
    private val adminEmail: String
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        if (
            enabled &&
            SecurityContextHolder.getContext().authentication == null
        ) {
            val email = request.getHeader(
                CurrentActorResolver.DEV_ACTOR_HEADER
            )?.trim()

            if (!email.isNullOrBlank()) {
                val authorities = when {
                    email.equals(adminEmail, ignoreCase = true) ->
                        listOf(SimpleGrantedAuthority("ROLE_ADMIN"))

                    else -> {
                        val hiker = hikers.findByEmail(email)

                        if (hiker == null) {
                            emptyList()
                        } else {
                            buildList {
                                add(SimpleGrantedAuthority("ROLE_HIKER"))

                                if (hiker.isOrganizer()) {
                                    add(SimpleGrantedAuthority("ROLE_ORGANIZER"))
                                }
                            }
                        }
                    }
                }

                if (authorities.isNotEmpty()) {
                    val authentication =
                        UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            authorities
                        )

                    SecurityContextHolder.getContext().authentication =
                        authentication
                }
            }
        }

        filterChain.doFilter(request, response)
    }
}
