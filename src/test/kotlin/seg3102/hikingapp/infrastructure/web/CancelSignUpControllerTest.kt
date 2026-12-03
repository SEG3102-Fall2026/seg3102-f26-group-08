package seg3102.hikingapp.infrastructure.web

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest(properties = [
    "app.seed.demo=true",
    "spring.datasource.url=jdbc:h2:mem:cancel-signup-http-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
])
@AutoConfigureMockMvc
@Import(CancelSignUpControllerTest.FixedClockConfiguration::class)
class CancelSignUpControllerTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val mapper: ObjectMapper,
    @Autowired private val hikes: HikeRepository,
    @Autowired private val hikers: HikerRepository,
    @Autowired private val signUps: SignUpRepository,
    @Autowired private val clock: Clock
) {
    @TestConfiguration
    class FixedClockConfiguration {
        @Bean @Primary fun cancellationClock(): Clock =
            Clock.fixed(Instant.parse("2026-12-03T17:00:00Z"), ZoneOffset.UTC)
    }

    @MockBean private lateinit var emails: SignUpEmailService
    private val alexId = UUID.fromString("00000000-0000-0000-0000-00000000b003")
    private val danaId = UUID.fromString("00000000-0000-0000-0000-00000000b004")
    private val now get() = ZonedDateTime.now(clock)

    private fun login(email: String = "hiker@cairn.example"): MockHttpSession {
        val response = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        return response.request.getSession(false) as MockHttpSession
    }

    private fun hike(capacity: Int = 1, status: HikeStatus = HikeStatus.OPEN,
                     deadline: ZonedDateTime = now.plusDays(29)): UUID {
        val id = UUID.randomUUID()
        hikes.save(Hike(id, "Cancellation test", "HTTP fixture",
            UUID.fromString("00000000-0000-0000-0000-00000000a001"),
            UUID.fromString("00000000-0000-0000-0000-00000000b001"),
            now.plusDays(30), 120, deadline, capacity, initialStatus = status))
        return id
    }

    private fun register(actor: MockHttpSession, hikeId: UUID): UUID {
        val response = mvc.post("/api/hikes/$hikeId/sign-ups") { session = actor }
            .andExpect { status { isCreated() } }.andReturn().response
        return UUID.fromString(mapper.readTree(response.contentAsString)["signUpId"].asText())
    }

    private fun cancel(actor: MockHttpSession, signUpId: UUID) = mvc.post("/api/sign-ups/$signUpId/cancel") {
        session = actor
        contentType = MediaType.APPLICATION_JSON
        content = """{"hikerId":"$alexId","actor":"hiker@cairn.example"}"""
    }

    private fun row(actor: MockHttpSession, signUpId: UUID): JsonNode = mapper.readTree(
        mvc.get("/api/hikers/me/sign-ups") { session = actor }.andExpect { status { isOk() } }
            .andReturn().response.contentAsString
    ).first { it["signUpId"].asText() == signUpId.toString() }

    @Test
    fun `anonymous and admin-only users cannot cancel registrations`() {
        val id = hike()
        val signUpId = register(login(), id)
        mvc.post("/api/sign-ups/$signUpId/cancel").andExpect { status { isUnauthorized() } }
        cancel(login("admin@cairn.example"), signUpId).andExpect { status { isForbidden() } }
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(signUpId)!!.status)
    }

    @Test
    fun `other owners and missing records share a not found response and cannot mutate a registration`() {
        val id = hike()
        val signUpId = register(login(), id)
        val dana = login("dana@cairn.example")
        val hidden = cancel(dana, signUpId).andExpect {
            status { isNotFound() }
            jsonPath("$.message") { value("This sign-up is not available.") }
        }.andReturn().response.contentAsString
        val missing = cancel(dana, UUID.randomUUID()).andExpect { status { isNotFound() } }
            .andReturn().response.contentAsString
        assertEquals(hidden, missing)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(signUpId)!!.status)
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
        mvc.post("/api/sign-ups/not-a-uuid/cancel") { session = dana }
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun `confirmed cancellation promotes the first waitlisted record and renumbers the rest`() {
        val id = hike()
        val alex = login()
        val dana = login("dana@cairn.example")
        val evan = login("evan@cairn.example")
        val confirmed = register(alex, id)
        val first = register(dana, id)
        val second = register(evan, id)
        val originalTime = signUps.findById(first)!!.signedUpAt.toInstant()
        cancel(alex, confirmed).andExpect { status { isNoContent() }; content { string("") } }
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(confirmed)!!.status)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(first)!!.status)
        assertNull(signUps.findById(first)!!.waitlistPosition)
        assertEquals(originalTime, signUps.findById(first)!!.signedUpAt.toInstant())
        assertEquals(1, signUps.findById(second)!!.waitlistPosition!!.position)
        assertEquals(SignUpStatus.WAITLISTED, signUps.findById(second)!!.status)
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
        assertEquals("CANCELLED", row(alex, confirmed)["status"].asText())
        assertEquals("CONFIRMED", row(dana, first)["status"].asText())
        assertEquals(1, row(evan, second)["waitlistPosition"].asInt())
        verify(emails).sendPromotion(danaId, id)
    }

    @Test
    fun `confirmed cancellation without a queue reopens a full hike and allows a new registration`() {
        val id = hike()
        val alex = login()
        val old = register(alex, id)
        cancel(alex, old).andExpect { status { isNoContent() } }
        assertEquals(HikeStatus.OPEN, hikes.findById(id)!!.status)
        assertEquals(HikeLifecycleAction.REOPENED, hikes.findById(id)!!.lifecycleRecords.last().action)
        assertEquals(0, signUps.countConfirmedByHikeId(id))
        val new = register(alex, id)
        assertNotEquals(old, new)
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(old)!!.status)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(new)!!.status)
    }

    @Test
    fun `cancelling a waitlisted registration closes its gap without changing confirmed places`() {
        val id = hike()
        val alex = login()
        val dana = login("dana@cairn.example")
        val confirmed = register(alex, id)
        val first = register(dana, id)
        val second = register(login("evan@cairn.example"), id)
        cancel(dana, first).andExpect { status { isNoContent() } }
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(first)!!.status)
        assertNull(signUps.findById(first)!!.waitlistPosition)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(confirmed)!!.status)
        assertEquals(SignUpStatus.WAITLISTED, signUps.findById(second)!!.status)
        assertEquals(1, signUps.findById(second)!!.waitlistPosition!!.position)
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
        assertEquals(1, signUps.countConfirmedByHikeId(id))
    }

    @Test
    fun `duplicate cancellation is a conflict and never promotes twice`() {
        val id = hike()
        val alex = login()
        val confirmed = register(alex, id)
        val first = register(login("dana@cairn.example"), id)
        val second = register(login("evan@cairn.example"), id)
        cancel(alex, confirmed).andExpect { status { isNoContent() } }
        cancel(alex, confirmed).andExpect {
            status { isConflict() }
            jsonPath("$.message") { value("This sign-up has already been cancelled.") }
        }
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(first)!!.status)
        assertEquals(SignUpStatus.WAITLISTED, signUps.findById(second)!!.status)
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        verify(emails).sendPromotion(danaId, id)
    }

    @Test
    fun `deadline and hike status rejections are also explained in the private list`() {
        val actor = login()
        val cases = listOf(
            Triple(HikeStatus.OPEN, now.plusSeconds(1), null),
            Triple(HikeStatus.OPEN, now, "The registration deadline has passed."),
            Triple(HikeStatus.FULL, now.minusMinutes(1), "The registration deadline has passed."),
            Triple(HikeStatus.OPEN, now.withZoneSameInstant(ZoneId.of("America/Toronto")), "The registration deadline has passed."),
            Triple(HikeStatus.CLOSED, now.plusDays(1), "Sign-ups for this hike can no longer be cancelled."),
            Triple(HikeStatus.CANCELLED, now.plusDays(1), "Sign-ups for this hike can no longer be cancelled.")
        )
        cases.forEach { (status, deadline, reason) ->
            val id = hike(status = status, deadline = deadline)
            val signUpId = UUID.randomUUID()
            signUps.save(SignUp(signUpId, id, alexId, now.minusDays(1), SignUpStatus.CONFIRMED))
            val ownRow = row(actor, signUpId)
            assertTrue(ownRow.has("cancellationUnavailableReason"))
            assertEquals(reason, ownRow["cancellationUnavailableReason"].takeUnless { it.isNull }?.asText())
            if (reason == null) {
                cancel(actor, signUpId).andExpect { status { isNoContent() } }
            } else {
                cancel(actor, signUpId).andExpect {
                    status { isConflict() }; jsonPath("$.message") { value(reason) }
                }
                assertEquals(SignUpStatus.CONFIRMED, signUps.findById(signUpId)!!.status)
                assertEquals(status, hikes.findById(id)!!.status)
            }
        }
    }

    @Test
    fun `inactive hiker can cancel their own saved registration`() {
        val actor = login()
        val signUpId = register(actor, hike())
        val alex = hikers.findById(alexId)!!
        val previous = alex.membershipStatus
        try {
            alex.changeMembershipStatus(MembershipStatus.SUSPENDED)
            hikers.save(alex)
            assertTrue(row(actor, signUpId)["cancellationUnavailableReason"].isNull)
            cancel(actor, signUpId).andExpect { status { isNoContent() } }
            assertEquals(SignUpStatus.CANCELLED, signUps.findById(signUpId)!!.status)
            assertEquals("This sign-up has already been cancelled.", row(actor, signUpId)["cancellationUnavailableReason"].asText())
        } finally {
            alex.changeMembershipStatus(previous)
            hikers.save(alex)
        }
    }

    @Test
    fun `promotion email failure does not undo saved cancellation or promotion`() {
        val id = hike()
        val actor = login()
        val confirmed = register(actor, id)
        val waiting = register(login("dana@cairn.example"), id)
        doThrow(IllegalStateException("SMTP unavailable")).`when`(emails).sendPromotion(danaId, id)
        cancel(actor, confirmed).andExpect { status { isNoContent() } }
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(confirmed)!!.status)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(waiting)!!.status)
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
    }

    private fun race(vararg operations: () -> Int): List<Int> {
        val pool = Executors.newFixedThreadPool(operations.size)
        val ready = CountDownLatch(operations.size)
        val go = CountDownLatch(1)
        try {
            val futures = operations.map { operation -> pool.submit<Int> {
                ready.countDown()
                check(go.await(10, TimeUnit.SECONDS))
                operation()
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
    fun `concurrent duplicate cancellations promote only one hiker`() {
        val id = hike()
        val actor = login()
        val confirmed = register(actor, id)
        val first = register(login("dana@cairn.example"), id)
        val second = register(login("evan@cairn.example"), id)
        val results = race(
            { cancel(actor, confirmed).andReturn().response.status },
            { cancel(actor, confirmed).andReturn().response.status }
        )
        assertEquals(listOf(204, 409), results.sorted())
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(first)!!.status)
        assertEquals(SignUpStatus.WAITLISTED, signUps.findById(second)!!.status)
        assertEquals(1, signUps.findById(second)!!.waitlistPosition!!.position)
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        verify(emails).sendPromotion(danaId, id)
    }

    @Test
    fun `registration racing cancellation respects the existing waitlist and capacity`() {
        val id = hike()
        val actor = login()
        val evan = login("evan@cairn.example")
        val confirmed = register(actor, id)
        val first = register(login("dana@cairn.example"), id)
        val results = race(
            { cancel(actor, confirmed).andReturn().response.status },
            { mvc.post("/api/hikes/$id/sign-ups") { session = evan }.andReturn().response.status }
        )
        assertEquals(listOf(204, 201), results)
        assertEquals(SignUpStatus.CANCELLED, signUps.findById(confirmed)!!.status)
        assertEquals(SignUpStatus.CONFIRMED, signUps.findById(first)!!.status)
        val waiting = signUps.findByHikeId(id).filter { it.status == SignUpStatus.WAITLISTED }
        assertEquals(1, waiting.size)
        assertEquals(1, waiting.single().waitlistPosition!!.position)
        assertEquals(hikers.findByEmail("evan@cairn.example")!!.id, waiting.single().hikerId)
        assertEquals(1, signUps.countConfirmedByHikeId(id))
        assertEquals(HikeStatus.FULL, hikes.findById(id)!!.status)
    }
}
