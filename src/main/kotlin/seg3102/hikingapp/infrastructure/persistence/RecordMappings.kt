package seg3102.hikingapp.infrastructure.persistence

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.TrailCatalog.*
import seg3102.hikingapp.domain.NotificationsandReminders.*
import java.time.ZonedDateTime
import java.util.Locale

internal fun normalizedEmail(email: String) = email.trim().lowercase(Locale.ROOT)

internal fun Hiker.toRecord() = HikerRecord(
    id, normalizedEmail(email), passwordHash, personalInformation.names, personalInformation.phone,
    personalInformation.homeAddress, personalInformation.emergencyContactName,
    personalInformation.emergencyContactPhone, skillLevel.name, dateOfBirth,
    waiverAcceptance.acceptedAt.toString(), waiverAcceptance.guardianName,
    waiverAcceptance.guardianAcceptedAt?.toString(), waiverAcceptance.waiverAccepted,
    waiverAcceptance.guardianWaiverAccepted, membershipStatus.name, certification?.certificateNumber,
    certification?.issueDate, certification?.expiryDate, organizerLevel?.name
)
internal fun HikerRecord.toDomain() = Hiker(
    id, email, birthDate, PersonalInformation(names, phone, homeAddress, emergencyContactName,
        emergencyContactPhone, SkillLevel.valueOf(skillLevel), birthDate), passwordHash,
    WaiverAcceptance(ZonedDateTime.parse(waiverAt), guardianName, guardianAt?.let(ZonedDateTime::parse),
        waiverAccepted, guardianWaiverAccepted), MembershipStatus.valueOf(membershipStatus),
    certificateNumber?.let { LeaderCertification(it, requireNotNull(certificateIssue), requireNotNull(certificateExpiry)) },
    organizerLevel?.let(SkillLevel::valueOf)
)

// Use string timestamps to preserve the original time zone, not just the instant.
internal data class LifecycleSnapshot(val action: String, val performer: String, val reason: String?, val occurredAt: String)
internal fun Hike.toRecord(json: ObjectMapper) = HikeRecord(
    id, title, description, trailId, organizerId, startTime.toString(), expectedDurationMinutes,
    registrationDeadline.toString(), capacity, status.name,
    json.writeValueAsString(lifecycleRecords.map { LifecycleSnapshot(it.action.name, it.performer, it.reason, it.occurredAt.toString()) }),
    meetingPoint?.latitude, meetingPoint?.longitude
)
internal fun HikeRecord.toDomain(json: ObjectMapper) = Hike(
    id, title, description, trailId, organizerId, ZonedDateTime.parse(startTime), expectedDurationMinutes,
    ZonedDateTime.parse(registrationDeadline), capacity,
    json.readValue<List<LifecycleSnapshot>>(lifecycleJson).map {
        HikeLifecycleRecord(HikeLifecycleAction.valueOf(it.action), it.performer, it.reason, ZonedDateTime.parse(it.occurredAt))
    }, meetingLatitude?.let { MeetingPoint(it, requireNotNull(meetingLongitude)) }, HikeStatus.valueOf(status)
)
internal fun Trail.toRecord(json: ObjectMapper) = TrailRecord(id, name, hikingPermitted, difficulty.name,
    openSeason.name, json.writeValueAsString(route.points))
internal fun TrailRecord.toDomain(json: ObjectMapper) = Trail(id, name, hikingPermitted,
    SkillLevel.valueOf(difficulty), OpenSeason.valueOf(openSeason), Route(json.readValue<List<RoutePoint>>(routeJson)))
internal fun SignUp.toRecord() = SignUpRecord(id, hikeId, hikerId, signedUpAt.toString(), status.name, waitlistPosition?.position)
internal fun SignUpRecord.toDomain() = SignUp(id, hikeId, hikerId, ZonedDateTime.parse(signedUpAt),
    SignUpStatus.valueOf(status), waitlistPosition?.let(::WaitlistPosition))
internal fun HikeReminder.toRecord() = ReminderRecord(id, hikeId, hikerId, attemptedAt.toString(), status.name)
