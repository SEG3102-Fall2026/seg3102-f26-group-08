package seg3102.hikingapp.infrastructure.persistence

import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.TrailCatalog.*
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

/** Sample accounts, trails, hikes and sign-ups. Fixed identifiers so the data lines up across repositories. */
internal object SampleData {
    val PINK_LAKE: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a001")
    val KING_MOUNTAIN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a002")
    val LUSKVILLE_FALLS: UUID = UUID.fromString("00000000-0000-0000-0000-00000000a003")

    val ORGANIZER_BEA: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b001")
    val ORGANIZER_CAL: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b002")
    val HIKER_ALEX: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b003")
    val HIKER_DANA: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b004")
    val HIKER_EVAN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000b005")

    val HIKE_PINK_LAKE: UUID = UUID.fromString("00000000-0000-0000-0000-00000000c001")
    val HIKE_KING_MOUNTAIN: UUID = UUID.fromString("00000000-0000-0000-0000-00000000c002")

    val trails = listOf(
        Trail(
            PINK_LAKE, "Pink Lake Trail", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND,
            Route(
                listOf(
                    RoutePoint(45.4664, -75.8098), RoutePoint(45.4681, -75.8121), RoutePoint(45.4697, -75.8150),
                    RoutePoint(45.4690, -75.8186), RoutePoint(45.4668, -75.8195), RoutePoint(45.4650, -75.8170),
                    RoutePoint(45.4652, -75.8128), RoutePoint(45.4664, -75.8098)
                )
            )
        ),
        Trail(
            KING_MOUNTAIN, "King Mountain Trail", true, SkillLevel.INTERMEDIATE, OpenSeason.SUMMER_ONLY,
            Route(
                listOf(
                    RoutePoint(45.4868, -75.8607), RoutePoint(45.4885, -75.8630), RoutePoint(45.4902, -75.8664),
                    RoutePoint(45.4893, -75.8701), RoutePoint(45.4870, -75.8690), RoutePoint(45.4861, -75.8648),
                    RoutePoint(45.4868, -75.8607)
                )
            )
        ),
        Trail(
            LUSKVILLE_FALLS, "Luskville Falls Trail", true, SkillLevel.ADVANCED, OpenSeason.YEAR_ROUND,
            Route(
                listOf(
                    RoutePoint(45.5303, -76.0091), RoutePoint(45.5330, -76.0080), RoutePoint(45.5361, -76.0062),
                    RoutePoint(45.5392, -76.0048), RoutePoint(45.5420, -76.0031)
                )
            )
        )
    )

    fun hikers(clock: Clock, passwordHash: String): List<Hiker> {
        val now = ZonedDateTime.now(clock)
        fun hiker(id: UUID, email: String, name: String, level: SkillLevel, organizer: Boolean) = Hiker(
            id, email, LocalDate.of(1990, 1, 1),
            PersonalInformation(name, "613-555-0101", "1 Sussex Drive, Ottawa", "Emergency Contact", "613-555-0102", level, LocalDate.of(1990, 1, 1)),
            passwordHash, WaiverAcceptance(now),
            certification = if (organizer) LeaderCertification("CERT-$name", LocalDate.of(2024, 1, 1), LocalDate.of(2029, 12, 31)) else null,
            organizerLevel = if (organizer) level else null
        )
        return listOf(
            hiker(ORGANIZER_BEA, "organizer@cairn.example", "Bea Organizer", SkillLevel.ADVANCED, true),
            hiker(ORGANIZER_CAL, "organizer2@cairn.example", "Cal Organizer", SkillLevel.EXPERT, true),
            hiker(HIKER_ALEX, "hiker@cairn.example", "Alex Hiker", SkillLevel.INTERMEDIATE, false),
            hiker(HIKER_DANA, "dana@cairn.example", "Dana Hiker", SkillLevel.BEGINNER, false),
            hiker(HIKER_EVAN, "evan@cairn.example", "Evan Hiker", SkillLevel.ADVANCED, false)
        )
    }

    fun hikes(clock: Clock): List<Hike> {
        val today = ZonedDateTime.now(clock).truncatedTo(ChronoUnit.DAYS)
        fun hike(id: UUID, title: String, trail: UUID, organizer: UUID, inDays: Long, capacity: Int, meetingPoint: MeetingPoint?) =
            today.plusDays(inDays).withHour(9).let { start ->
                Hike(
                    id, title, "Sample hike for the demo.", trail, organizer, start, 180, start.minusDays(7), capacity,
                    listOf(HikeLifecycleRecord(HikeLifecycleAction.CREATED, organizer.toString(), occurredAt = today)),
                    meetingPoint
                )
            }
        return listOf(
            hike(HIKE_PINK_LAKE, "Pink Lake morning loop", PINK_LAKE, ORGANIZER_BEA, 12, 2, MeetingPoint(45.4659, -75.8089))
                .also { it.markFull(today, "System") },
            hike(HIKE_KING_MOUNTAIN, "King Mountain lookout", KING_MOUNTAIN, ORGANIZER_CAL, 20, 10, null)
        )
    }

    /** Pink Lake is full: two confirmed and one waitlisted, so Cancel Hike has sign-ups to cancel. */
    fun signUps(clock: Clock): List<SignUp> {
        val now = ZonedDateTime.now(clock)
        return listOf(
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d001"), HIKE_PINK_LAKE, HIKER_ALEX, now.minusDays(3), SignUpStatus.CONFIRMED),
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d002"), HIKE_PINK_LAKE, HIKER_DANA, now.minusDays(2), SignUpStatus.CONFIRMED),
            SignUp(UUID.fromString("00000000-0000-0000-0000-00000000d003"), HIKE_PINK_LAKE, HIKER_EVAN, now.minusDays(1), SignUpStatus.WAITLISTED, WaitlistPosition(1))
        )
    }
}
