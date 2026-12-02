package seg3102.hikingapp.infrastructure.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AdministratorAuthority

@Component
class SpringAdministratorAuthority : AdministratorAuthority {

    override fun isAdministrator(actor: AuthenticatedActor): Boolean {
        val authentication = SecurityContextHolder.getContext().authentication
            ?: return false

        if (!authentication.isAuthenticated) return false
        if (authentication.name != actor.subject) return false

        return authentication.authorities.any {
            it.authority == "ROLE_ADMIN"
        }
    }
}