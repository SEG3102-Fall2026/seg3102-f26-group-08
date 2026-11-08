package seg3102.hikingapp.contracts.reminders

import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.application.usecases.implementation.SendHikeReminderApplication
import seg3102.hikingapp.contracts.shared.ScenarioContext
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PersonalInformation
import seg3102.hikingapp.domain.HikerandOrganizerManagement.WaiverAcceptance
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminder
import seg3102.hikingapp.domain.NotificationsandReminders.NotificationFacade
import seg3102.hikingapp.domain.NotificationsandReminders.ReminderDeliveryStatus
import seg3102.hikingapp.domain.TrailCatalog.OpenSeason
import seg3102.hikingapp.domain.TrailCatalog.Route
import seg3102.hikingapp.domain.TrailCatalog.RoutePoint
import seg3102.hikingapp.domain.TrailCatalog.Trail
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.stubs.InMemoryHikeLookup
import seg3102.hikingapp.stubs.InMemoryHikeReminderRepository
import seg3102.hikingapp.stubs.InMemoryHikerLookup
import seg3102.hikingapp.stubs.InMemoryTrailLookup
import seg3102.hikingapp.stubs.RecordingDomainEventEmitter
import seg3102.hikingapp.stubs.RecordingEmailService
import seg3102.hikingapp.stubs.StubHikeReminderFactory
import seg3102.hikingapp.stubs.StubWeatherService
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.UUID

/** Test world of send_hike_reminder.feature. */
class SendHikeReminderFixture {
    val hikes = InMemoryHikeLookup()
    val trails = InMemoryTrailLookup()
    val hikers = InMemoryHikerLookup()
    val reminders = InMemoryHikeReminderRepository()
    val events = RecordingDomainEventEmitter()
    val weatherService = StubWeatherService()
    val emailService = RecordingEmailService()

    var dto: SendHikeReminderDto? = null
    var result: Boolean? = null

    /** Built when the command is invoked, so it uses the clock of the scenario. */
    fun command(): SendHikeReminder = SendHikeReminderApplication(
        NotificationFacade(
            ScenarioContext.clock, hikes, reminders, trails,
            WeatherForecastingFacade(weatherService), hikers,
            StubHikeReminderFactory(), events
        ),
        emailService
    )

    fun hikeId(name: String): UUID = UUID.nameUUIDFromBytes("hike:$name".toByteArray())

    fun hike(name: String): Hike = checkNotNull(hikes.hikes[hikeId(name)]) { "hike \"$name\" is not defined" }

    fun addHike(name: String, startTime: ZonedDateTime) {
        val trail = Trail(
            id = UUID.nameUUIDFromBytes("trail:$name".toByteArray()),
            name = "$name Trail",
            hikingPermitted = true,
            difficulty = SkillLevel.INTERMEDIATE,
            openSeason = OpenSeason.YEAR_ROUND,
            route = Route(listOf(RoutePoint(45.4215, -75.6972), RoutePoint(45.43, -75.70)))
        )
        trails.trails[trail.id] = trail
        hikes.hikes[hikeId(name)] = Hike(
            id = hikeId(name),
            title = name,
            description = "Hike $name",
            trailId = trail.id,
            organizerId = UUID.nameUUIDFromBytes("organizer:Bea".toByteArray()),
            startTime = startTime,
            expectedDurationMinutes = 180,
            registrationDeadline = startTime.minusDays(1),
            capacity = 10
        )
    }

    fun addConfirmedSignUps(name: String, count: Int) {
        val confirmed = hikes.confirmed.getOrPut(hikeId(name)) { mutableListOf() }
        repeat(count) { i ->
            val id = UUID.nameUUIDFromBytes("hiker:$name:$i".toByteArray())
            hikers.hikers[id] = hiker(id, "hiker$i@example.com")
            confirmed.add(id)
        }
    }

    fun confirmedEmails(name: String): Set<String> =
        hikes.confirmedHikers(hikeId(name)).map { hikers.hikers.getValue(it).email }.toSet()

    fun recordPreviousReminder(name: String) {
        val hikerId = hikes.confirmedHikers(hikeId(name)).first()
        reminders.save(
            HikeReminder(UUID.randomUUID(), hikeId(name), hikerId, ZonedDateTime.now(ScenarioContext.clock), ReminderDeliveryStatus.SENT)
        )
    }

    private fun hiker(id: UUID, email: String) = Hiker(
        id = id,
        email = email,
        dateOfBirth = LocalDate.parse("1995-05-05"),
        personalInformation = PersonalInformation(
            "Hiker $email", "613-555-0101", "10 Bank Street", "Sam", "613-555-0102",
            SkillLevel.INTERMEDIATE, LocalDate.parse("1995-05-05")
        ),
        passwordHash = "hash",
        waiverAcceptance = WaiverAcceptance(Instant.parse("2026-01-01T12:00:00Z"))
    )
}
