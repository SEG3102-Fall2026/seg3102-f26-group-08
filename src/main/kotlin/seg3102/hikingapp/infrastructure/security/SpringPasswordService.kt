package seg3102.hikingapp.infrastructure.security

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import seg3102.hikingapp.domain.HikerandOrganizerManagement.PasswordService

@Component
class SpringPasswordService : PasswordService {

    private val encoder = BCryptPasswordEncoder()

    override fun hash(password: String): String {
        require(password.isNotBlank()) {
            "Password cannot be blank"
        }

        return encoder.encode(password)
    }

    fun matches(password: String, passwordHash: String): Boolean {
        return encoder.matches(password, passwordHash)
    }
}
