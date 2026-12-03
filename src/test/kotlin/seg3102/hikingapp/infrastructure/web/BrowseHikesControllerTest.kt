package seg3102.hikingapp.infrastructure.web

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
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
    fun `public browsing does not expose protected hike operations`() {
        mvc.get("/api/hikes/organized").andExpect { status { isUnauthorized() } }
        mvc.get("/api/admin/hikes").andExpect { status { isUnauthorized() } }
        mvc.post("/api/hikes") { contentType = MediaType.APPLICATION_JSON; content = "{}" }
            .andExpect { status { isUnauthorized() } }
    }
}
