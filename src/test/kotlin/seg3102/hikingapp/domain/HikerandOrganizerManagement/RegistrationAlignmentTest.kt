package seg3102.hikingapp.domain.HikerandOrganizerManagement

import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.contracts.HikerContractFixture
import seg3102.hikingapp.application.usecases.implementation.UpdateHikerApplication
import seg3102.hikingapp.stubs.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.Clock
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.*

class RegistrationAlignmentTest {
    private fun registration(email: String = "alex@example.com", code: String = "INVITE") =
        RegisterHikerDto(code, "Alex", email, "example-password", "613-555-0101", "10 Bank Street",
            LocalDate.parse("2000-10-10"), "Sam", "613-555-0102", SkillLevel.BEGINNER, true)

    private fun fixture() = HikerContractFixture().also { it.invitations.records["INVITE"] = false }

    @Test
    fun `diagram order and events only after commit`() {
        val f = fixture()
        f.events.onEmit = {
            assertEquals("commit", f.calls.last())
            assertEquals(1, f.hikers.records.size)
            assertEquals(true, f.invitations.records["INVITE"])
        }
        val id = assertNotNull(f.registerCommand.registerHiker(registration()))
        assertEquals(listOf("findByCode", "existsByEmail", "factory.create", "password.hash",
            "hiker.save", "invitation.save", "commit"), f.calls)
        assertEquals(listOf(HikerRegistered::class, InvitationUsed::class), f.events.emitted.map { it::class })
        val waiver = assertNotNull(f.hikers.find(id)?.waiver)
        assertEquals(f.clock.zone, waiver.zone)
        assertTrue(waiver.accepted)
    }

    private fun rollback(configure: (HikerContractFixture) -> Unit) {
        val f = fixture()
        f.seed("Existing")
        val before = f.snapshot()
        configure(f)
        assertFailsWith<IllegalStateException> { f.registerCommand.registerHiker(registration()) }
        assertEquals(before, f.snapshot(), "Both stores and events must be unchanged after failure")
        assertEquals("rollback", f.calls.last())
    }

    @Test
    fun `failure after writing hiker rolls back`() = rollback { it.hikers.failAfterSave = true }

    @Test
    fun `failure after consuming invitation rolls back both stores`() = rollback { it.invitations.failAfterSave = true }

    @Test
    fun `commit failure rolls back both stores and emits nothing`() = rollback { it.failAtCommit = true }

    @Test
    fun `invalid input still follows lookup order without creating or hashing`() {
        val f = fixture()
        val before = f.snapshot()
        assertNull(f.registerCommand.registerHiker(registration().copy(names = "")))
        assertEquals(listOf("findByCode", "existsByEmail", "commit"), f.calls)
        assertEquals(before, f.snapshot())
    }

    private fun race(first: RegisterHikerDto, second: RegisterHikerDto) {
        val f = fixture()
        f.invitations.records["OTHER"] = false
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)
        try {
            val results = listOf(first, second).map { dto ->
                pool.submit(Callable { start.await(); f.registerCommand.registerHiker(dto) })
            }
            start.countDown()
            val ids = results.map { it.get(10, TimeUnit.SECONDS) }
            assertEquals(1, ids.count { it != null })
            assertEquals(1, f.hikers.records.size)
            assertEquals(1, f.invitations.records.values.count { it })
            assertEquals(2, f.events.emitted.size)
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `concurrent reuse of invitation creates only one hiker`() =
        race(registration(), registration(email = "bea@example.com"))

    @Test
    fun `concurrent duplicate email consumes only one invitation`() =
        race(registration(), registration(code = "OTHER"))

    @Test
    fun `missing authenticated hiker leaves all records unchanged`() {
        val f = fixture()
        f.resolver.accounts[f.actor.subject] = java.util.UUID.randomUUID()
        val before = f.snapshot()
        assertFalse(f.updateCommand.updateHikerPersonalInformation(f.actor,
            UpdateHikerPersonalInformationDto("Alex", "phone", "address", "Sam", "phone", SkillLevel.EXPERT)))
        assertEquals(before, f.snapshot())
    }

    @Test
    fun `profile update preserves birth date and all organizer credentials`() {
        val repository = InMemoryHikerRepository()
        val resolver = StubAuthenticatedHikerResolver()
        val events = RecordingDomainEventEmitter()
        val id = UUID.randomUUID()
        val birth = LocalDate.parse("2000-10-10")
        val waiver = WaiverAcceptance(ZonedDateTime.parse("2026-01-01T12:00:00-05:00[America/Toronto]"))
        val certificate = LeaderCertification("NCC-42", LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-01"))
        val hiker = Hiker(id, "alex@example.com", birth,
            PersonalInformation("Alex", "old phone", "old address", "Sam", "old phone", SkillLevel.BEGINNER, birth),
            "existing hash", waiver, MembershipStatus.SUSPENDED, certificate, SkillLevel.ADVANCED)
        repository.save(hiker)
        val actor = AuthenticatedActor("alex")
        resolver.accounts[actor.subject] = id
        val facade = HikerFacade(repository, StubAdministratorAuthority(), resolver, events,
            Clock.fixed(waiver.acceptedAt.toInstant(), ZoneId.of("America/Toronto")))
        val update = UpdateHikerPersonalInformationDto("New name", "new phone", "new address", "Pat",
            "new contact phone", SkillLevel.EXPERT)
        assertTrue(UpdateHikerApplication(facade).updateHikerPersonalInformation(actor, update))
        val saved = assertNotNull(repository.findById(id))
        assertEquals(hiker.personalInformation.copy(names = update.names, phone = update.phone,
            homeAddress = update.homeAddress, emergencyContactName = update.emergencyContactName,
            emergencyContactPhone = update.emergencyContactPhone, skillLevel = update.skillLevel), saved.personalInformation)
        assertEquals(birth, saved.dateOfBirth)
        assertEquals(hiker.email, saved.email)
        assertEquals(hiker.passwordHash, saved.passwordHash)
        assertEquals(waiver, saved.waiverAcceptance)
        assertEquals(MembershipStatus.SUSPENDED, saved.membershipStatus)
        assertEquals(certificate, saved.certification)
        assertEquals(SkillLevel.ADVANCED, saved.organizerLevel)
        assertTrue(saved.isOrganizer())
        assertEquals(1, events.events.size)
    }
}
