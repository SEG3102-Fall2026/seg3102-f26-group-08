package seg3102.hikingapp.infrastructure.web

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.time.ZoneId

/**
 * Exercises the Create Hike and Cancel Hike endpoints over HTTP against the temporary in-memory adapters
 * (sample organizer, admin and the full "Pink Lake morning loop" hike with 2 confirmed and 1 waitlisted sign-up).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HikeControllerTest(@Autowired private val mvc: MockMvc) {

    private val organizer = "organizer@cairn.example"
    private val otherOrganizer = "organizer2@cairn.example"
    private val admin = "admin@cairn.example"
    private val hiker = "hiker@cairn.example"
    private val pinkLakeTrail = "00000000-0000-0000-0000-00000000a001"
    private val pinkLakeHike = "00000000-0000-0000-0000-00000000c001"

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
            header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer)
            contentType = MediaType.APPLICATION_JSON
            content = createBody()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.hikeId") { exists() }
            header { exists("Location") }
        }

        mvc.get("/api/hikes/organized") { header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer) }.andExpect {
            status { isOk() }
            jsonPath("$[?(@.title == 'Sunset loop')].meetingPointIsTrailStart") { value(false) }
            jsonPath("$[?(@.title == 'Sunset loop')].trailName") { value("Pink Lake Trail") }
            jsonPath("$[?(@.title == 'Sunset loop')].status") { value("OPEN") }
        }
    }

    @Test
    fun `missing fields come back as field errors`() {
        mvc.post("/api/hikes") {
            header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer)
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
            header(CurrentActorResolver.DEV_ACTOR_HEADER, hiker)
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
            header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer)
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
            header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Again"}"""
        }.andExpect { status { isConflict() } }
    }

    @Test
    fun `another organizer cannot cancel the hike`() {
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            header(CurrentActorResolver.DEV_ACTOR_HEADER, otherOrganizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Not mine"}"""
        }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `cancelling without a reason is a field error`() {
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"  "}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.fieldErrors.reason") { exists() }
        }
    }

    @Test
    fun `administrator lists every hike and cancels any of them`() {
        mvc.get("/api/admin/hikes") { header(CurrentActorResolver.DEV_ACTOR_HEADER, admin) }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
        }
        mvc.post("/api/hikes/$pinkLakeHike/cancel") {
            header(CurrentActorResolver.DEV_ACTOR_HEADER, admin)
            contentType = MediaType.APPLICATION_JSON
            content = """{"reason":"Park closure"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.cancelledBy") { value(admin) }
        }
    }

    @Test
    fun `non-administrators cannot list every hike`() {
        mvc.get("/api/admin/hikes") { header(CurrentActorResolver.DEV_ACTOR_HEADER, organizer) }
            .andExpect { status { isForbidden() } }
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
