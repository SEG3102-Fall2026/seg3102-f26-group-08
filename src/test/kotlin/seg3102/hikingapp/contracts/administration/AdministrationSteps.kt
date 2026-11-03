package seg3102.hikingapp.contracts.administration

import io.cucumber.datatable.DataTable
import io.cucumber.java8.En
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.dtos.queries.UpdateHikerCertificationDto
import seg3102.hikingapp.application.dtos.queries.UpdateHikerMembershipStatusDto
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerCertificationRecorded
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerMembershipStatusUpdated
import seg3102.hikingapp.domain.HikerandOrganizerManagement.LeaderCertification
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Step definitions of update_hiker_membership_status.feature and update_hiker_certification.feature.
 * Step wording that other features also use ("the command returns true", the application clock, ...) was made
 * specific in these two features because Cucumber glue is global and identical texts are ambiguous.
 */
class AdministrationSteps : En {
    private val f = AdministrationFixture()

    private fun invoked(): Boolean = assertNotNull(f.result, "the command was not invoked")
    private fun beforeTarget(): HikerState = f.before.hikers.getValue(f.targetId)
    private fun nowTarget(): HikerState = HikerState.of(f.target())

    private fun assertNoChangeAndNoEvents() {
        assertEquals(f.before, f.snapshot(), "a rejected command must not change any record or emit an event")
    }

    private fun assertMembershipEvent(expectedNew: MembershipStatus) {
        val event = assertIs<HikerMembershipStatusUpdated>(f.newEvents().single(), "exactly one change event is expected")
        assertEquals(f.targetId, event.hikerId)
        assertEquals(beforeTarget().membershipStatus, event.previousStatus)
        assertEquals(expectedNew, event.newStatus)
        assertEquals(f.actor.subject, event.updatedBy)
        assertEquals(f.clock.instant(), event.occurredAt)
    }

    private fun assertCertificationEvent(expectedLevel: SkillLevel) {
        val event = assertIs<HikerCertificationRecorded>(f.newEvents().single(), "exactly one change event is expected")
        assertEquals(f.targetId, event.hikerId)
        assertEquals(f.certificateNumber, event.certificateNumber)
        assertEquals(f.issueDate, event.issueDate)
        assertEquals(f.expiryDate, event.expiryDate)
        assertEquals(expectedLevel, event.organizerLevel)
        assertEquals(f.actor.subject, event.recordedBy)
        assertEquals(f.clock.instant(), event.occurredAt)
    }

