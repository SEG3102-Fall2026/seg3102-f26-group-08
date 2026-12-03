package seg3102.hikingapp.infrastructure.persistence

import jakarta.persistence.*
import java.time.LocalDate
import java.util.UUID

// Persistence records are deliberately separate from the domain aggregates.
@Entity
@Table(name = "hikers", uniqueConstraints = [UniqueConstraint(columnNames = ["email"])])
class HikerRecord(
    @Id var id: UUID,
    var email: String,
    var passwordHash: String,
    var names: String,
    var phone: String,
    var homeAddress: String,
    var emergencyContactName: String,
    var emergencyContactPhone: String,
    var skillLevel: String,
    var birthDate: LocalDate,
    var waiverAt: String,
    var guardianName: String?,
    var guardianAt: String?,
    var waiverAccepted: Boolean,
    var guardianWaiverAccepted: Boolean?,
    var membershipStatus: String,
    var certificateNumber: String?,
    var certificateIssue: LocalDate?,
    var certificateExpiry: LocalDate?,
    var organizerLevel: String?
)

@Entity
@Table(name = "invitations")
class InvitationRecord(@Id var code: String, var used: Boolean)

// D1 assumption: administrators are separate accounts, not hikers.
@Entity
@Table(name = "administrator_accounts")
class AdministratorRecord(@Id var email: String, var passwordHash: String)

@Entity
@Table(name = "trails")
class TrailRecord(
    @Id var id: UUID,
    var name: String,
    var hikingPermitted: Boolean,
    var difficulty: String,
    var openSeason: String,
    @Column(columnDefinition = "text") var routeJson: String
)

@Entity
@Table(name = "hikes", indexes = [Index(columnList = "trail_id"), Index(columnList = "organizer_id")])
class HikeRecord(
    @Id var id: UUID,
    var title: String,
    @Column(columnDefinition = "text") var description: String,
    @Column(name = "trail_id") var trailId: UUID,
    @Column(name = "organizer_id") var organizerId: UUID,
    var startTime: String,
    var expectedDurationMinutes: Int,
    var registrationDeadline: String,
    var capacity: Int,
    var status: String,
    @Column(columnDefinition = "text") var lifecycleJson: String,
    var meetingLatitude: Double?,
    var meetingLongitude: Double?
)

@Entity
@Table(name = "sign_ups", indexes = [Index(columnList = "hike_id"), Index(columnList = "hiker_id")])
class SignUpRecord(
    @Id var id: UUID,
    @Column(name = "hike_id") var hikeId: UUID,
    @Column(name = "hiker_id") var hikerId: UUID,
    var signedUpAt: String,
    var status: String,
    var waitlistPosition: Int?
)

@Entity
@Table(name = "hike_reminders", uniqueConstraints = [UniqueConstraint(columnNames = ["hike_id", "hiker_id"])])
class ReminderRecord(
    @Id var id: UUID,
    @Column(name = "hike_id") var hikeId: UUID,
    @Column(name = "hiker_id") var hikerId: UUID,
    var attemptedAt: String,
    var status: String
)
