package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import java.util.UUID

/**
 * Domain service port. Returns the identifier of the hiker account behind the trusted actor,
 * or null when the session is no longer valid or the actor has no hiker account (for example an administrator).
 * Stubbed in the contracts; the real implementation comes from Authentication and Authorization in deliverable 3.
 */
interface AuthenticatedHikerResolver {
    fun resolve(actor: AuthenticatedActor): UUID?

    /** Sequence-diagram name; resolve already checks session validity. */
    fun resolveValidHikerId(actor: AuthenticatedActor): UUID? = resolve(actor)
}