    init {
        // ---------------------------------------------------------------- givens: actors
        Given("administrator {string} is authenticated with actor subject {string}") { name: String, subject: String ->
            f.actor = AuthenticatedActor(subject)
            f.authority.administrators += subject
            f.resolver.accounts[subject] = null // administrators are not hikers (D1 assumption 1)
        }
        Given("trusted authenticated actor subject {string} resolves to the target hiker") { subject: String ->
            f.actor = AuthenticatedActor(subject)
            f.resolver.accounts[subject] = f.targetId
            f.authority.administrators -= subject
        }
        Given("trusted authenticated actor subject {string} resolves to the target hiker without administrator authority") { subject: String ->
            f.actor = AuthenticatedActor(subject)
            f.resolver.accounts[subject] = f.targetId
            f.authority.administrators -= subject
        }
        Given("trusted authenticated actor subject {string} resolves to organizer {string} without administrator authority") { subject: String, name: String ->
            f.actor = AuthenticatedActor(subject)
            val organizer = f.seedHiker(UUID.nameUUIDFromBytes(name.toByteArray()), name, SkillLevel.ADVANCED)
            organizer.recordCertification(
                LeaderCertification.create("NCC-${name.uppercase()}-1", LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-01")),
                SkillLevel.ADVANCED
            )
            f.hikers.save(organizer)
            f.resolver.accounts[subject] = organizer.id
            f.authority.administrators -= subject
        }
        Given("the administrator's authenticated session has expired") {
            f.authority.expiredSessions += f.actor.subject
            f.resolver.expiredSessions += f.actor.subject
        }

        // ---------------------------------------------------------------- givens: target hiker
        Given("hiker {string} exists with ACTIVE membership") { id: String ->
            f.targetId = UUID.fromString(id)
            f.seedTarget(SkillLevel.BEGINNER)
        }
        Given("hiker {string} exists with ACTIVE membership and BEGINNER skill") { id: String ->
            f.targetId = UUID.fromString(id)
            f.seedTarget(SkillLevel.BEGINNER)
        }
        Given("that hiker has one CONFIRMED sign-up and one WAITLISTED sign-up") {
            f.signUps += RecordedSignUp(UUID.randomUUID(), f.targetId, "CONFIRMED")
            f.signUps += RecordedSignUp(UUID.randomUUID(), f.targetId, "WAITLISTED")
        }
        Given("that hiker has no leader certification and no organizer level") {
            val hiker = f.target()
            assertNull(hiker.certification)
            assertNull(hiker.organizerLevel)
        }
        Given("the target hiker has {word} membership") { status: String ->
            val hiker = f.target()
            hiker.changeMembershipStatus(MembershipStatus.valueOf(status))
            f.hikers.save(hiker)
        }
        Given("the target hiker has certificate {string} and {word} organizer level") { number: String, level: String ->
            val hiker = f.target()
            hiker.recordCertification(
                LeaderCertification.create(number, LocalDate.parse("2025-10-01"), LocalDate.parse("2026-12-31")),
                SkillLevel.valueOf(level)
            )
            f.hikers.save(hiker)
        }
        Given("the target hiker does not exist") {
            f.hikers.records -= f.targetId
        }

        // ---------------------------------------------------------------- givens: DTOs
        Given("the UpdateHikerMembershipStatusDto has hikerId {string}") { id: String ->
            f.targetId = UUID.fromString(id)
        }
        Given("membershipStatus in the UpdateHikerMembershipStatusDto is {word}") { status: String ->
            f.membershipStatus = MembershipStatus.valueOf(status)
        }
        Given("the UpdateHikerCertificationDto contains:") { table: DataTable ->
            val values: Map<String, String> = table.asLists().associate { row -> row[0] to row[1] }
            f.targetId = UUID.fromString(values.getValue("hikerId"))
            f.certificateNumber = values.getValue("certificateNumber")
            f.issueDate = LocalDate.parse(values.getValue("issueDate"))
            f.expiryDate = LocalDate.parse(values.getValue("expiryDate"))
            f.organizerLevel = SkillLevel.valueOf(values.getValue("organizerLevel"))
        }
        Given("organizerLevel in the UpdateHikerCertificationDto is {word}") { level: String ->
            f.organizerLevel = SkillLevel.valueOf(level)
        }

        // ---------------------------------------------------------------- whens
        When("the application command updateHikerMembershipStatus is invoked with that actor and UpdateHikerMembershipStatusDto") {
            f.before = f.snapshot()
            f.result = f.command.updateHikerMembershipStatus(
                f.actor, UpdateHikerMembershipStatusDto(f.targetId, f.membershipStatus)
            )
        }
        When("the application command updateHikerCertification is invoked with that actor and UpdateHikerCertificationDto") {
            f.before = f.snapshot()
            f.result = f.command.updateHikerCertification(
                f.actor,
                UpdateHikerCertificationDto(f.targetId, f.certificateNumber, f.issueDate, f.expiryDate, f.organizerLevel)
            )
        }

        // ---------------------------------------------------------------- thens: result
        Then("the administration command returns true") {
            assertEquals(true, invoked())
        }
        Then("the administration command returns false") {
            assertEquals(false, invoked())
            assertEquals(f.before.events, f.events.events.toList(), "a rejected command emits no change event")
        }

        // ---------------------------------------------------------------- thens: membership status
        Then("the target hiker's membershipStatus becomes {word}") { status: String ->
            val expected = MembershipStatus.valueOf(status)
            assertEquals(expected, nowTarget().membershipStatus)
            assertMembershipEvent(expected)
        }
        Then("the target hiker's membershipStatus remains {word}") { status: String ->
            assertEquals(MembershipStatus.valueOf(status), nowTarget().membershipStatus)
        }
        Then("the existing CONFIRMED and WAITLISTED sign-ups and their associations are unchanged") {
            assertEquals(f.before.signUps, f.signUps.toList())
            assertEquals(listOf("CONFIRMED", "WAITLISTED"), f.signUps.map { it.status })
            assertTrue(f.signUps.all { it.hikerId == f.targetId })
        }
        Then("the hiker's personal information, skill, certification and organizer level are unchanged") {
            val old = beforeTarget()
            val now = nowTarget()
            assertEquals(old.personalInformation, now.personalInformation)
            assertEquals(old.personalInformation.skillLevel, now.personalInformation.skillLevel)
            assertEquals(old.certification, now.certification)
            assertEquals(old.organizerLevel, now.organizerLevel)
        }
        Then("the hiker is ineligible for new sign-ups") {
            assertFalse(f.target().isActiveMember())
        }
        Then("membership no longer blocks new sign-ups subject to the other eligibility rules") {
            assertTrue(f.target().isActiveMember())
        }
        Then("existing sign-ups are unchanged") {
            assertEquals(f.before.signUps, f.signUps.toList())
        }
        Then("all existing sign-ups are unchanged") {
            assertEquals(f.before.signUps, f.signUps.toList())
        }
        Then("all hiker records and sign-ups are unchanged") {
            assertEquals(f.before.hikers, f.snapshot().hikers)
            assertEquals(f.before.signUps, f.signUps.toList())
        }
        Then("no hiker is created and all existing records are unchanged") {
            assertNoChangeAndNoEvents()
            assertNull(f.hikers.records[f.targetId])
        }
        Then("no hiker or sign-up records change, no event is emitted and no notification is attempted") {
            assertNoChangeAndNoEvents()
        }

        // ---------------------------------------------------------------- thens: certification
        Then("a leader certification with number {string}, issue date {string} and expiry date {string} is recorded") { number: String, issue: String, expiry: String ->
            val expected = LeaderCertification(number, LocalDate.parse(issue), LocalDate.parse(expiry))
            assertEquals(expected, nowTarget().certification)
        }
        Then("that certification is associated with the target hiker") {
            assertTrue(f.hikers.findById(f.targetId)?.certification != null)
        }
        Then("the target hiker's organizer level becomes {word}") { level: String ->
            val expected = SkillLevel.valueOf(level)
            assertEquals(expected, nowTarget().organizerLevel)
            assertCertificationEvent(expected)
        }
        Then("the target hiker is an organizer") {
            assertTrue(f.target().isOrganizer())
        }
        Then("the target hiker's membership remains ACTIVE and skill remains BEGINNER") {
            val now = nowTarget()
            assertEquals(MembershipStatus.ACTIVE, now.membershipStatus)
            assertEquals(SkillLevel.BEGINNER, now.personalInformation.skillLevel)
        }
        Then("all personal information and existing sign-ups are unchanged") {
            assertEquals(beforeTarget().personalInformation, nowTarget().personalInformation)
            assertEquals(f.before.signUps, f.signUps.toList())
        }
        Then("the target hiker's recorded certification fields equal the DTO fields") {
            assertEquals(LeaderCertification(f.certificateNumber, f.issueDate, f.expiryDate), nowTarget().certification)
        }
        Then("the target hiker's membership and skill remain unchanged") {
            val old = beforeTarget()
            val now = nowTarget()
            assertEquals(old.membershipStatus, now.membershipStatus)
            assertEquals(old.personalInformation.skillLevel, now.personalInformation.skillLevel)
        }
        Then("the recorded certification equals the DTO's certificateNumber, issueDate and expiryDate") {
            assertEquals(LeaderCertification(f.certificateNumber, f.issueDate, f.expiryDate), nowTarget().certification)
        }
        Then("the target hiker's skill remains BEGINNER") {
            assertEquals(SkillLevel.BEGINNER, nowTarget().personalInformation.skillLevel)
        }
        Then("no certification is recorded and no organizer level is assigned") {
            val now = nowTarget()
            assertNull(now.certification)
            assertNull(now.organizerLevel)
        }
        Then("the target hiker's records are unchanged") {
            assertEquals(beforeTarget(), nowTarget())
        }
        Then("all hiker records are unchanged") {
            assertEquals(f.before.hikers, f.snapshot().hikers)
        }
        Then("no hiker, certification or organizer association is created") {
            assertNoChangeAndNoEvents()
            assertNull(f.hikers.records[f.targetId])
        }
    }
}
