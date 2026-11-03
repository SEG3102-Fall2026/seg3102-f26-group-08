package seg3102.hikingapp.domain.Reporting

import java.util.UUID

/** Value object, never stored. trailId is an id reference to Trail (Trail Catalog). */
data class TrailUsageReport(
    val trailId: UUID,
    val period: ReportingPeriod,
    val totalHikes: Int,
    val cancelledHikes: Int,
    val confirmedParticipants: Int
)
