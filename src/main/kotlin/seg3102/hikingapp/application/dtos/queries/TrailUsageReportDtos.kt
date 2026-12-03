package seg3102.hikingapp.application.dtos.queries

import java.time.LocalDate
import java.util.UUID

data class TrailReportOptionDto(val id: UUID, val name: String)
data class GenerateTrailUsageReportDto(val trailId: UUID, val startDate: LocalDate, val endDate: LocalDate)
data class TrailUsageReportDto(val trailId: UUID, val trailName: String, val startDate: LocalDate, val endDate: LocalDate,
    val totalHikes: Int, val cancelledHikes: Int, val confirmedParticipants: Int)
