package seg3102.hikingapp.contracts

import io.cucumber.datatable.DataTable
import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.*
import java.time.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import kotlin.test.*

class HikerBaselineSteps : En {
    private val f = HikerContractFixture()
    private fun created(): HikerRecord {
        val id = assertNotNull(f.id, "Registration must return a UUID")
        assertFalse(id in f.before.hikers)
        assertEquals(f.before.hikers.size + 1, f.hikers.records.size)
        f.before.hikers.forEach { (key, value) -> assertEquals(value, f.hikers.find(key)) }
        val hiker = assertNotNull(f.hikers.find(id), "Returned UUID must identify a stored hiker")
        val emitted = f.events.emitted.drop(f.before.events.size)
        assertEquals(2, emitted.size)
        val registered = assertIs<HikerRegistered>(emitted[0])
        assertEquals(id, registered.hikerId)
        assertEquals(f.clock.instant(), registered.occurredAt)
        assertEquals(hiker.personal.names, registered.personalInformation.names)
        assertEquals(f.clock.zone, registered.waiverAcceptance.acceptedAt.zone)
        assertTrue(registered.waiverAcceptance.waiverAccepted)
        assertEquals(hiker.birth, registered.personalInformation.dateOfBirth)
        assertEquals(hiker.waiver?.time, registered.waiverAcceptance.acceptedAt.toInstant())
        assertEquals(InvitationUsed(f.registration.invitationCode, id, f.clock.instant()), emitted[1])
        assertEquals(f.before.notifications, f.events.notifications)
        return hiker
    }
    private fun editable(name: String) { assertEquals(f.update, f.profile(name).personal) }
    private fun successfulUpdate() {
        assertEquals(true, f.result)
        val target = assertNotNull(f.resolver.resolve(f.actor), "A successful update needs a trusted hiker")
        val old = f.before.hikers.getValue(target)
        val updated = assertNotNull(f.hikers.find(target))
        assertEquals(old.copy(personal = f.update), updated, "Only editable fields may change")
        assertEquals(f.before.hikers.keys, f.hikers.records.keys)
        f.before.hikers.filterKeys { it != target }.forEach { (id, record) -> assertEquals(record, f.hikers.find(id)) }
        assertEquals(listOf(HikerPersonalInformationUpdated(target,
            PersonalInformation(f.update.names, f.update.phone, f.update.homeAddress,
                f.update.emergencyContactName, f.update.emergencyContactPhone, f.update.skillLevel, old.birth),
            f.clock.instant())), f.events.emitted.drop(f.before.events.size))
        assertEquals(f.before.notifications, f.events.notifications)
        assertEquals(f.before.signUps, f.signUps)
        assertEquals(f.before.invitations, f.invitations.records)
    }
    private fun noNewRecords() {
        assertEquals(f.before.hikers, f.hikers.records, "No hiker or embedded waiver may change")
        assertEquals(f.before.events, f.events.emitted); assertEquals(f.before.notifications, f.events.notifications)
    }
    init {
        Given("invitation code {string} exists and is unused") { code: String -> f.invitations.records[code] = false }
        Given("no hiker has email {string}") { email: String -> assertNull(f.hikers.byEmail(email)) }
        Given("the RegisterHikerDto contains:") { table: DataTable ->
            f.fields.putAll(HikerContractFixture.nullableTable(table)); f.registration = f.dto()
        }
        Given("dateOfBirth in the RegisterHikerDto is {string}") { value: String -> f.fields["dateOfBirth"] = value }
        Given("^guardianName in the RegisterHikerDto is (null|\"[^\"]*\")$") { value: String -> f.fields["guardianName"] = HikerContractFixture.nullable(value) }
        Given("^guardianWaiverAccepted in the RegisterHikerDto is (true|false|null)$") { value: String -> f.fields["guardianWaiverAccepted"] = HikerContractFixture.nullable(value) }
        Given("invitationCode in the RegisterHikerDto is {string}") { value: String -> f.fields["invitationCode"] = value }
        Given("^invitation code \"([^\"]*)\" is (absent|used)$") { code: String, state: String ->
            if (state == "absent") f.invitations.records.remove(code) else f.invitations.records[code] = true
        }
        Given("a hiker already exists with email {string}") { email: String ->
            val id = f.seed("Existing"); f.hikers.save(f.hikers.find(id)!!.copy(email = email))
        }
        Given("^the (names|email|password|phone|homeAddress|emergencyContactName|emergencyContactPhone) field in the RegisterHikerDto is empty$") { field: String -> f.fields[field] = "" }
        Given("waiverAccepted in the RegisterHikerDto is false") { f.fields["waiverAccepted"] = "false" }
        When("the application command registerHiker is invoked with that RegisterHikerDto") {
            f.registration = f.dto(); f.before = f.snapshot()
            f.id = f.registerCommand.registerHiker(f.registration)
        }
        Then("a new hiker is created with a returned UUID") { created(); Unit }
        Then("the hiker's names, email, phone, home address, birth date, emergency contact and skill level equal the DTO fields") {
            val h = created(); val d = f.registration
            assertEquals(d.email, h.email); assertEquals(d.dateOfBirth, h.birth)
            assertEquals(UpdateHikerPersonalInformationDto(d.names, d.phone, d.homeAddress, d.emergencyContactName, d.emergencyContactPhone, d.skillLevel), h.personal)
        }
        Then("the hiker's membershipStatus is ACTIVE") { assertEquals(MembershipStatus.ACTIVE, created().membership) }
        Then("the password is stored as a hash rather than the supplied plaintext") {
            val hash = created().hash; assertTrue(hash.isNotEmpty())
            assertNotEquals(f.registration.password.toByteArray().toList(), hash)
            assertTrue(f.passwords.matches(f.registration.password, hash))
        }
        Then("the hiker's waiver acceptance is recorded at {string}") { time: String -> assertEquals(OffsetDateTime.parse(time).toInstant(), assertNotNull(created().waiver).time) }
        Then("invitation code {string} is marked used") { code: String -> assertEquals(true, f.invitations.records[code]) }
        Then("the hiker can authenticate using the supplied credentials") {
            val h = assertNotNull(f.hikers.byEmail(f.registration.email))
            assertTrue(f.passwords.matches(f.registration.password, h.hash)); assertFalse(f.passwords.matches("wrong-password", h.hash))
        }
        Then("a new adult hiker is created with ACTIVE membership") {
            val h = created(); assertEquals(MembershipStatus.ACTIVE, h.membership)
            assertTrue(Period.between(h.birth, LocalDate.now(f.clock)).years >= 18)
            val waiver = assertNotNull(h.waiver); assertNull(waiver.guardian); assertNull(waiver.guardianTime)
        }
        Then("the waiver acceptance time is recorded") { assertEquals(f.clock.instant(), assertNotNull(created().waiver).time) }
        Then("a new minor hiker is created with ACTIVE membership") {
            val h = created(); assertEquals(MembershipStatus.ACTIVE, h.membership)
            assertTrue(Period.between(h.birth, LocalDate.now(f.clock)).years < 18)
        }
        Then("guardian name {string} and guardian waiver acceptance are recorded for that hiker") { name: String ->
            val w = assertNotNull(created().waiver); assertEquals(name, w.guardian); assertNotNull(w.guardianTime)
        }
        Then("hiker and guardian waiver acceptance times are {string}") { time: String ->
            val w = assertNotNull(created().waiver); val instant = OffsetDateTime.parse(time).toInstant()
            assertEquals(instant, w.time); assertEquals(instant, w.guardianTime)
        }
        Then("registration is rejected with a null result") { assertNull(f.id) }
        Then("no hiker or waiver record is created") { noNewRecords() }
        Then("no additional hiker or waiver record is created") { noNewRecords() }
        Then("invitation code {string} remains unused") { code: String -> assertEquals(false, f.invitations.records[code]) }
        Then("invitation code state is unchanged") { assertEquals(f.before.invitations, f.invitations.records) }
        Given("trusted authenticated actor subject {string} resolves to hiker {string}") { subject: String, name: String ->
            f.actor = AuthenticatedActor(subject); f.resolver.accounts[subject] = f.seed(name)
            // Shared with the sign-up and hike features, which resolve the same actor in their own fixtures.
            seg3102.hikingapp.contracts.shared.ScenarioContext.setActor(subject, name)
        }
        Given("Alex's email is {string} and birth date is {string}") { email: String, birth: String ->
            f.hikers.save(f.profile("Alex").copy(email = email, birth = LocalDate.parse(birth)))
        }
        Given("Alex has ACTIVE membership, no leader certification and no organizer level") {
            f.hikers.save(f.profile("Alex").copy(membership = MembershipStatus.ACTIVE, certification = null, organizerLevel = null))
        }
        Given("the UpdateHikerPersonalInformationDto contains:") { table: DataTable ->
            val values = HikerContractFixture.nullableTable(table)
            fun v(key: String) = requireNotNull(values[key])
            f.update = UpdateHikerPersonalInformationDto(v("names"), v("phone"), v("homeAddress"), v("emergencyContactName"), v("emergencyContactPhone"), SkillLevel.valueOf(v("skillLevel")))
        }
        Given("^Alex has (ACTIVE|EXPIRED|SUSPENDED) membership$") { status: String -> f.hikers.save(f.profile("Alex").copy(membership = MembershipStatus.valueOf(status))) }
        Given("trusted authenticated actor subject {string} resolves to an administrator with no hiker account") { subject: String ->
            f.actor = AuthenticatedActor(subject); f.resolver.accounts[subject] = null
            seg3102.hikingapp.contracts.shared.ScenarioContext.setActor(subject, null)
        }
        Given("the trusted actor's authenticated session has expired") {
            f.resolver.expired += f.actor.subject
            seg3102.hikingapp.contracts.shared.ScenarioContext.sessionExpired = true
        }
        When("the application command updateHikerPersonalInformation is invoked with that actor and UpdateHikerPersonalInformationDto") {
            f.before = f.snapshot()
            f.result = f.updateCommand.updateHikerPersonalInformation(f.actor, f.update)
            // "the command returns true/false" are defined once in contracts/shared/SharedSteps.
            seg3102.hikingapp.contracts.shared.ScenarioContext.recordResult(f.result!!) { successfulUpdate() }
        }
        Then("Alex's names, phone, address, emergency contact and skill equal the DTO fields") { editable("Alex") }
        Then("Alex's editable profile fields equal the DTO fields") { editable("Alex") }
        Then("Bea's editable profile fields equal the DTO fields") { editable("Bea") }
        Then("Alex's email remains {string} and birth date remains {string}") { email: String, birth: String ->
            assertEquals(email, f.profile("Alex").email); assertEquals(LocalDate.parse(birth), f.profile("Alex").birth)
        }
        Then("Alex's membership, certification and organizer level are unchanged") {
            val old = f.before.hikers.getValue(f.names.getValue("Alex")); val now = f.profile("Alex")
            assertEquals(old.membership, now.membership); assertEquals(old.certification, now.certification); assertEquals(old.organizerLevel, now.organizerLevel)
        }
        Then("Alex's password and recorded waiver acceptance are unchanged") {
            val old = f.before.hikers.getValue(f.names.getValue("Alex")); val now = f.profile("Alex")
            assertEquals(old.hash, now.hash); assertEquals(old.waiver, now.waiver)
        }
        Then("^Alex's membership remains (ACTIVE|EXPIRED|SUSPENDED)$") { status: String -> assertEquals(MembershipStatus.valueOf(status), f.profile("Alex").membership) }
        Then("all existing sign-ups remain unchanged") { assertEquals(f.before.signUps, f.signUps) }
        Then("Alex's profile is unchanged") { assertEquals(f.before.hikers[f.names["Alex"]], f.profile("Alex")) }
        Then("all hiker profiles are unchanged") { assertEquals(f.before.hikers, f.hikers.records) }
        Then("no domain records change and no notification is attempted") {
            // The sign-up features register their own check through ScenarioContext.
            seg3102.hikingapp.contracts.shared.ScenarioContext.noChangeCheck?.invoke() ?: assertEquals(f.before, f.snapshot())
        }
    }
}
