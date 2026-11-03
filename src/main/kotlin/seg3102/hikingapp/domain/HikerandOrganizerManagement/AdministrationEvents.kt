package seg3102.hikingapp.domain.HikerandOrganizerManagement

import seg3102.hikingapp.application.dtos.queries.MembershipStatus
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.shared.DomainEvent
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class HikerMembershipStatusUpdated(
    val hikerId: UUID,
    val previousStatus: MembershipStatus,
    val newStatus: MembershipStatus,
    val updatedBy: String,        // actor subject
    val occurredAt: Instant
) : DomainEvent

data class HikerCertificationRecorded(
    val hikerId: UUID,
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate,
    val organizerLevel: SkillLevel,
    val recordedBy: String,       // actor subject
    val occurredAt: Instant
) : DomainEvent