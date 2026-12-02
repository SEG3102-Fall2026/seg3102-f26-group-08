package seg3102.hikingapp.infrastructure.security

import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AuthenticatedHikerResolver
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import java.util.UUID

@Component
class SpringAuthenticatedHikerResolver(
    private val hikers: HikerRepository
) : AuthenticatedHikerResolver {

    override fun resolve(actor: AuthenticatedActor): UUID? {
        val authentication = SecurityContextHolder.getContext().authentication
            ?: return null

        if (!authentication.isAuthenticated) return null
        if (authentication.name != actor.subject) return null

        return hikers.findByEmail(actor.subject)?.id
    }
}