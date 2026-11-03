package seg3102.hikingapp.domain.Reporting

import java.util.UUID

/** Facade of the Reporting sub-domain. */
class ReportingFacade(private val reportService: TrailUsageReportService) {
    fun generateTrailUsageReport(trailId: UUID, period: ReportingPeriod): TrailUsageReport =
        reportService.generate(trailId, period)
}
