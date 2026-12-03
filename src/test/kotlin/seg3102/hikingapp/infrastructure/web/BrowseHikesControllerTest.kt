package seg3102.hikingapp.infrastructure.web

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
import java.time.Clock
import java.time.LocalDateTime

@SpringBootTest(properties = [
    "app.seed.demo=true",
    "spring.datasource.url=jdbc:h2:mem:browse-http-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
])
@AutoConfigureMockMvc
class BrowseHikesControllerTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val mapper: ObjectMapper,
    @Autowired private val clock: Clock
) {
    @Test
    fun `visitors see upcoming open and full hikes sorted by start time`() {
        val response = mvc.get("/api/hikes").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(4) }
            jsonPath("$[0].title") { value("Upcoming demo hike") }
            jsonPath("$[1].title") { value("Full demo hike") }
            jsonPath("$[1].remainingSpots") { value(0) }
            jsonPath("$[2].title") { value("Pink Lake morning loop") }
            jsonPath("$[2].remainingSpots") { value(0) }
            jsonPath("$[3].title") { value("King Mountain lookout") }
        }.andReturn()
        val starts = mapper.readTree(response.response.contentAsString).map { LocalDateTime.parse(it["startTime"].asText()) }
        assertEquals(starts.sorted(), starts)
        assertTrue(starts.all { it.isAfter(LocalDateTime.now(clock)) })
    }

    @Test
    fun `trail search is partial case insensitive and trims whitespace`() {
        mvc.get("/api/hikes") { param("trailName", "  pInK  ") }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].trailName") { value("Pink Lake Trail") }
        }
    }

    @Test
    fun `date and difficulty filters combine with trail name`() {
        val pinkDate = LocalDateTime.now(clock).toLocalDate().plusDays(12).toString()
        mvc.get("/api/hikes") {
            param("trailName", "lake")
            param("startDate", pinkDate)
            param("difficulty", "BEGINNER")
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].title") { value("Pink Lake morning loop") }
        }
        mvc.get("/api/hikes") {
            param("trailName", "lake")
            param("startDate", pinkDate)
            param("difficulty", "EXPERT")
        }.andExpect { status { isOk() }; jsonPath("$.length()") { value(0) } }
        mvc.get("/api/hikes") { param("startDate", "2000-01-01") }
            .andExpect { status { isOk() }; jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `blank and unmatched trail filters return all and no results respectively`() {
        mvc.get("/api/hikes") { param("trailName", "  ") }
            .andExpect { status { isOk() }; jsonPath("$.length()") { value(4) } }
        mvc.get("/api/hikes") { param("trailName", "no-such-trail") }
            .andExpect { status { isOk() }; jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `invalid date and difficulty return bad request`() {
        mvc.get("/api/hikes") { param("startDate", "not-a-date") }
            .andExpect { status { isBadRequest() } }
        mvc.get("/api/hikes") { param("difficulty", "IMPOSSIBLE") }
            .andExpect { status { isBadRequest() } }
    }

    @Test
    fun `eligibility comes from the signed in session not a browser supplied actor`() {
        mvc.get("/api/hikes") { param("trailName", "pink"); param("actor", "hiker@cairn.example") }
            .andExpect { status { isOk() }; jsonPath("$[0].eligible") { value(false) } }
        val login = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"hiker@cairn.example","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        mvc.get("/api/hikes") {
            session = login.request.getSession(false) as MockHttpSession
            param("trailName", "pink")
        }.andExpect { status { isOk() }; jsonPath("$[0].eligible") { value(true) } }
    }

    @Test
    fun `browse and public detail expose map data capacity and status`() {
        mvc.get("/api/hikes") { param("trailName", "pink") }.andExpect {
            status { isOk() }
            jsonPath("$[0].trailId") { value("00000000-0000-0000-0000-00000000a001") }
            jsonPath("$[0].meetingPoint.latitude") { value(45.4659) }
            jsonPath("$[0].capacity") { value(2) }
            jsonPath("$[0].status") { value("FULL") }
        }
        mvc.get("/api/hikes/00000000-0000-0000-0000-00000000c001").andExpect {
            status { isOk() }
            jsonPath("$.title") { value("Pink Lake morning loop") }
            jsonPath("$.trailId") { value("00000000-0000-0000-0000-00000000a001") }
            jsonPath("$.meetingPoint.latitude") { value(45.4659) }
            jsonPath("$.meetingPoint.longitude") { value(-75.8089) }
            jsonPath("$.capacity") { value(2) }
            jsonPath("$.remainingSpots") { value(0) }
            jsonPath("$.status") { value("FULL") }
            jsonPath("$.eligible") { value(false) }
        }
    }

    @Test
    fun `detail preserves an absent meeting point for the map trail start fallback`() {
        mvc.get("/api/hikes/00000000-0000-0000-0000-00000000c002").andExpect {
            status { isOk() }
            jsonPath("$.trailId") { value("00000000-0000-0000-0000-00000000a002") }
            jsonPath("$.meetingPoint") { value(null as Any?) }
            jsonPath("$.capacity") { value(10) }
            jsonPath("$.status") { value("OPEN") }
        }
    }

    @Test
    fun `unknown past closed and cancelled hikes are not public details`() {
        listOf("0000000000ff", "00000000012d", "00000000012e").forEach { suffix ->
            mvc.get("/api/hikes/00000000-0000-0000-0000-$suffix").andExpect {
                status { isNotFound() }
                jsonPath("$.message") { exists() }
            }
        }
        mvc.get("/api/hikes/not-a-uuid").andExpect { status { isBadRequest() } }
    }

    @Test
    @DirtiesContext
    fun `detail uses session skill eligibility and keeps ineligible hikes visible`() {
        fun login(email: String): MockHttpSession {
            val response = mvc.post("/api/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"$email","password":"abcd1234"}"""
            }.andExpect { status { isOk() } }.andReturn()
            return response.request.getSession(false) as MockHttpSession
        }
        val start = LocalDateTime.now(clock).toLocalDate().plusDays(30)
        val created = mvc.post("/api/hikes") {
            session = login("organizer@cairn.example")
            contentType = MediaType.APPLICATION_JSON
            content = """{"trailId":"00000000-0000-0000-0000-00000000a003","title":"Advanced hike",
                "description":"Skill eligibility fixture","startTime":"${start}T09:00",
                "expectedDurationMinutes":120,"registrationDeadline":"${start.minusDays(1)}T09:00","capacity":5}"""
        }.andExpect { status { isCreated() } }.andReturn()
        val id = mapper.readTree(created.response.contentAsString)["hikeId"].asText()
        val dana = login("dana@cairn.example")
        mvc.get("/api/hikes/organized") { session = dana }.andExpect { status { isForbidden() } }
        mvc.get("/api/hikes/$id") { session = dana }.andExpect {
            status { isOk() }
            jsonPath("$.eligible") { value(false) }
        }
        mvc.get("/api/hikes/$id") { session = login("hiker@cairn.example") }.andExpect {
            status { isOk() }
            jsonPath("$.eligible") { value(true) }
        }
        mvc.get("/api/hikes/$id") { session = login("admin@cairn.example") }.andExpect {
            status { isOk() }
            jsonPath("$.eligible") { value(false) }
        }
        mvc.post("/api/hikes/$id/cancel") {
            session = login("organizer@cairn.example")
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Testing unavailable public details"}"""
        }.andExpect { status { isOk() } }
        mvc.get("/api/hikes/$id").andExpect { status { isNotFound() } }
    }

    @Test
    fun `public browsing does not expose protected hike operations`() {
        mvc.get("/api/hikes/organized").andExpect { status { isUnauthorized() } }
        mvc.get("/api/admin/hikes").andExpect { status { isUnauthorized() } }
        mvc.post("/api/hikes") { contentType = MediaType.APPLICATION_JSON; content = "{}" }
            .andExpect { status { isUnauthorized() } }
    }
}
