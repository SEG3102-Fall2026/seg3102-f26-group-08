package seg3102.hikingapp.infrastructure.web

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
import java.time.LocalDate
import java.time.ZoneId

/**
 * Exercises the Create Hike and Cancel Hike endpoints over HTTP against the seeded H2 persistence adapters
 * (sample organizer, admin and the full "Pink Lake morning loop" hike with 2 confirmed and 1 waitlisted sign-up).
 */
@SpringBootTest(properties = ["app.seed.demo=true", "spring.datasource.url=jdbc:h2:mem:hike-http-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"])
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HikeControllerTest(@Autowired private val mvc: MockMvc) {

    private val organizer = "organizer@cairn.example"
    private val otherOrganizer = "organizer2@cairn.example"
    private val admin = "admin@cairn.example"
    private val hiker = "hiker@cairn.example"
    private val pinkLakeTrail = "00000000-0000-0000-0000-00000000a001"
    private val pinkLakeHike = "00000000-0000-0000-0000-00000000c001"

    private fun login(email: String): MockHttpSession {
        val response = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        return response.request.getSession(false) as MockHttpSession
    }

    private fun createBody(meetingPoint: String? = """{"latitude":45.4659,"longitude":-75.8089}""", capacity: Int = 8): String {
        val start = LocalDate.now(ZoneId.of("America/Toronto")).plusDays(30)
        val deadline = start.minusDays(7)
        return """
            {"trailId":"$pinkLakeTrail","title":"Sunset loop","description":"Easy evening walk.",
             "startTime":"${start}T18:00","expectedDurationMinutes":120,
             "registrationDeadline":"${deadline}T18:00","capacity":$capacity
             ${meetingPoint?.let { ",\"meetingPoint\":$it" } ?: ""}}
        """.trimIndent()
    }

    @Test
    fun `organizer creates a hike with a meeting point and sees it in their organized hikes`() {
        mvc.post("/api/hikes") {
            session = login(organizer)
            contentType = MediaType.APPLICATION_JSON
            content = createBody()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.hikeId") { exists() }
            header { exists("Location") }
        }

        mvc.get("/api/hikes/organized") { session = login(organizer) }.andExpect {
            status { isOk() }
            jsonPath("$[?(@.title == 'Sunset loop')].meetingPointIsTrailStart") { value(false) }
            jsonPath("$[?(@.title == 'Sunset loop')].trailName") { value("Pink Lake Trail") }
            jsonPath("$[?(@.title == 'Sunset loop')].status") { value("OPEN") }
        }
    }

    @Test
    fun `missing fields come back as field errors`() {
        mvc.post("/api/hikes") {
            session = login(organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"","capacity":0}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.fieldErrors.title") { exists() }
            jsonPath("$.fieldErrors.trailId") { exists() }
            jsonPath("$.fieldErrors.capacity") { exists() }
        }
    }

    @Test
    fun `a hiker without organizer certification is rejected by the domain`() {
        mvc.post("/api/hikes") {
            session = login(hiker)
            contentType = MediaType.APPLICATION_JSON
            content = createBody()
        }.andExpect { status { isUnprocessableEntity() } }
    }

    @Test
    fun `requests without a signed-in actor get 401`() {
        mvc.get("/api/hikes/organized").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `organizer cancels their hike and every sign-up is cancelled`() {
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            session = login(organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Unsafe trail conditions"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("CANCELLED") }
            jsonPath("$.cancellationReason") { value("Unsafe trail conditions") }
            jsonPath("$.signUps.confirmed") { value(0) }
            jsonPath("$.signUps.waitlisted") { value(0) }
            jsonPath("$.signUps.cancelled") { value(3) }
            jsonPath("$.cancellable") { value(false) }
        }

        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            session = login(organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Again"}"""
        }.andExpect { status { isConflict() } }
    }

    @Test
    fun `another organizer cannot cancel the hike`() {
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            session = login(otherOrganizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Not mine"}"""
        }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `cancelling without a reason is a field error`() {
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            session = login(organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"  "}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.fieldErrors.reason") { exists() }
        }
    }

    @Test
    fun `administrator lists every hike and cancels any of them`() {
        mvc.get("/api/admin/hikes") { session = login(admin) }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(6) }
        }
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            session = login(admin)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Park closure"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.cancelledBy") { value(admin) }
        }
    }

    @Test
    fun `non-administrators cannot list every hike`() {
        mvc.get("/api/admin/hikes") { session = login(organizer) }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `reports require an authenticated administrator and return seeded data`() {
        mvc.get("/api/admin/reports/trail-usage/trails").andExpect { status { isUnauthorized() } }
        mvc.get("/api/admin/reports/trail-usage/trails") { session = login(hiker) }
            .andExpect { status { isForbidden() } }
        val adminSession = login(admin)
        mvc.get("/api/admin/reports/trail-usage/trails") { session = adminSession }
            .andExpect { status { isOk() } }
        val today = LocalDate.now(ZoneId.of("America/Toronto"))
        mvc.get("/api/admin/reports/trail-usage") {
            session = adminSession
            param("trailId", "00000000-0000-0000-0000-0000000000c9")
            param("startDate", today.minusDays(14).toString())
            param("endDate", today.plusDays(14).toString())
        }.andExpect {
            status { isOk() }
            jsonPath("$.totalHikes") { value(4) }
            jsonPath("$.cancelledHikes") { value(1) }
            jsonPath("$.confirmedParticipants") { value(4) }
        }
    }

    @Test
    fun `trails come with their route for the map`() {
        mvc.get("/api/trails").andExpect {
            status { isOk() }
            jsonPath("$[0].route.length()") { isNumber() }
            jsonPath("$[0].startingPoint.latitude") { isNumber() }
        }
        mvc.get("/api/trails/not-a-uuid").andExpect { status { isBadRequest() } }
        mvc.get("/api/trails/00000000-0000-0000-0000-0000000000ff").andExpect { status { isNotFound() } }
    }
}
