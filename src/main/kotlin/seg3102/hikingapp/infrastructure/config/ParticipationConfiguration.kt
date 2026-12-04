package seg3102.hikingapp.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy
import seg3102.hikingapp.application.services.*
import seg3102.hikingapp.application.usecases.*
import seg3102.hikingapp.application.dtos.queries.*
import seg3102.hikingapp.infrastructure.persistence.HikeWriteTransaction
import seg3102.hikingapp.application.usecases.implementation.*
import seg3102.hikingapp.domain.HikerandOrganizerManagement.*
import seg3102.hikingapp.domain.HikeManagement.*
import seg3102.hikingapp.domain.HikeDiscoveryandMatching.*
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.*
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import java.time.Clock

/** Reuses the existing application commands; serialize sign-up mutations on the same hike row. */
@Configuration(proxyBeanMethods = false)
class ParticipationConfiguration {
    @Bean fun eligibilityPolicy() = EligibilityPolicy()
    @Bean fun hikeDiscoveryFacade(listings: HikeListingRepository, eligibility: EligibilityPolicy, clock: Clock) =
        HikeDiscoveryFacade(listings, eligibility, clock)
    @Bean fun signUpFacade(signUps: SignUpRepository, hikers: HikerFacade, hikes: HikeFacade, listings: HikeListingRepository,
        eligibility: EligibilityPolicy, clock: Clock) = SignUpFacade(signUps, hikers, hikes, listings, eligibility, clock)
    @Bean fun cancelSignUpFacade(signUps: SignUpRepository, hikers: HikerFacade, hikes: HikeFacade, clock: Clock) =
        CancelSignUpFacade(signUps, hikers, hikes, clock)
    @Bean fun browseHikesApplication(hikers: HikerFacade, discovery: HikeDiscoveryFacade) = BrowseHikesApplication(hikers, discovery)
    @Bean fun listMySignUpsApplication(hikers: HikerFacade, signUps: SignUpRepository, hikes: HikeRepository,
        trails: TrailRepository, clock: Clock) = ListMySignUpsApplication(hikers, signUps, hikes, trails, clock)
    @Bean fun signUpForHikeApplication(facade: SignUpFacade, @Lazy email: SignUpEmailService, tx: HikeWriteTransaction): SignUpForHike = object : SignUpForHike {
        private val delegate = SignUpForHikeApplication(facade, email)
        override fun signUpForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto) =
            tx.atomic(signUpInfo.hikeId) { delegate.signUpForHike(actor, signUpInfo) }
        override fun registerForHike(actor: AuthenticatedActor, signUpInfo: SignUpForHikeDto) =
            tx.atomic(signUpInfo.hikeId) { delegate.registerForHike(actor, signUpInfo) }
    }
    @Bean fun cancelSignUpApplication(facade: CancelSignUpFacade, @Lazy email: SignUpEmailService,
        signUps: SignUpRepository, tx: HikeWriteTransaction): CancelSignUp = object : CancelSignUp {
        private val delegate = CancelSignUpApplication(facade, email)
        override fun cancelSignUp(actor: AuthenticatedActor, cancellationInfo: CancelSignUpDto): Boolean {
            val hikeId = signUps.findById(cancellationInfo.signUpId)?.hikeId ?: return false
            return tx.atomic(hikeId) { delegate.cancelSignUp(actor, cancellationInfo) }
        }
        override fun cancelRegistration(actor: AuthenticatedActor, cancellationInfo: CancelSignUpDto) {
            val hikeId = signUps.findById(cancellationInfo.signUpId)?.hikeId
                ?: throw SignUpRejectedException(SignUpRejection.SIGN_UP_NOT_FOUND)
            tx.atomic(hikeId) { delegate.cancelRegistration(actor, cancellationInfo) }
        }
    }
}
