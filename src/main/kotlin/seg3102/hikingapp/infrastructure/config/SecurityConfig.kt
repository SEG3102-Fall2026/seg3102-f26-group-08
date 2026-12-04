package seg3102.hikingapp.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter
import seg3102.hikingapp.infrastructure.security.DevActorHeaderFilter
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.http.HttpStatus

@Configuration
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun authenticationManager(
        configuration: AuthenticationConfiguration
    ): AuthenticationManager {
        return configuration.authenticationManager
    }

    @Bean
    fun securityFilterChain(http: HttpSecurity, devActorHeaderFilter: DevActorHeaderFilter): SecurityFilterChain {
        http
            .cors { }
            .csrf { it.disable() }
            .sessionManagement {
                it.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            }
            .authorizeHttpRequests {
                it
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers("/api/auth/login", "/api/auth/me", "/api/auth/logout").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikers/register").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/hikers/me/sign-ups").hasRole("HIKER")
                    .requestMatchers(HttpMethod.GET, "/api/hikes").permitAll()
                    .requestMatchers("/api/admin/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/hikes").hasAnyRole("ORGANIZER", "HIKER")
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/sign-ups").hasRole("HIKER")
                    .requestMatchers(HttpMethod.POST, "/api/sign-ups/*/cancel").hasRole("HIKER")
                    .requestMatchers(HttpMethod.GET, "/api/hikes/organized").hasRole("ORGANIZER")
                    .requestMatchers(HttpMethod.GET, "/api/hikes/{hikeId}").permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/hikes/*/cancel")
                    .hasAnyRole("ORGANIZER", "ADMIN")
                    .requestMatchers(HttpMethod.GET, "/api/trails", "/api/trails/**").permitAll()
                    .anyRequest().authenticated()
            }
            .formLogin { it.disable() }
            .httpBasic { it.disable() }
            .exceptionHandling {
                it.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            }
            .addFilterBefore(devActorHeaderFilter, AnonymousAuthenticationFilter::class.java)

        return http.build()
    }

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val configuration = CorsConfiguration().apply {
            allowedOrigins = listOf("http://localhost:4200")
            allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            allowedHeaders = listOf("Content-Type", "X-Requested-With")
            allowCredentials = true
        }

        return UrlBasedCorsConfigurationSource().apply {
            registerCorsConfiguration("/**", configuration)
        }
    }
}
