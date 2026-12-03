package seg3102.hikingapp.domain.HikeManagement

import java.time.ZonedDateTime
import java.util.UUID

enum class HikeStatus { OPEN, FULL, CLOSED, CANCELLED }

data class HikeLifecycleRecord(
    val action: HikeLifecycleAction,
    val performer: String,
    val reason: String? = null,
    val occurredAt: ZonedDateTime
)

enum class HikeLifecycleAction { CREATED, CLOSED, CANCELLED, MARKED_FULL, REOPENED }

class Hike(
    val id: UUID,
    val title: String,
    val description: String,
    val trailId: UUID,
    val organizerId: UUID,
    val startTime: ZonedDateTime,
    val expectedDurationMinutes: Int,
    val registrationDeadline: ZonedDateTime,
    val capacity: Int,
    initialLifecycle: List<HikeLifecycleRecord> = emptyList(),
    /** Bonus: hiking map. Null for hikes created without one; the trail's starting point is used instead. */
    val meetingPoint: MeetingPoint? = null,
    initialStatus: HikeStatus = HikeStatus.OPEN
) {
    var status: HikeStatus = initialStatus
        private set

    val lifecycleRecords: List<HikeLifecycleRecord>
        get() = records.toList()

    private val records = initialLifecycle.toMutableList()

    init {
        require(title.isNotBlank()) { "title is required" }
        require(description.isNotBlank()) { "description is required" }
        require(expectedDurationMinutes > 0) { "duration must be positive" }
        require(capacity > 0) { "capacity must be positive" }
        require(registrationDeadline <= startTime) { "registration deadline must not be after start" }
    }

    fun close(now: ZonedDateTime, performer: String): Boolean {
        if (status == HikeStatus.CANCELLED || status == HikeStatus.CLOSED) return false
        if (now.isBefore(registrationDeadline)) return false
        status = HikeStatus.CLOSED
        records += HikeLifecycleRecord(HikeLifecycleAction.CLOSED, performer, occurredAt = now)
        return true
    }

    fun cancel(now: ZonedDateTime, performer: String, reason: String): Boolean {
        if (reason.isBlank() || status == HikeStatus.CANCELLED || now.isAfter(startTime)) return false
        status = HikeStatus.CANCELLED
        records += HikeLifecycleRecord(HikeLifecycleAction.CANCELLED, performer, reason, now)
        return true
    }

    fun markFull(now: ZonedDateTime, performer: String): Boolean {
        if (status != HikeStatus.OPEN) return false

        status = HikeStatus.FULL
        records += HikeLifecycleRecord(
            HikeLifecycleAction.MARKED_FULL,
            performer,
            occurredAt = now
        )
        return true
    }

    fun reopen(now: ZonedDateTime, performer: String): Boolean {
        if (status != HikeStatus.FULL) return false

        status = HikeStatus.OPEN
        records += HikeLifecycleRecord(
            HikeLifecycleAction.REOPENED,
            performer,
            occurredAt = now
        )
        return true
    }
}
