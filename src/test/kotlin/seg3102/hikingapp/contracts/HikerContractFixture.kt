package seg3102.hikingapp.contracts

import io.cucumber.datatable.DataTable
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.shared.*
import seg3102.hikingapp.application.usecases.implementation.*
import java.time.*
import seg3102.hikingapp.stubs.StubHikerFactory
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Test observation schema, not production domain classes.
data class Waiver(val time: Instant, val guardian: String? = null, val guardianTime: Instant? = null,
    val zone: ZoneId = ZoneOffset.UTC, val accepted: Boolean = true, val guardianAccepted: Boolean? = guardianTime?.let { true })
data class HikerRecord(val id: UUID, val email: String, val birth: LocalDate,
    val personal: UpdateHikerPersonalInformationDto, val hash: List<Byte>, val waiver: Waiver?,
    val membership: MembershipStatus = MembershipStatus.ACTIVE,
    val certification: String? = null, val organizerLevel: SkillLevel? = null)
data class SignUpRecord(val id: UUID, val hiker: UUID, val status: String)
class HikerRepositoryStub {
    var failAfterSave = false
    val records = linkedMapOf<UUID, HikerRecord>()
    fun save(hiker: HikerRecord) {
        records[hiker.id] = hiker
        check(!failAfterSave) { "Injected hiker save failure" }
    }
    fun find(id: UUID) = records[id]
    fun byEmail(email: String) = records.values.find { it.email == email }
}
class InvitationRepositoryStub : InvitationRepository {
 var failAfterSave = false
 val records = linkedMapOf<String, Boolean>()
 override fun findByCode(code: String) = records[code]?.let { Invitation(code, it) }
 override fun save(invitation: Invitation) {
     records[invitation.code] = invitation.used
     check(!failAfterSave) { "Injected invitation save failure" }
 }
}
class EventEmitterStub : DomainEventEmitter {
    val emitted = mutableListOf<Any>()
    val notifications = mutableListOf<Any>()
    var onEmit: (DomainEvent) -> Unit = {}
    override fun emit(event: DomainEvent) { onEmit(event); emitted.add(event) }
}
class AuthenticatedHikerResolverStub : AuthenticatedHikerResolver {
    val accounts = linkedMapOf<String, UUID?>()
    val expired = mutableSetOf<String>()
    override fun resolve(actor: AuthenticatedActor) = if (actor.subject in expired) null else accounts[actor.subject]
}
// Trusted JDK implementation. Fixed salt is solely for deterministic test fixtures.
class PasswordServiceStub {
    fun hash(value: String): List<Byte> {
        val spec = PBEKeySpec(value.toCharArray(), ByteArray(16) { (it + 1).toByte() }, 100_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.toList() }
        finally { spec.clearPassword() }
    }
    fun matches(value: String, hash: List<Byte>) = java.security.MessageDigest.isEqual(hash(value).toByteArray(), hash.toByteArray())
}
class HikerFactoryStub {
    fun seed(name: String, hash: List<Byte>) = HikerRecord(UUID.nameUUIDFromBytes(name.toByteArray()),
        "${name.lowercase()}@example.com", LocalDate.parse("2000-10-10"),
        UpdateHikerPersonalInformationDto(name, "613-555-0101", "10 Bank Street", "Sam", "613-555-0102", SkillLevel.BEGINNER),
        hash, Waiver(Instant.parse("2026-01-01T12:00:00Z")))
}
data class Snapshot(val hikers: Map<UUID, HikerRecord>, val invitations: Map<String, Boolean>,
    val signUps: List<SignUpRecord>, val events: List<Any>, val notifications: List<Any>)
