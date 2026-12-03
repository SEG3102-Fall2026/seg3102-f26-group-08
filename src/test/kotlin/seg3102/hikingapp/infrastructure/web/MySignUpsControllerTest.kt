package seg3102.hikingapp.infrastructure.web

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUp
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.time.Clock
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.util.UUID

@SpringBootTest(properties = [
    "app.seed.demo=true",
    "spring.datasource.url=jdbc:h2:mem:my-signups-http-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
])
@AutoConfigureMockMvc
class MySignUpsControllerTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val mapper: ObjectMapper,
    @Autowired private val hikes: HikeRepository,
    @Autowired private val hikers: HikerRepository,
    @Autowired private val signUps: SignUpRepository,
    @Autowired private val clock: Clock
) {
    private val alexId = UUID.fromString("00000000-0000-0000-0000-00000000b003")

    private fun login(email: String = "hiker@cairn.example"): MockHttpSession {
        val response = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        return response.request.getSession(false) as MockHttpSession
    }

    private fun mine(actor: MockHttpSession): JsonNode = mapper.readTree(mvc.get("/api/hikers/me/sign-ups") {
        session = actor
    }.andExpect { status { isOk() } }.andReturn().response.contentAsString)

    @Test
    fun `anonymous and admin-only accounts cannot read hiker registrations`() {
        mvc.get("/api/hikers/me/sign-ups").andExpect { status { isUnauthorized() } }
        mvc.get("/api/hikers/me/sign-ups") { session = login("admin@cairn.example") }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `session owner gets only their saved records even with another account in query parameters`() {
        val response = mvc.get("/api/hikers/me/sign-ups") {
            session = login()
            param("hikerId", "00000000-0000-0000-0000-00000000b004")
            param("actor", "dana@cairn.example")
        }.andExpect { status { isOk() } }.andReturn()
        val rows = mapper.readTree(response.response.contentAsString)
        assertEquals(4, rows.size())
        rows.forEach { row ->
            assertEquals(alexId, signUps.findById(UUID.fromString(row["signUpId"].asText()))!!.hikerId)
            assertFalse(row.has("hikerId"))
            assertFalse(row.has("email"))
        }
        val danaRows = mine(login("dana@cairn.example"))
        assertEquals(3, danaRows.size())
        val alexIds = rows.map { it["signUpId"].asText() }.toSet()
        assertTrue(danaRows.none { it["signUpId"].asText() in alexIds })
    }

    @Test
    fun `own history includes past closed and cancelled hikes sorted by date with safe detail links`() {
        val rows = mine(login())
        assertEquals(listOf("Past demo hike", "Cancelled demo hike", "Upcoming demo hike", "Pink Lake morning loop"),
            rows.map { it["title"].asText() })
        val starts = rows.map { OffsetDateTime.parse(it["startTime"].asText()).toInstant() }
        assertEquals(starts.sorted(), starts)
        assertEquals("CLOSED", rows[0]["hikeStatus"].asText())
        assertEquals("CONFIRMED", rows[0]["status"].asText())
        assertFalse(rows[0]["detailsAvailable"].asBoolean())
        assertEquals("CANCELLED", rows[1]["hikeStatus"].asText())
        assertEquals("CANCELLED", rows[1]["status"].asText())
        assertFalse(rows[1]["detailsAvailable"].asBoolean())
        assertTrue(rows[2]["detailsAvailable"].asBoolean())
        assertEquals("Demo Trail (synthetic)", rows[2]["trailName"].asText())
        assertNotNull(OffsetDateTime.parse(rows[2]["registrationDeadline"].asText()))
    }

    @Test
    fun `waitlisted hiker sees saved queue position and organizer with no sign-ups sees empty list`() {
        val evan = mine(login("evan@cairn.example"))
        assertEquals(1, evan.size())
        assertEquals("WAITLISTED", evan[0]["status"].asText())
        assertEquals(1, evan[0]["waitlistPosition"].asInt())
        assertEquals("Pink Lake morning loop", evan[0]["title"].asText())
        assertTrue(mine(login("organizer@cairn.example")).isEmpty)
    }

    @Test
    fun `inactive member can still read their registration history`() {
        val hiker = hikers.findByEmail("hiker@cairn.example")!!
        val previous = hiker.membershipStatus
        try {
            hiker.changeMembershipStatus(MembershipStatus.SUSPENDED)
            hikers.save(hiker)
            assertEquals(4, mine(login()).size())
        } finally {
            hiker.changeMembershipStatus(previous)
            hikers.save(hiker)
        }
    }

    @Test
    @DirtiesContext
    fun `new registration and cancelled history for the same hike survive logout and a new login`() {
        val now = ZonedDateTime.now(clock)
        val id = UUID.randomUUID()
        hikes.save(Hike(id, "Persistent new hike", "Test fixture",
            UUID.fromString("00000000-0000-0000-0000-00000000a001"),
            UUID.fromString("00000000-0000-0000-0000-00000000b001"),
            now.plusDays(30), 120, now.plusDays(29), 5))
        val cancelledId = UUID.randomUUID()
        signUps.save(SignUp(cancelledId, id, alexId, now.minusDays(1), SignUpStatus.CANCELLED))
        val actor = login()
        val created = mvc.post("/api/hikes/$id/sign-ups") { session = actor }
            .andExpect { status { isCreated() } }.andReturn()
        val signUpId = mapper.readTree(created.response.contentAsString)["signUpId"].asText()
        mvc.post("/api/auth/logout") { session = actor }.andExpect { status { isNoContent() } }
        val sameHike = mine(login()).filter { it["hikeId"].asText() == id.toString() }
        assertEquals(2, sameHike.size)
        assertEquals(setOf("CONFIRMED", "CANCELLED"), sameHike.map { it["status"].asText() }.toSet())
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(cancelledId)!!.status)
        val saved = sameHike.first { it["signUpId"].asText() == signUpId }
        assertEquals("Persistent new hike", saved["title"].asText())
        assertEquals("CONFIRMED", saved["status"].asText())
        assertEquals(id.toString(), saved["hikeId"].asText())
        assertEquals(alexId, signUps.findById(UUID.fromString(signUpId))!!.hikerId)
    }

    @Test
    @DirtiesContext
    fun `future closed hike remains visible in private history without a public detail link`() {
        val now = ZonedDateTime.now(clock)
        val id = UUID.randomUUID()
        hikes.save(Hike(id, "Closed future hike", "Test fixture",
            UUID.fromString("00000000-0000-0000-0000-00000000a001"),
            UUID.fromString("00000000-0000-0000-0000-00000000b001"),
            now.plusDays(30), 120, now.plusDays(29), 5, initialStatus = HikeStatus.CLOSED))
        signUps.save(SignUp(UUID.randomUUID(), id, alexId, now, SignUpStatus.CONFIRMED))
        val row = mine(login()).first { it["hikeId"].asText() == id.toString() }
        assertEquals("CONFIRMED", row["status"].asText())
        assertEquals("CLOSED", row["hikeStatus"].asText())
        assertFalse(row["detailsAvailable"].asBoolean())
    }
}
