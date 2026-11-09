package seg3102.hikingapp.stubs

import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeFactory
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleAction
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleRecord
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import java.time.ZonedDateTime
import java.util.UUID

class StubHikeFactory : HikeFactory {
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
        initialLifecycle = listOf(
            HikeLifecycleRecord(
                HikeLifecycleAction.CREATED,
                organizerId.toString(),
                occurredAt = createdAt
            )
        )
    )
}

class InMemoryHikeRepository : HikeRepository {
    val records: MutableMap<UUID, Hike> = linkedMapOf()

    override fun findById(id: UUID): Hike? = records[id]

    override fun save(hike: Hike) {
        records[hike.id] = hike
    }
}
