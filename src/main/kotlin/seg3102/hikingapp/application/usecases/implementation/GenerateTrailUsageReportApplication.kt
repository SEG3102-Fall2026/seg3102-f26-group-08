package seg3102.hikingapp.application.usecases.implementation

import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.application.usecases.GenerateTrailUsageReport
import seg3102.hikingapp.domain.Reporting.*
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository

class GenerateTrailUsageReportApplication(private val reporting: ReportingFacade,
    private val trails: TrailRepository) : GenerateTrailUsageReport {
    override fun availableTrails() = trails.findAll().map { TrailReportOptionDto(it.id, it.name) }.sortedBy { it.name }

    override fun generate(query: GenerateTrailUsageReportDto): TrailUsageReportDto {
        val period = ReportingPeriod(query.startDate, query.endDate)
        val trail = requireNotNull(trails.findById(query.trailId)) { "Unknown trail" }
        val report = reporting.generateTrailUsageReport(trail.id, period)
        return TrailUsageReportDto(trail.id, trail.name, period.startDate, period.endDate,
            report.totalHikes, report.cancelledHikes, report.confirmedParticipants)
    }
}
