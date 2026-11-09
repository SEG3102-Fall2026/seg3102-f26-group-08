package seg3102.hikingapp.domain.HikeManagement

import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

class HikeFacade(
    private val hikes: HikeRepository,
    private val factory: HikeFactory,
    private val organizers: OrganizerResolver,
    private val hikerLookup: HikerLookup,
    private val trails: TrailHikePolicy,
    private val events: DomainEventEmitter,
    private val clock: Clock,
    private val notifications: HikeNotificationService? = null,
    private val administrators: (AuthenticatedActor) -> Boolean = { false }
) {
    fun create(actor: AuthenticatedActor, info: CreateHikeDto): UUID? {
        val organizerId = organizers.resolve(actor) ?: return null
        val organizer = hikerLookup.findById(organizerId) ?: return null
        val certification = organizer.certification ?: return null
        val organizerLevel = organizer.organizerLevel ?: return null
        if (organizerLevel < seg3102.hikingapp.application.dtos.queries.SkillLevel.ADVANCED) return null
        val start = info.startTime.atZone(ZoneId.of("America/Toronto"))
        val deadline = info.registrationDeadline.atZone(ZoneId.of("America/Toronto"))
        val now = ZonedDateTime.now(clock).withZoneSameInstant(start.zone)
        if (!certification.isValidOn(start.toLocalDate())) return null
        if (!trails.allowsHike(info.trailId, start.toLocalDate())) return null
        if (start.isBefore(now) || deadline.isBefore(now) || deadline.isAfter(start) ||
            deadline.isBefore(start.minusDays(14))
        ) return null
        val hike = factory.create(info, organizerId, start, deadline, now)
        hikes.save(hike)
        events.emit(HikeCreated(hike.id, organizerId, info.trailId, now))
        return hike.id
    }

    fun close(infoId: UUID): Boolean {
        val hike = hikes.findById(infoId) ?: return false
        val now = ZonedDateTime.now(clock).withZoneSameInstant(hike.startTime.zone)
        if (!hike.close(now, "System")) return false
        hikes.save(hike)
        events.emit(HikeClosed(hike.id, now))
        return true
    }

    fun cancel(actor: AuthenticatedActor, infoId: UUID, reason: String): Boolean {
        val hike = hikes.findById(infoId) ?: return false
        val organizerId = organizers.resolve(actor)
        val authorized = administrators(actor) || organizerId == hike.organizerId
        if (!authorized) return false
        val now = ZonedDateTime.now(clock).withZoneSameInstant(hike.startTime.zone)
        if (!hike.cancel(now, actor.subject, reason)) return false
        hikes.save(hike)
        notifications?.notifyCancellation(hike)
        events.emit(HikeCancelled(hike.id, reason, now))
        return true
    }

    fun findById(hikeId: UUID): Hike? {
        return hikes.findById(hikeId)
    }

    fun markFull(hikeId: UUID, performer: String): Boolean {
        val hike = hikes.findById(hikeId) ?: return false
        val now = ZonedDateTime.now(clock).withZoneSameInstant(hike.startTime.zone)

        if (!hike.markFull(now, performer)) return false

        hikes.save(hike)
        return true
    }

    fun reopen(hikeId: UUID, performer: String): Boolean {
        val hike = hikes.findById(hikeId) ?: return false
        val now = ZonedDateTime.now(clock).withZoneSameInstant(hike.startTime.zone)

        if (!hike.reopen(now, performer)) return false

        hikes.save(hike)
        return true
    }
}
