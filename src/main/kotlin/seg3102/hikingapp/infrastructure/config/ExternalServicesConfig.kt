package seg3102.hikingapp.infrastructure.config

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.mail.javamail.JavaMailSenderImpl
import seg3102.hikingapp.application.dtos.queries.SendHikeReminderDto
import seg3102.hikingapp.application.services.EmailService
import seg3102.hikingapp.application.services.SignUpEmailService
import seg3102.hikingapp.application.usecases.SendHikeReminder
import seg3102.hikingapp.application.usecases.implementation.SendHikeReminderApplication
import seg3102.hikingapp.domain.HikeManagement.HikeRepository
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository
import seg3102.hikingapp.domain.NotificationsandReminders.HikeLookup
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderFactory
import seg3102.hikingapp.domain.NotificationsandReminders.HikeReminderRepository
import seg3102.hikingapp.domain.NotificationsandReminders.HikerLookup
import seg3102.hikingapp.domain.NotificationsandReminders.NotificationFacade
import seg3102.hikingapp.domain.NotificationsandReminders.TrailLookup
import seg3102.hikingapp.domain.TrailCatalog.TrailRepository
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.domain.WeatherForecasting.WeatherService
import seg3102.hikingapp.domain.shared.DomainEventEmitter
import seg3102.hikingapp.infrastructure.external.EmailNotificationAdapter
import seg3102.hikingapp.infrastructure.external.LoggingMailTransport
import seg3102.hikingapp.infrastructure.external.MailTransport
import seg3102.hikingapp.infrastructure.external.OpenMeteoWeatherService
import seg3102.hikingapp.infrastructure.external.SmtpMailTransport
import seg3102.hikingapp.infrastructure.persistence.HikeWriteTransaction
import java.time.Clock
import java.time.Duration

/**
 * Wires the external services (weather, email) and Send Hike Reminder.
 * URLs, credentials and timeouts come from app.external.* (environment variables, see .env.example).
 */
@Configuration(proxyBeanMethods = false)
class ExternalServicesConfig {
    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun weatherService(
        @Value("\${app.external.weather-url:https://api.open-meteo.com/v1/forecast}") url: String,
        @Value("\${app.external.timeout-ms:3000}") timeoutMs: Long
    ): WeatherService = OpenMeteoWeatherService(url, Duration.ofMillis(timeoutMs), Duration.ofMillis(timeoutMs))

    @Bean
    fun weatherForecastingFacade(weather: WeatherService) = WeatherForecastingFacade(weather)

    /** SMTP when SMTP_HOST is set, otherwise the log-only transport. */
    @Bean
    fun mailTransport(
        @Value("\${app.external.smtp-host:}") host: String,
        @Value("\${app.external.smtp-port:587}") port: Int,
        @Value("\${app.external.smtp-user:}") user: String,
        @Value("\${app.external.smtp-password:}") password: String,
        @Value("\${app.external.smtp-from:CAR-HMS <no-reply@cairn.example>}") from: String,
        @Value("\${app.external.timeout-ms:3000}") timeoutMs: Long
    ): MailTransport {
        if (host.isBlank()) {
            log.info("SMTP_HOST is empty: emails are written to the log instead of being sent")
            return LoggingMailTransport()
        }
        val sender = JavaMailSenderImpl().apply {
            this.host = host
            this.port = port
            if (user.isNotBlank()) username = user
            if (password.isNotBlank()) this.password = password
            javaMailProperties.apply {
                put("mail.transport.protocol", "smtp")
                put("mail.smtp.auth", user.isNotBlank().toString())
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.connectiontimeout", timeoutMs.toString())
                put("mail.smtp.timeout", timeoutMs.toString())
                put("mail.smtp.writetimeout", timeoutMs.toString())
            }
        }
        log.info("Emails are sent through SMTP server {}:{}", host, port)
        return SmtpMailTransport(sender, from)
    }

    /**
     * EmailNotificationAdapter implements both email ports. It is exposed as two beans, each typed by one port,
     * so each port has exactly one bean (and a test can replace one port without removing the other).
     */
    @Bean
    fun signUpEmailService(
        transport: MailTransport,
        hikers: HikerRepository,
        hikes: HikeRepository,
        trails: TrailRepository
    ): SignUpEmailService = object : SignUpEmailService by EmailNotificationAdapter(transport, hikers, hikes, trails) {}

    @Bean
    fun emailService(
        transport: MailTransport,
        hikers: HikerRepository,
        hikes: HikeRepository,
        trails: TrailRepository
    ): EmailService = object : EmailService by EmailNotificationAdapter(transport, hikers, hikes, trails) {}

    @Bean
    fun notificationFacade(
        clock: Clock,
        hikes: HikeLookup,
        reminders: HikeReminderRepository,
        trails: TrailLookup,
        weather: WeatherForecastingFacade,
        hikers: HikerLookup,
        reminderFactory: HikeReminderFactory,
        events: DomainEventEmitter
    ) = NotificationFacade(clock, hikes, reminders, trails, weather, hikers, reminderFactory, events)

    /**
     * Used by the scheduler and the admin manual trigger. Runs under the same hike-row lock as the other
     * hike mutations, so the scheduler and an administrator cannot send the same reminder twice.
     */
    @Bean
    fun sendHikeReminder(
        notifications: NotificationFacade,
        emails: EmailService,
        tx: HikeWriteTransaction
    ): SendHikeReminder = object : SendHikeReminder {
        private val delegate = SendHikeReminderApplication(notifications, emails)
        override fun sendHikeReminder(hikeInfo: SendHikeReminderDto) =
            tx.atomic(hikeInfo.hikeId) { delegate.sendHikeReminder(hikeInfo) }
    }

    @Bean
    fun getHikeJobInfo(
        hikes: seg3102.hikingapp.domain.HikeManagement.HikeFacade,
        hikeLookup: HikeLookup,
        reminders: HikeReminderRepository
    ): seg3102.hikingapp.application.usecases.GetHikeJobInfo =
        seg3102.hikingapp.application.usecases.implementation.HikeJobInfoApplication(hikes, hikeLookup, reminders)
}
