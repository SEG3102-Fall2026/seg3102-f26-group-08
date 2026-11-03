package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor

/**
 * Domain service port. True only if the actor holds administrator authority AND
 * the authenticated session is still valid. Stubbed in the contracts; the real
 * implementation comes from Authentication and Authorization in deliverable 3.
 */
interface AdministratorAuthority {
    fun isAdministrator(actor: AuthenticatedActor): Boolean
}