package seg3102.hikingapp.infrastructure.web

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

/** Manual Close Hike / Send Hike Reminder triggers over HTTP, against the seeded H2 data. */
@SpringBootTest(properties = ["app.seed.demo=true", "spring.datasource.url=jdbc:h2:mem:admin-jobs-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"])
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AdminJobsControllerTest(@Autowired private val mvc: MockMvc) {
    private val pinkLakeHike = "00000000-0000-0000-0000-00000000c001"
    private val pastClosedHike = "00000000-0000-0000-0000-00000000012d"

    private fun login(email: String): MockHttpSession {
        val response = mvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"abcd1234"}"""
        }.andExpect { status { isOk() } }.andReturn()
        return response.request.getSession(false) as MockHttpSession
    }

    @Test
    fun `hikers cannot trigger jobs`() {
        mvc.post("/api/admin/jobs/close-hike/$pinkLakeHike") { session = login("hiker@cairn.example") }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `close is refused before the deadline and for an already closed hike`() {
        val admin = login("admin@cairn.example")
        mvc.post("/api/admin/jobs/close-hike/$pinkLakeHike") { session = admin }.andExpect {
            status { isOk() }
            jsonPath("$.performed") { value(false) }
            jsonPath("$.action") { value("CLOSE_HIKE") }
            jsonPath("$.message") { value(org.hamcrest.Matchers.containsString("has not passed yet")) }
        }
        mvc.post("/api/admin/jobs/close-hike/$pastClosedHike") { session = admin }.andExpect {
            jsonPath("$.performed") { value(false) }
            jsonPath("$.message") { value(org.hamcrest.Matchers.containsString("already closed")) }
        }
    }

    @Test
    fun `manual reminder is sent once, then refused as a duplicate`() {
        val admin = login("admin@cairn.example")
        mvc.post("/api/admin/jobs/send-reminder/$pinkLakeHike") { session = admin }.andExpect {
            status { isOk() }
            jsonPath("$.performed") { value(true) }
            jsonPath("$.message") { value(org.hamcrest.Matchers.containsString("2 confirmed hikers")) }
        }
        mvc.post("/api/admin/jobs/send-reminder/$pinkLakeHike") { session = admin }.andExpect {
            jsonPath("$.performed") { value(false) }
            jsonPath("$.message") { value(org.hamcrest.Matchers.containsString("already sent")) }
        }
    }

    @Test
    fun `unknown hike is 404`() {
        mvc.post("/api/admin/jobs/send-reminder/00000000-0000-0000-0000-0000000fffff") { session = login("admin@cairn.example") }
            .andExpect { status { isNotFound() } }
    }
}
