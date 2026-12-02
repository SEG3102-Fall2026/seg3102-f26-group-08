package seg3102.hikingapp.infrastructure.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import seg3102.hikingapp.domain.HikerandOrganizerManagement.HikerRepository

@Service
class CarHmsUserDetailsService(
    private val hikers: HikerRepository,
    @Value("\${hiking.security.admin.email}") private val adminEmail: String,
    @Value("\${hiking.security.admin.password-hash:}") private val adminPasswordHash: String
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val email = username.trim()

        // Temporary administrator account, configured outside the database.
        if (email.equals(adminEmail, ignoreCase = true)) {
            if (adminPasswordHash.isBlank()) {
                throw UsernameNotFoundException("Administrator account is not configured.")
            }

            return User.withUsername(adminEmail)
                .password(adminPasswordHash)
                .authorities(SimpleGrantedAuthority("ROLE_ADMIN"))
                .build()
        }

        // Regular hiker account.
        val hiker = hikers.findByEmail(email)
            ?: throw UsernameNotFoundException("Account not found.")

        val authorities = mutableListOf(
            SimpleGrantedAuthority("ROLE_HIKER")
        )

        if (hiker.isOrganizer()) {
            authorities.add(SimpleGrantedAuthority("ROLE_ORGANIZER"))
        }

        return User.withUsername(hiker.email)
            .password(hiker.passwordHash)
            .authorities(authorities)
            .build()
    }
}
