package seg3102.hikingapp.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import seg3102.hikingapp.application.usecases.RegisterHiker
import seg3102.hikingapp.application.usecases.implementation.RegisterHikerApplication
import seg3102.hikingapp.application.usecases.UpdateHiker
import seg3102.hikingapp.application.usecases.implementation.UpdateHikerApplication
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AdministratorAuthority
import seg3102.hikingapp.domain.HikerandOrganizerManagement.AuthenticatedHikerResolver
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerFacade
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.HikerandOrganizerManagement.RegistrationServices
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.infrastructure.registration.SpringHikerFactory
import seg3102.hikingapp.infrastructure.registration.TemporaryInvitationRepository
import seg3102.hikingapp.infrastructure.registration.TemporaryRegistrationTransaction
import java.time.Clock

@Configuration
class RegistrationConfig {

    @Bean
    fun registrationServices(
        invitations: TemporaryInvitationRepository,
        factory: SpringHikerFactory,
        transaction: TemporaryRegistrationTransaction
    ): RegistrationServices =
        RegistrationServices(
            invitations = invitations,
            factory = factory,
            transaction = transaction
        )

    @Bean
    fun hikerFacade(
        hikers: HikerRepository,
        administrators: AdministratorAuthority,
        hikerResolver: AuthenticatedHikerResolver,
        events: DomainEventEmitter,
        clock: Clock,
        registration: RegistrationServices
    ): HikerFacade =
        HikerFacade(
            hikers = hikers,
            administratorAuthority = administrators,
            hikerResolver = hikerResolver,
            events = events,
            clock = clock,
            registration = registration
        )

    @Bean
    fun registerHiker(hikers: HikerFacade): RegisterHiker =
        RegisterHikerApplication(hikers)

    @Bean
    fun updateHiker(hikers: HikerFacade): UpdateHiker =
        UpdateHikerApplication(hikers)
}