package seg3102.hikingapp.domain.Reporting

import java.util.UUID

/**
 * Read-only port towards Hike Management and Sign-Up and Waitlist Management.
 * Returns the hikes on the trail whose start date is inside the period, cancelled hikes included.
 * Stubbed in the test sources until deliverable 3.
 */
interface TrailUsageDataSource {
    fun hikesOnTrail(trailId: UUID, period: ReportingPeriod): List<HikeUsage>
}
