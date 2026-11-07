package seg3102.hikingapp.contracts.administration

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.UpdateHiker
import seg3102.hikingapp.application.usecases.implementation.UpdateHikerApplication
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.shared.DomainEvent
import seg3102.hikingapp.stubs.InMemoryHikerRepository
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.StubAdministratorAuthority
import seg3102.hikingapp.stubs.StubAuthenticatedHikerResolver
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Sign-ups belong to another aggregate: the contracts only observe that they are untouched. */
data class RecordedSignUp(val id: UUID, val hikerId: UUID, val status: String)

/** Comparable copy of a Hiker (Hiker itself compares by id only). */
data class HikerState(
    val id: UUID,
    val email: String,
    val dateOfBirth: LocalDate,
    val personalInformation: PersonalInformation,
    val passwordHash: String,
    val waiverAcceptance: WaiverAcceptance,
    val membershipStatus: MembershipStatus,
    val certification: LeaderCertification?,
    val organizerLevel: SkillLevel?
) {
    companion object {
        fun of(h: Hiker): HikerState = HikerState(
            h.id, h.email, h.dateOfBirth, h.personalInformation, h.passwordHash,
            h.waiverAcceptance, h.membershipStatus, h.certification, h.organizerLevel
        )
    }
}

data class AdministrationSnapshot(
    val hikers: Map<UUID, HikerState>,
    val signUps: List<RecordedSignUp>,
    val events: List<DomainEvent>,
    val notifications: List<Any>
)

class AdministrationFixture {
    val clock: Clock = Clock.fixed(Instant.parse("2026-10-10T16:00:00Z"), ZoneId.of("America/Toronto"))
    val hikers = InMemoryHikerRepository()
    val events = RecordingDomainEventEmitter()
    val authority = StubAdministratorAuthority()
    val resolver = StubAuthenticatedHikerResolver()
    val signUps: MutableList<RecordedSignUp> = mutableListOf()
    val notifications: MutableList<Any> = mutableListOf()

    private val facade = HikerFacade(hikers, authority, resolver, events, clock)
    val command: UpdateHiker = UpdateHikerApplication(facade)

    var actor = AuthenticatedActor("admin-morgan")
    var targetId: UUID = UUID.fromString("30000000-0000-0000-0000-000000000001")

    // Inputs of the commands. The defaults are changes that would be visible if wrongly applied.
    var membershipStatus = MembershipStatus.SUSPENDED
    var certificateNumber = "NCC-LEADER-42"
    var issueDate: LocalDate = LocalDate.parse("2026-10-01")
    var expiryDate: LocalDate = LocalDate.parse("2027-10-01")
    var organizerLevel = SkillLevel.ADVANCED

    var result: Boolean? = null
    lateinit var before: AdministrationSnapshot

    fun seedHiker(id: UUID, name: String, skill: SkillLevel): Hiker {
        val hiker = Hiker(
            id = id,
            email = "${name.lowercase().replace(' ', '.')}@example.com",
            dateOfBirth = LocalDate.parse("2000-10-10"),
            personalInformation = PersonalInformation(name, "613-555-0101", "10 Bank Street", "Sam", "613-555-0102", skill, LocalDate.parse("2000-10-10")),
            passwordHash = "hash-of-existing-password",
            waiverAcceptance = WaiverAcceptance(Instant.parse("2026-01-01T12:00:00Z"))
        )
        hikers.save(hiker)
        return hiker
    }

    fun seedTarget(skill: SkillLevel) {
        seedHiker(targetId, "Target Hiker", skill)
    }

    fun target(): Hiker = requireNotNull(hikers.findById(targetId)) { "the target hiker does not exist" }

    fun snapshot(): AdministrationSnapshot = AdministrationSnapshot(
        hikers.records.mapValues { HikerState.of(it.value) },
        signUps.toList(),
        events.events.toList(),
        notifications.toList()
    )

    fun newEvents(): List<DomainEvent> = events.events.drop(before.events.size)
}
