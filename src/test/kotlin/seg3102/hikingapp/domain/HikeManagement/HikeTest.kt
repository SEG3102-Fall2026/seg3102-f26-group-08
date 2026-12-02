package seg3102.hikingapp.domain.HikeManagement

import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HikeTest {
    private val zone = ZoneId.of("America/Toronto")
    private val start = ZonedDateTime.of(2026, 11, 10, 9, 0, 0, 0, zone)
    private val deadline = ZonedDateTime.of(2026, 10, 27, 9, 0, 0, 0, zone)

    private fun hike() = Hike(
        UUID.randomUUID(), "Ridge", "A guided hike", UUID.randomUUID(), UUID.randomUUID(),
        start, 180, deadline, 12
    )

    @Test
    fun `closing before deadline is rejected`() {
        assertFalse(hike().close(deadline.minusMinutes(1), "System"))
    }

    @Test
    fun `closing after deadline records system lifecycle`() {
        val hike = hike()
        assertTrue(hike.close(deadline.plusMinutes(1), "System"))
        assertEquals(HikeStatus.CLOSED, hike.status)
        assertEquals(HikeLifecycleAction.CLOSED, hike.lifecycleRecords.last().action)
    }

    @Test
    fun `cancellation requires a reason and cannot happen after start`() {
        val hike = hike()
        assertFalse(hike.cancel(start.minusDays(1), "organizer", " "))
        assertFalse(hike.cancel(start.plusSeconds(1), "organizer", "unsafe"))
        assertEquals(HikeStatus.OPEN, hike.status)
    }

    @Test
    fun `cancellation records reason and performer`() {
        val hike = hike()
        assertTrue(hike.cancel(start.minusDays(1), "organizer-bea", "Unsafe trail conditions"))
        assertEquals(HikeStatus.CANCELLED, hike.status)
        assertEquals("organizer-bea", hike.lifecycleRecords.last().performer)
        assertEquals("Unsafe trail conditions", hike.lifecycleRecords.last().reason)
    }
}

class MeetingPointTest {
    @Test
    fun `valid coordinates create a meeting point`() {
        assertEquals(MeetingPoint(45.4655, -75.809), MeetingPoint.of(45.4655, -75.809))
    }

    @Test
    fun `out of range coordinates are rejected`() {
        kotlin.test.assertNull(MeetingPoint.of(95.0, -75.809))
        kotlin.test.assertNull(MeetingPoint.of(45.0, -181.0))
    }
}
