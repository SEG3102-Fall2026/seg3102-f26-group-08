package seg3102.hikingapp.infrastructure.web

import jakarta.servlet.http.HttpServletRequest
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.GenerateTrailUsageReport
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/admin/reports/trail-usage")
class TrailUsageReportController(private val command: GenerateTrailUsageReport) {
    // SecurityConfig already protects /api/admin/**. This is a second boundary check.
    private fun requireAdmin(request: HttpServletRequest) {
        if (request.userPrincipal == null) throw ResponseStatusException(HttpStatus.UNAUTHORIZED)
        if (!request.isUserInRole("ADMIN") && !request.isUserInRole("ADMINISTRATOR"))
            throw ResponseStatusException(HttpStatus.FORBIDDEN)
    }

    @GetMapping("/trails")
    fun trails(request: HttpServletRequest): List<TrailReportOptionDto> {
        requireAdmin(request)
        return command.availableTrails()
    }

    @GetMapping
    fun report(request: HttpServletRequest, @RequestParam trailId: UUID,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate): TrailUsageReportDto {
        requireAdmin(request)
        return try { command.generate(GenerateTrailUsageReportDto(trailId, startDate, endDate)) }
        catch (e: IllegalArgumentException) { throw ResponseStatusException(HttpStatus.BAD_REQUEST, e.message) }
    }
}