class HikerContractFixture {
    // Shared with the other features: set by "the application clock is ..." in contracts/shared/SharedSteps.
    var clock: Clock
        get() = seg3102.hikingapp.contracts.shared.ScenarioContext.clock
        set(value) { seg3102.hikingapp.contracts.shared.ScenarioContext.clock = value }
    val hikers = HikerRepositoryStub()
    val invitations = InvitationRepositoryStub()
    val events = EventEmitterStub()
    val passwords = PasswordServiceStub()
    val resolver = AuthenticatedHikerResolverStub()
    val factory = HikerFactoryStub()
    val signUps = mutableListOf<SignUpRecord>()
    val names = linkedMapOf<String, UUID>()
    var actor = AuthenticatedActor("hiker-alex")
    val fields = linkedMapOf<String, String?>()
    lateinit var registration: RegisterHikerDto
    lateinit var update: UpdateHikerPersonalInformationDto
    lateinit var before: Snapshot
    var id: UUID? = null
    var result: Boolean? = null
    val calls = mutableListOf<String>()
    var failAtCommit = false
    private val repository = object : HikerRepository {
        override fun findById(id: UUID): Hiker? =
            hikers.find(id)?.toDomain()
        override fun findByEmail(email: String): Hiker? {
            calls += "existsByEmail"
            return hikers.byEmail(email)?.toDomain()
        }
        override fun findAll(): List<Hiker> =
            hikers.records.keys.mapNotNull { id -> hikers.find(id)?.toDomain() }
        override fun save(hiker: Hiker) {
            calls += "hiker.save"
            hikers.save(hiker.toRecord())
        }
    }
    private fun facade(): HikerFacade = HikerFacade(repository, object : AdministratorAuthority {
        override fun isAdministrator(actor: AuthenticatedActor) = false
    }, resolver, events, clock, RegistrationServices(object : InvitationRepository {
        override fun findByCode(code: String): Invitation? {
            calls += "findByCode"
            return invitations.findByCode(code)
        }
        override fun save(invitation: Invitation) {
            check(invitation.used) { "Invitation must be marked used before saving" }
            calls += "invitation.save"
            invitations.save(invitation)
        }
    }, object : HikerFactory {
        private val delegate = StubHikerFactory(object : PasswordService {
            override fun hash(password: String): String {
                calls += "password.hash"
                return java.util.Base64.getEncoder().encodeToString(passwords.hash(password).toByteArray())
            }
        })
        override fun create(hikerInfo: RegisterHikerDto, now: ZonedDateTime): Hiker {
            calls += "factory.create"
            return delegate.create(hikerInfo, now)
        }
    }, object : RegistrationTransaction {
        override fun <T> atomic(operation: () -> T): T = synchronized(hikers) {
            val oldHikers = hikers.records.toMap()
            val oldInvitations = invitations.records.toMap()
            try {
                val result = operation()
                check(!failAtCommit) { "Injected commit failure" }
                calls += "commit"
                result
            } catch (failure: Throwable) {
                hikers.records.clear(); hikers.records.putAll(oldHikers)
                invitations.records.clear(); invitations.records.putAll(oldInvitations)
                calls += "rollback"
                throw failure
            }
        }
    }))
    val registerCommand: RegisterHiker get() = RegisterHikerApplication(facade())
    val updateCommand: UpdateHiker get() = UpdateHikerApplication(facade())
    fun seed(name: String): UUID = names.getOrPut(name) {
        val h = factory.seed(name, passwords.hash("existing-password")); hikers.save(h)
        signUps += SignUpRecord(UUID.randomUUID(), h.id, "CONFIRMED")
        signUps += SignUpRecord(UUID.randomUUID(), h.id, "WAITLISTED")
        h.id
    }
    fun profile(name: String) = requireNotNull(hikers.find(names.getValue(name)))
    fun snapshot() = Snapshot(hikers.records.toMap(), invitations.records.toMap(), signUps.toList(), events.emitted.toList(), events.notifications.toList())
    fun dto(): RegisterHikerDto {
        fun v(key: String) = requireNotNull(fields[key]) { "Missing fixture field $key" }
        return RegisterHikerDto(v("invitationCode"), v("names"), v("email"), v("password"), v("phone"), v("homeAddress"),
            LocalDate.parse(v("dateOfBirth")), v("emergencyContactName"), v("emergencyContactPhone"),
            SkillLevel.valueOf(v("skillLevel")), v("waiverAccepted").toBooleanStrict(), fields["guardianName"], fields["guardianWaiverAccepted"]?.toBooleanStrict())
    }
    companion object {
        fun nullable(value: String): String? = value.trim().let { if (it == "null") null else it.removeSurrounding("\"") }
        fun nullableTable(table: DataTable): Map<String, String?> = table.asLists().associate {
            require(it.size == 2); it[0] to nullable(it[1])
        }
    }
}

private fun HikerRecord.toDomain() = Hiker(id, email, birth,
    PersonalInformation(personal.names, personal.phone, personal.homeAddress,
        personal.emergencyContactName, personal.emergencyContactPhone, personal.skillLevel, birth),
    java.util.Base64.getEncoder().encodeToString(hash.toByteArray()),
    requireNotNull(waiver).let { WaiverAcceptance(it.time.atZone(it.zone), it.guardian, it.guardianTime?.atZone(it.zone), it.accepted, it.guardianAccepted) },
    membership, certification?.let { LeaderCertification(it, LocalDate.MIN, LocalDate.MAX) }, organizerLevel)

private fun Hiker.toRecord() = HikerRecord(id, email, dateOfBirth,
    personalInformation.let { UpdateHikerPersonalInformationDto(it.names, it.phone, it.homeAddress,
        it.emergencyContactName, it.emergencyContactPhone, it.skillLevel) },
    java.util.Base64.getDecoder().decode(passwordHash).toList(),
    waiverAcceptance.let { Waiver(it.acceptedAt.toInstant(), it.guardianName, it.guardianAcceptedAt?.toInstant(),
        it.acceptedAt.zone, it.waiverAccepted, it.guardianWaiverAccepted) },
    membershipStatus, certification?.certificateNumber, organizerLevel)
