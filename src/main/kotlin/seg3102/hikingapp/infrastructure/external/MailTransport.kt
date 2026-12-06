package seg3102.hikingapp.infrastructure.external

import org.slf4j.LoggerFactory
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender

/** How an email leaves the system. Failures are thrown, never swallowed. */
interface MailTransport {
    fun send(to: String, subject: String, body: String)
}

/** Real delivery through an SMTP server (for example a Mailtrap sandbox inbox). */
class SmtpMailTransport(private val sender: JavaMailSender, private val from: String) : MailTransport {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(to: String, subject: String, body: String) {
        val message = SimpleMailMessage().apply {
            setFrom(from)
            setTo(to)
            setSubject(subject)
            setText(body)
        }
        sender.send(message)
        log.info("[email] sent \"{}\" to {}", subject, to)
    }
}

/**
 * Used when SMTP_HOST is empty, so `docker compose up` works without an email account.
 * The whole message is written to the backend log instead of being delivered.
 */
class LoggingMailTransport : MailTransport {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(to: String, subject: String, body: String) {
        log.info("[email: log only, SMTP_HOST is not set]\nTo: {}\nSubject: {}\n\n{}", to, subject, body)
    }
}
