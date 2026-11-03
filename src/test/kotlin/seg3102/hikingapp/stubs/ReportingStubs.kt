package seg3102.hikingapp.stubs

import seg3102.hikingapp.domain.Reporting.HikeUsage
import seg3102.hikingapp.domain.Reporting.ReportingPeriod
import seg3102.hikingapp.domain.Reporting.TrailUsageDataSource
import java.time.LocalDate
import java.util.UUID

/** Holds hikes with their start date and applies the period filter that the real data source must apply. */
class StubTrailUsageDataSource : TrailUsageDataSource {
    data class StoredHike(val trailId: UUID, val startDate: LocalDate, val usage: HikeUsage)

    val hikes: MutableList<StoredHike> = mutableListOf()

    fun add(trailId: UUID, startDate: LocalDate, cancelled: Boolean, confirmedParticipants: Int) {
        hikes.add(StoredHike(trailId, startDate, HikeUsage(UUID.randomUUID(), cancelled, confirmedParticipants)))
    }

    override fun hikesOnTrail(trailId: UUID, period: ReportingPeriod): List<HikeUsage> =
        hikes.filter { it.trailId == trailId && period.contains(it.startDate) }.map { it.usage }
}
