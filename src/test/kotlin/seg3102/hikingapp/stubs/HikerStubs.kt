package seg3102.hikingapp.stubs

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AdministratorAuthority
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AuthenticatedHikerResolver
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.shared.DomainEvent
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import java.util.UUID

/**
 * In-memory HikerRepository. It stores and returns copies, like a real database would, so a change
 * is only visible after save(): a facade that forgets to save makes the contracts fail.
 */
class InMemoryHikerRepository : HikerRepository {
    val records: MutableMap<UUID, Hiker> = linkedMapOf()

    override fun findByEmail(email: String): Hiker? = records.values.find { it.email == email }?.let { copyOf(it) }

    override fun findById(id: UUID): Hiker? = records[id]?.let { copyOf(it) }

    override fun findAll(): List<Hiker> =
        records.values.map { copyOf(it) }

    override fun save(hiker: Hiker) {
        records[hiker.id] = copyOf(hiker)
    }

    private fun copyOf(h: Hiker): Hiker = Hiker(
        h.id, h.email, h.dateOfBirth, h.personalInformation, h.passwordHash,
        h.waiverAcceptance, h.membershipStatus, h.certification, h.organizerLevel
    )
}

/** Stub of the Authentication and Authorization decision "administrator with a valid session". */
class StubAdministratorAuthority : AdministratorAuthority {
    val administrators: MutableSet<String> = linkedSetOf()
    val expiredSessions: MutableSet<String> = linkedSetOf()

    override fun isAdministrator(actor: AuthenticatedActor): Boolean =
        actor.subject in administrators && actor.subject !in expiredSessions
}

/** Stub of the trusted-actor to hiker-account resolution. */
class StubAuthenticatedHikerResolver : AuthenticatedHikerResolver {
    val accounts: MutableMap<String, UUID?> = linkedMapOf()
    val expiredSessions: MutableSet<String> = linkedSetOf()

    override fun resolve(actor: AuthenticatedActor): UUID? =
        if (actor.subject in expiredSessions) null else accounts[actor.subject]
}

/** Domain event emitter stub that records everything emitted, in order. */
class RecordingDomainEventEmitter : DomainEventEmitter {
    val events: MutableList<DomainEvent> = mutableListOf()

    override fun emit(event: DomainEvent) {
        events.add(event)
    }
}
