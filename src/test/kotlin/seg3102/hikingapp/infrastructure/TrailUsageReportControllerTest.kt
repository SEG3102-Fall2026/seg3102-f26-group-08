package seg3102.hikingapp.infrastructure

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.springframework.http.HttpStatus
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.web.server.ResponseStatusException
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.GenerateTrailUsageReport
import seg3102.hikingapp.infrastructure.web.TrailUsageReportController
import java.security.Principal
import java.time.LocalDate
import java.util.UUID

class TrailUsageReportControllerTest {
    private val id = UUID.randomUUID()
    private val day = LocalDate.of(2030, 6, 1)
    private val controller = TrailUsageReportController(object : GenerateTrailUsageReport {
        override fun availableTrails() = listOf(TrailReportOptionDto(id, "Trail"))
        override fun generate(query: GenerateTrailUsageReportDto): TrailUsageReportDto {
            require(query.endDate >= query.startDate)
            return TrailUsageReportDto(id, "Trail", day, day, 2, 1, 3)
        }
    })
    private fun request(role: String? = null) = MockHttpServletRequest().apply {
        if (role != null) { userPrincipal = Principal { "tester" }; addUserRole(role) }
    }
    @Test fun `anonymous and hiker cannot access report`() {
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException::class.java) { controller.trails(request()) }.statusCode)
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException::class.java) { controller.report(request("HIKER"), id, day, day) }.statusCode)
    }
    @Test fun `admin can generate report and invalid dates return 400`() {
        assertEquals(1, controller.trails(request("ADMIN")).size)
        assertEquals(3, controller.report(request("ADMIN"), id, day, day).confirmedParticipants)
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ResponseStatusException::class.java) {
            controller.report(request("ADMIN"), id, day, day.minusDays(1))
        }.statusCode)
    }
}
