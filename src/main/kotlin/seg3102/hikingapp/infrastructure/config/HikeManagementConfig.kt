package seg3102.hikingapp.infrastructure.config

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.ApplicationEventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.hikingapp.application.dtos.queries.AuthenticatedActor
import seg3102.hikingapp.application.dtos.queries.CreateHikeDto
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.application.usecases.CancelHike
import seg3102.hikingapp.application.usecases.CloseHike
import seg3102.hikingapp.application.usecases.CreateHike
import seg3102.hikingapp.application.usecases.implementation.CancelHikeApplication
import seg3102.hikingapp.application.usecases.implementation.CloseHikeApplication
import seg3102.hikingapp.application.usecases.implementation.CreateHikeApplication
import seg3102.hikingapp.domain.HikeManagement.Hike
import seg3102.hikingapp.domain.HikeManagement.HikeFacade
import seg3102.hikingapp.domain.HikeManagement.HikeFactory
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleAction
import seg3102.hikingapp.domain.HikeManagement.HikeLifecycleRecord
import seg3102.hikingapp.domain.HikeManagement.HikeNotificationService
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikeManagement.HikerLookup
import seg3102.hikingapp.domain.HikeManagement.MeetingPoint
import seg3102.hikingapp.domain.HikeManagement.OrganizerResolver
import seg3102.hikingapp.domain.HikeManagement.TrailHikePolicy
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AdministratorAuthority
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AuthenticatedHikerResolver
import seg3102.hikingapp.domain.HikerandOrganizerManagement.Hiker
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRepository
import seg3102.hikingapp.domain.TrailCatalog.TrailCatalogFacade
import seg3102.hikingapp.domain.TrailCatalog.TrailFactory
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import seg3102.hikingapp.domain.shared.DomainEvent
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.infrastructure.hikes.SignUpCancellingHikeNotificationService
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Wires the Hike Management sub-domain (Create, Cancel and Close Hike) to its adapters.
 * The domain and application classes stay free of Spring annotations; this class builds them.
 * Repositories, the hiker resolver and the administrator authority come from Persons 1 and 2,
 * or from the temporary in-memory fallbacks until those are merged.
 */
@Configuration
class HikeManagementConfig {

    @Bean
    @ConditionalOnMissingBean
    fun applicationClock(): Clock = Clock.system(ZoneId.of("America/Toronto"))

    @Bean
    @ConditionalOnMissingBean
    fun domainEventEmitter(publisher: ApplicationEventPublisher): DomainEventEmitter =
        object : DomainEventEmitter {
            override fun emit(event: DomainEvent) = publisher.publishEvent(event)
        }

    @Bean
    @ConditionalOnMissingBean
    fun trailCatalogFacade(trails: TrailRepository, factory: TrailFactory) = TrailCatalogFacade(trails, factory)

    /** Creates new Hike aggregates with a random identifier and a CREATED lifecycle record. */
    @Bean
    @ConditionalOnMissingBean
    fun hikeFactory(): HikeFactory = object : HikeFactory {
        override fun create(
            info: CreateHikeDto,
            organizerId: UUID,
            startTime: ZonedDateTime,
            registrationDeadline: ZonedDateTime,
            createdAt: ZonedDateTime,
            meetingPoint: MeetingPoint?
        ): Hike = Hike(
            id = UUID.randomUUID(),
            title = info.title.trim(),
            description = info.description.trim(),
            trailId = info.trailId,
            organizerId = organizerId,
            startTime = startTime,
            expectedDurationMinutes = info.expectedDurationMinutes,
            registrationDeadline = registrationDeadline,
            capacity = info.capacity,
            initialLifecycle = listOf(
                HikeLifecycleRecord(HikeLifecycleAction.CREATED, organizerId.toString(), occurredAt = createdAt)
            ),
            meetingPoint = meetingPoint
        )
    }

    @Bean
    @ConditionalOnMissingBean
    fun organizerResolver(hikers: AuthenticatedHikerResolver): OrganizerResolver = object : OrganizerResolver {
        override fun resolve(actor: AuthenticatedActor): UUID? = hikers.resolve(actor)
    }

    @Bean
    @ConditionalOnMissingBean
    fun hikerLookup(hikers: HikerRepository): HikerLookup = object : HikerLookup {
        override fun findById(id: UUID): Hiker? = hikers.findById(id)
    }

    /** A hike may use a trail only when the trail exists, allows hiking and is in season on that date. */
    @Bean
    @ConditionalOnMissingBean
    fun trailHikePolicy(trails: TrailCatalogFacade): TrailHikePolicy = object : TrailHikePolicy {
        override fun allowsHike(trailId: UUID, date: LocalDate): Boolean =
            trails.findTrail(trailId)?.allowsHikeOn(date) ?: false
    }

    @Bean
    @ConditionalOnMissingBean
    fun hikeNotificationService(signUps: SignUpRepository, emails: SignUpEmailService): HikeNotificationService =
        SignUpCancellingHikeNotificationService(signUps, emails)

    @Bean
    fun hikeFacade(
        hikes: HikeRepository,
        factory: HikeFactory,
        organizers: OrganizerResolver,
        hikerLookup: HikerLookup,
        trails: TrailHikePolicy,
        events: DomainEventEmitter,
        clock: Clock,
        notifications: HikeNotificationService,
        administrators: AdministratorAuthority
    ) = HikeFacade(
        hikes, factory, organizers, hikerLookup, trails, events, clock, notifications,
        administrators = administrators::isAdministrator
    )

    @Bean
    fun createHike(hikes: HikeFacade): CreateHike = CreateHikeApplication(hikes)

    @Bean
    fun cancelHike(hikes: HikeFacade): CancelHike = CancelHikeApplication(hikes)

    /** Used by Person 5's scheduler and manual trigger. */
    @Bean
    fun closeHike(hikes: HikeFacade): CloseHike = CloseHikeApplication(hikes)
}
