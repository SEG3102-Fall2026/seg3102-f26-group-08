package seg3102.hikingapp.infrastructure.persistence

import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import seg3102.hikingapp.domain.HikerandOrganizerManagement.RegistrationTransaction
import java.util.UUID

@Component
class JpaRegistrationTransaction(manager: PlatformTransactionManager) : RegistrationTransaction {
    private val template = TransactionTemplate(manager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }
    override fun <T> atomic(operation: () -> T): T {
        // Keep nullable return values (registration may be rejected without throwing).
        val box = template.execute { ResultBox(operation()) } ?: error("Registration transaction did not complete")
        return box.value
    }
    private data class ResultBox<T>(val value: T)
}

// Use at the infrastructure boundary around a whole hike mutation, not around individual saves.
// All callers changing an existing hike must use this same lock (including scheduler).
@Component
class HikeWriteTransaction(manager: PlatformTransactionManager, private val em: EntityManager) {
    private val template = TransactionTemplate(manager)
    fun <T> atomic(hikeId: UUID, operation: () -> T): T {
        val box = template.execute {
            em.find(HikeRecord::class.java, hikeId, LockModeType.PESSIMISTIC_WRITE)
            ResultBox(operation())
        } ?: error("Hike transaction did not complete")
        return box.value
    }
    private data class ResultBox<T>(val value: T)
}
