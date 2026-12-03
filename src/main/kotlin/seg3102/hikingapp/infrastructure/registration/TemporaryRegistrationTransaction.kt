package seg3102.hikingapp.infrastructure.registration

import seg3102.hikingapp.domain.HikerandOrganizerManagement.RegistrationTransaction

/** Legacy in-memory adapter; no longer a Spring bean. PostgreSQL is used instead. */
class TemporaryRegistrationTransaction(
    private val store: TemporaryRegistrationStore
) : RegistrationTransaction {

    override fun <T> atomic(operation: () -> T): T =
        synchronized(store.transactionLock) {
            val hikersBefore = HashMap(store.hikers)
            val invitationsBefore = HashMap(store.invitations)

            try {
                operation()
            } catch (exception: Throwable) {
                store.hikers.clear()
                store.hikers.putAll(hikersBefore)

                store.invitations.clear()
                store.invitations.putAll(invitationsBefore)

                throw exception
            }
        }
}