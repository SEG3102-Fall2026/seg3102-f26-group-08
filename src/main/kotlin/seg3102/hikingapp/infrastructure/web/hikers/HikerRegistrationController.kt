package seg3102.hikingapp.infrastructure.web.hikers

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import seg3102.hikingapp.application.dtos.queries.RegisterHikerDto
import seg3102.hikingapp.application.usecases.RegisterHiker
import java.util.UUID

data class RegistrationResponse(
    val id: UUID,
    val message: String
)

@RestController
@RequestMapping("/api/hikers")
class HikerRegistrationController(
    private val registerHiker: RegisterHiker
) {

    @PostMapping("/register")
    fun register(
        @RequestBody body: RegisterHikerDto
    ): ResponseEntity<Any> {

        val hikerId = registerHiker.registerHiker(body)

        return if (hikerId != null) {
            ResponseEntity.status(HttpStatus.CREATED)
                .body(
                    RegistrationResponse(
                        id = hikerId,
                        message = "Registration successful."
                    )
                )
        } else {
            ResponseEntity.badRequest()
                .body(
                    mapOf(
                        "message" to
                                "Registration could not be completed. Check your information and invitation code."
                    )
                )
        }
    }
}