package seg3102.hikingapp.domain.Reporting

import org.junit.jupiter.api.Test
import seg3102.hikingapp.stubs.StubTrailUsageDataSource
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrailUsageReportServiceTest {
    private val trailId = UUID.randomUUID()
    private val otherTrailId = UUID.randomUUID()
    private val period = ReportingPeriod(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"))
    private val source = StubTrailUsageDataSource()
    private val service = TrailUsageReportService(source)

    @Test
    fun `cancelled hikes count in the total and are reported separately but have no participants`() {
        source.add(trailId, LocalDate.parse("2026-11-05"), cancelled = false, confirmedParticipants = 6)
        source.add(trailId, LocalDate.parse("2026-11-12"), cancelled = false, confirmedParticipants = 4)
        source.add(trailId, LocalDate.parse("2026-11-20"), cancelled = true, confirmedParticipants = 9)

        val report = service.generate(trailId, period)

        assertEquals(trailId, report.trailId)
        assertEquals(period, report.period)
        assertEquals(3, report.totalHikes)
        assertEquals(1, report.cancelledHikes)
        assertEquals(10, report.confirmedParticipants)
    }

    @Test
    fun `the period is inclusive and other trails are ignored`() {
        source.add(trailId, LocalDate.parse("2026-11-01"), cancelled = false, confirmedParticipants = 1)
        source.add(trailId, LocalDate.parse("2026-11-30"), cancelled = false, confirmedParticipants = 2)
        source.add(trailId, LocalDate.parse("2026-10-31"), cancelled = false, confirmedParticipants = 50)
        source.add(trailId, LocalDate.parse("2026-12-01"), cancelled = false, confirmedParticipants = 50)
        source.add(otherTrailId, LocalDate.parse("2026-11-15"), cancelled = false, confirmedParticipants = 50)

        val report = service.generate(trailId, period)

        assertEquals(2, report.totalHikes)
        assertEquals(0, report.cancelledHikes)
        assertEquals(3, report.confirmedParticipants)
    }

    @Test
    fun `a trail without hikes gives an empty report`() {
        val report = ReportingFacade(service).generateTrailUsageReport(trailId, period)
        assertEquals(0, report.totalHikes)
        assertEquals(0, report.cancelledHikes)
        assertEquals(0, report.confirmedParticipants)
    }

    @Test
    fun `reporting period validates and contains its bounds`() {
        assertFailsWith<IllegalArgumentException> {
            ReportingPeriod(LocalDate.parse("2026-11-30"), LocalDate.parse("2026-11-01"))
        }
        assertTrue(period.contains(LocalDate.parse("2026-11-01")))
        assertTrue(period.contains(LocalDate.parse("2026-11-30")))
        assertFalse(period.contains(LocalDate.parse("2026-10-31")))
        assertFalse(period.contains(LocalDate.parse("2026-12-01")))
        assertTrue(ReportingPeriod(LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-01")).contains(LocalDate.parse("2026-11-01")))
    }

    @Test
    fun `hike usage cannot have negative participants`() {
        assertFailsWith<IllegalArgumentException> { HikeUsage(UUID.randomUUID(), false, -1) }
    }
}
