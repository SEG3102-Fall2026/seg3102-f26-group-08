package seg3102.hikingapp.domain.HikeManagement

import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import java.time.ZonedDateTime
import java.util.UUID

class DefaultHikeFactory : HikeFactory {
    override fun create(
        info: CreateHikeDto,
        organizerId: UUID,
        startTime: ZonedDateTime,
        registrationDeadline: ZonedDateTime,
        createdAt: ZonedDateTime
    ): Hike = Hike(
        id = UUID.randomUUID(),
        title = info.title,
        description = info.description,
        trailId = info.trailId,
        organizerId = organizerId,
        startTime = startTime,
        expectedDurationMinutes = info.expectedDurationMinutes,
        registrationDeadline = registrationDeadline,
        capacity = info.capacity,
        initialLifecycle = listOf(HikeLifecycleRecord(HikeLifecycleAction.CREATED, organizerId.toString(), occurredAt = createdAt))
    )
}
