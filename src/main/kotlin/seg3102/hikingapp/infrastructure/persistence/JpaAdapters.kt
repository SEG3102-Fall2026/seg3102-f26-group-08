package seg3102.hikingapp.infrastructure.persistence

import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.NotificationsandReminders.HikeLookup
import seg3102.hikingapp.domain.NotificationsandReminders.TrailLookup
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminder
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderRepository
import seg3102.hikingapp.domain.TrailCatalog.*
import java.time.LocalDate
import java.util.UUID

@Repository
@Transactional
class JpaHikerRepository(private val em: EntityManager) : HikerRepository,
    seg3102.hikingapp.domain.HikeManagement.HikerLookup,
    seg3102.hikingapp.domain.NotificationsandReminders.HikerLookup {
    override fun findById(id: UUID) = em.find(HikerRecord::class.java, id)?.toDomain()
    override fun findByEmail(email: String) = em.createQuery("select h from HikerRecord h where h.email = :email", HikerRecord::class.java)
        .setParameter("email", normalizedEmail(email)).resultList.firstOrNull()?.toDomain()
    override fun existsByEmail(email: String): Boolean = findByEmail(email) != null ||
        em.find(AdministratorRecord::class.java, normalizedEmail(email)) != null
    override fun save(hiker: Hiker) { em.merge(hiker.toRecord()) }
    override fun findAll(): List<Hiker> = em.createQuery("select h from HikerRecord h", HikerRecord::class.java).resultList.map { it.toDomain() }
}

@Repository
@Transactional
class JpaInvitationRepository(private val em: EntityManager) : InvitationRepository {
    // Lock the invitation until RegistrationTransaction commits, preventing simultaneous reuse.
    override fun findByCode(code: String): Invitation? = em.find(InvitationRecord::class.java, code, LockModeType.PESSIMISTIC_WRITE)
        ?.let { Invitation(it.code, it.used) }
    override fun save(invitation: Invitation) { em.merge(InvitationRecord(invitation.code, invitation.used)) }
}

@Repository
@Transactional
class JpaAdministratorRepository(private val em: EntityManager) {
    fun findByEmail(email: String): AdministratorRecord? = em.find(AdministratorRecord::class.java, normalizedEmail(email))
    fun save(email: String, passwordHash: String) { em.merge(AdministratorRecord(normalizedEmail(email), passwordHash)) }
}

@Repository
@Transactional
class JpaTrailRepository(private val em: EntityManager, private val json: ObjectMapper) : TrailRepository, TrailLookup, TrailHikePolicy {
    override fun findById(id: UUID) = em.find(TrailRecord::class.java, id)?.toDomain(json)
    override fun findAll() = em.createQuery("select t from TrailRecord t order by t.name, t.id", TrailRecord::class.java)
        .resultList.map { it.toDomain(json) }
    override fun save(trail: Trail) { em.merge(trail.toRecord(json)) }
    override fun allowsHike(trailId: UUID, date: LocalDate) = findById(trailId)?.allowsHikeOn(date) == true
}

@Repository
@Transactional
class JpaSignUpRepository(private val em: EntityManager) : SignUpRepository {
    override fun findById(id: UUID) = em.find(SignUpRecord::class.java, id)?.toDomain()
    override fun findByHikeId(hikeId: UUID) = em.createQuery("select s from SignUpRecord s where s.hikeId = :id", SignUpRecord::class.java)
        .setParameter("id", hikeId).resultList.map { it.toDomain() }.sortedBy { it.signedUpAt.toInstant() }
    override fun findActiveByHikerAndHike(hikerId: UUID, hikeId: UUID) = em.createQuery(
        "select s from SignUpRecord s where s.hikerId = :hiker and s.hikeId = :hike and s.status <> :cancelled", SignUpRecord::class.java)
        .setParameter("hiker", hikerId).setParameter("hike", hikeId).setParameter("cancelled", SignUpStatus.CANCELLED.name)
        .resultList.firstOrNull()?.toDomain()
    override fun save(signUp: SignUp) { em.merge(signUp.toRecord()) }
    override fun findByHikerId(hikerId: UUID) = em.createQuery("select s from SignUpRecord s where s.hikerId = :id", SignUpRecord::class.java)
        .setParameter("id", hikerId).resultList.map { it.toDomain() }.sortedBy { it.signedUpAt.toInstant() }
}

@Repository
@Transactional
class JpaHikeRepository(private val em: EntityManager, private val json: ObjectMapper,
                        private val signUps: SignUpRepository) : HikeRepository, HikeLookup {
    override fun findById(id: UUID) = em.find(HikeRecord::class.java, id)?.toDomain(json)
    override fun save(hike: Hike) { em.merge(hike.toRecord(json)) }
    override fun confirmedHikers(hikeId: UUID) = signUps.confirmedHikerIds(hikeId)
    override fun findAll() = em.createQuery("select h from HikeRecord h", HikeRecord::class.java).resultList.map { it.toDomain(json) }
    fun findByTrailId(trailId: UUID) = em.createQuery("select h from HikeRecord h where h.trailId = :id", HikeRecord::class.java)
        .setParameter("id", trailId).resultList.map { it.toDomain(json) }
}

@Repository
@Transactional
class JpaHikeReminderRepository(private val em: EntityManager) : HikeReminderRepository {
    override fun existsForHike(hikeId: UUID) = em.createQuery("select count(r) from ReminderRecord r where r.hikeId = :id", java.lang.Long::class.java)
        .setParameter("id", hikeId).singleResult.toLong() > 0L
    override fun save(reminder: HikeReminder) { em.merge(reminder.toRecord()) }
}
