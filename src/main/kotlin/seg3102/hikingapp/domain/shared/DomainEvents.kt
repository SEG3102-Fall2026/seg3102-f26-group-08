package seg3102.hikingapp.domain.shared

/** Marker for every domain event. */
interface DomainEvent

/** Domain-side port. The contracts use a recording stub. */
interface DomainEventEmitter {
    fun emit(event: DomainEvent)
}