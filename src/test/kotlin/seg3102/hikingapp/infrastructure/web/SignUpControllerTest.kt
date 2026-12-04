package seg3102.hikingapp.infrastructure.web

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doThrow
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpStatus
import java.time.Clock
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest(properties = [
    "app.seed.demo=true",
    "spring.datasource.url=jdbc:h2:mem:signup-http-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
])
@AutoConfigureMockMvc
class SignUpControllerTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val mapper: ObjectMapper,
    @Autowired private val hikes: HikeRepository,
    @Autowired private val hikers: HikerRepository,
    @Autowired private val signUps: SignUpRepository,
    @Autowired private val clock: Clock
) {
    @MockBean private lateinit var emails: SignUpEmailService
    private val alexId = UUID.fromString("00000000-0000-0000-0000-00000000b003")

    private fun login(email: String = "hiker@cairn.example"): MockHttpSession {
        val response = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        return response.request.getSession(false) as MockHttpSession
    }

    private fun hike(capacity: Int = 2, advanced: Boolean = false, late: Boolean = false, status: HikeStatus = HikeStatus.OPEN): UUID {
        val now = ZonedDateTime.now(clock)
        val id = UUID.randomUUID()
        hikes.save(Hike(id, "Registration test", "HTTP fixture",
            UUID.fromString(if (advanced) "00000000-0000-0000-0000-00000000a003" else "00000000-0000-0000-0000-00000000a001"),
            UUID.fromString("00000000-0000-0000-0000-00000000b001"),
            now.plusDays(30), 120, if (late) now.minusMinutes(1) else now.plusDays(29), capacity,
            initialStatus = status))
        return id
    }

    private fun register(actor: MockHttpSession, hikeId: UUID) = mvc.post("/api/hikes/$hikeId/sign-ups") {
        session = actor
        contentType = MediaType.APPLICATION_JSON
        // A browser-supplied identity must never choose the owner of the sign-up.
        content = """{"hikerId":"00000000-0000-0000-0000-00000000b004"}"""
    }

    @Test
    fun `registration requires a hiker and accepts no anonymous or admin action`() {
        val id = hike()
        mvc.post("/api/hikes/$id/sign-ups").andExpect { status { isUnauthorized() } }
        register(login("admin@cairn.example"), id).andExpect { status { isForbidden() } }
        assertTrue(signUps.findByHikeId(id).isEmpty())
    }

    @Test
    fun `registration confirms the session hiker and rejects duplicates without extra writes`() {
        val id = hike(capacity = 1)
        val actor = login()
        val response = register(actor, id).andExpect {
            status { isCreated() }
            jsonPath("$.hikeId") { value(id.toString()) }
            jsonPath("$.status") { value("CONFIRMED") }
            jsonPath("$.waitlistPosition") { value(null as Any?) }
        }.andReturn()
        val signUpId = UUID.fromString(mapper.readTree(response.response.contentAsString)["signUpId"].asText())
        assertEquals(alexId, signUps.findById(signUpId)!!.hikerId)
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
        register(actor, id).andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("You already have an active sign-up for this hike.") }
        }
        assertEquals(1, signUps.findByHikeId(id).size)
    }

    @Test
    fun `full hike registrations return increasing waitlist positions`() {
        val id = hike(capacity = 1)
        register(login(), id).andExpect { status { isCreated() } }
        register(login("dana@cairn.example"), id).andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("WAITLISTED") }
            jsonPath("$.waitlistPosition") { value(1) }
        }
        register(login("evan@cairn.example"), id).andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("WAITLISTED") }
            jsonPath("$.waitlistPosition") { value(2) }
        }
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        assertEquals(3, signUps.findByHikeId(id).size)
    }

    @Test
    fun `missing and malformed hikes return controlled errors`() {
        register(login(), UUID.randomUUID()).andExpect { status { isNotFound() } }
        mvc.post("/api/hikes/not-a-uuid/sign-ups") { session = login() }
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun `inactive and above skill hikers are rejected without creating sign-ups`() {
        val id = hike()
        val dana = hikers.findByEmail("dana@cairn.example")!!
        val previous = dana.membershipStatus
        try {
            dana.changeMembershipStatus(MembershipStatus.SUSPENDED)
            hikers.save(dana)
            register(login("dana@cairn.example"), id).andExpect {
                status { isForbidden() }
                jsonPath("$.message") { value("Only active club members can sign up for hikes.") }
            }
        } finally {
            dana.changeMembershipStatus(previous)
            hikers.save(dana)
        }
        assertTrue(signUps.findByHikeId(id).isEmpty())
        val advanced = hike(advanced = true)
        register(login("dana@cairn.example"), advanced).andExpect {
            status { isForbidden() }
            jsonPath("$.message") { value("This hike is above your permitted skill range.") }
        }
        assertTrue(signUps.findByHikeId(advanced).isEmpty())
    }

    @Test
    fun `late closed cancelled and organizer registrations explain why they are rejected`() {
        val actor = login()
        val late = hike(late = true)
        register(actor, late).andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("The registration deadline has passed.") }
        }
        assertTrue(signUps.findByHikeId(late).isEmpty())
        listOf(HikeStatus.CLOSED, HikeStatus.CANCELLED).forEach { status ->
            val id = hike(status = status)
            register(actor, id).andExpect {
                status { isConflict() }
                jsonPath("$.message") { value("This hike is no longer accepting registrations.") }
            }
            assertTrue(signUps.findByHikeId(id).isEmpty())
        }
        val own = hike()
        register(login("organizer@cairn.example"), own).andExpect {
            status { isForbidden() }
            jsonPath("$.message") { value("You cannot take a participant place in a hike you organize.") }
        }
        assertTrue(signUps.findByHikeId(own).isEmpty())
    }

    @Test
    fun `email failure does not roll back a confirmed registration`() {
        val id = hike()
        doThrow(IllegalStateException("SMTP unavailable")).`when`(emails).sendSignUpConfirmation(alexId, id)
        register(login(), id).andExpect { status { isCreated() }; jsonPath("$.status") { value("CONFIRMED") } }
        assertEquals(1, signUps.countConfirmedByHikeId(id))
    }

    private fun race(id: UUID, actors: List<MockHttpSession>): List<Pair<Int, String>> {
        val pool = Executors.newFixedThreadPool(2)
        val ready = CountDownLatch(2)
        val go = CountDownLatch(1)
        try {
            val futures = actors.map { actor -> pool.submit<Pair<Int, String>> {
                ready.countDown()
                check(go.await(10, TimeUnit.SECONDS))
                val response = register(actor, id).andReturn().response
                response.status to response.contentAsString
            } }
            assertTrue(ready.await(10, TimeUnit.SECONDS))
            go.countDown()
            return futures.map { it.get(20, TimeUnit.SECONDS) }
        } finally {
            go.countDown()
            pool.shutdownNow()
        }
    }

    @Test
    fun `concurrent hikers cannot overfill the final place`() {
        val id = hike(capacity = 1)
        val results = race(id, listOf(login(), login("dana@cairn.example")))
        assertEquals(listOf(201, 201), results.map { it.first })
        assertEquals(setOf("CONFIRMED", "WAITLISTED"), results.map { mapper.readTree(it.second)["status"].asText() }.toSet())
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        assertEquals(1, signUps.findByHikeId(id).count { it.status == SignUpStatus.WAITLISTED })
    }

    @Test
    fun `concurrent duplicate requests save only one sign-up`() {
        val id = hike()
        val actor = login()
        val results = race(id, listOf(actor, actor))
        assertEquals(listOf(201, 409), results.map { it.first }.sorted())
        assertEquals(1, signUps.findByHikeId(id).size)
    }
}
