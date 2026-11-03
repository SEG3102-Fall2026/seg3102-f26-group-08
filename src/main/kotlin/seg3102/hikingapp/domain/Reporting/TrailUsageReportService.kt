package seg3102.hikingapp.domain.Reporting

import java.util.UUID

/**
 * Domain service. D1 assumption 17: cancelled hikes count in the number of hikes and are reported separately;
 * participants are the confirmed sign-ups on non-cancelled hikes. Read-only: nothing is modified or stored.
 */
class TrailUsageReportService(private val dataSource: TrailUsageDataSource) {
    fun generate(trailId: UUID, period: ReportingPeriod): TrailUsageReport {
        val usages = dataSource.hikesOnTrail(trailId, period)
        return TrailUsageReport(
            trailId = trailId,
            period = period,
            totalHikes = usages.size,
            cancelledHikes = usages.count { it.cancelled },
            confirmedParticipants = usages.filter { !it.cancelled }.sumOf { it.confirmedParticipants }
        )
    }
}
