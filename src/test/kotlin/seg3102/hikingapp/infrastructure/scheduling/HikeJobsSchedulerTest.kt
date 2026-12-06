package seg3102.hikingapp.infrastructure.scheduling

import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.CloseHikeDto
import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.usecases.CloseHike
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeStatus
import seg3102.hikingapp.stubs.InMemoryHikeRepository
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.test.assertEquals

class HikeJobsSchedulerTest {
    private val zone = ZoneId.of("America/Toronto")
    private val now = ZonedDateTime.of(2026, 12, 5, 10, 0, 0, 0, zone)
    private val repo = InMemoryHikeRepository()
    private val closed = mutableListOf<UUID>()
    private val reminded = mutableListOf<SendHikeReminderDto>()

    private fun hike(start: ZonedDateTime, deadline: ZonedDateTime, status: HikeStatus = HikeStatus.OPEN) =
        Hike(UUID.randomUUID(), "H", "D", UUID.randomUUID(), UUID.randomUUID(), start, 60, deadline, 5, initialStatus = status)
            .also(repo::save)

    @Test
    fun `closes past-deadline hikes, reminds 24h hikes, and one failure does not stop the others`() {
        val failing = hike(now.plusDays(2), now.minusMinutes(5))
        val pastDeadline = hike(now.plusDays(2), now.minusMinutes(1), HikeStatus.FULL)
        hike(now.plusDays(2), now.plusMinutes(1))
        hike(now.plusDays(2), now.minusDays(1), HikeStatus.CLOSED)
        val tomorrow = hike(now.plusHours(24), now.plusHours(20))
        hike(now.plusHours(24), now.plusHours(20), HikeStatus.CANCELLED)
        hike(now.plusHours(30), now.plusHours(20))

        val close = object : CloseHike {
            override fun closeHike(hikeInfo: CloseHikeDto): Boolean {
                if (hikeInfo.hikeId == failing.id) throw IllegalStateException("db down")
                closed += hikeInfo.hikeId; return true
            }
        }
        val remind = object : SendHikeReminder {
            override fun sendHikeReminder(hikeInfo: SendHikeReminderDto): Boolean { reminded += hikeInfo; return true }
        }
        HikeJobsScheduler(repo, close, remind, Clock.fixed(now.toInstant(), zone)).runJobs()

        assertEquals(listOf(pastDeadline.id), closed)
        assertEquals(listOf(SendHikeReminderDto(tomorrow.id, manual = false)), reminded)
    }
}
