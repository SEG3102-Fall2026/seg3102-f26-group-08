package seg3102.hikingapp.infrastructure.web.hikes

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import seg3102.hikingapp.infrastructure.web.NotAuthenticatedException
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejectedException
import seg3102.hikingapp.domain.SignUpandWaitlistManagement.SignUpRejection
import seg3102.hikingapp.infrastructure.web.trails.TrailController
import seg3102.hikingapp.infrastructure.web.trails.TrailNotFoundException
import java.util.UUID

/** Error body shared by the hike and trail endpoints. fieldErrors maps a request field to its message. */
data class ApiError(
    val status: Int,
    val error: String,
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
)

class HikeNotFoundException(hikeId: UUID) : RuntimeException("No hike exists with id $hikeId.")
class HikeRejectedException(message: String) : RuntimeException(message)
class HikeConflictException(message: String) : RuntimeException(message)
class HikeForbiddenException(message: String) : RuntimeException(message)

/**
 * Scoped to the hike and trail controllers so it does not override Person 1's authentication handler.
 * 400 invalid input, 401 not signed in, 403 not allowed, 404 unknown hike or trail,
 * 409 hike state prevents the change, 422 the domain rejected a valid request.
 */
@RestControllerAdvice(assignableTypes = [HikeController::class, AdminHikeController::class, BrowseHikesController::class, SignUpController::class, CancelSignUpController::class, MySignUpsController::class, TrailController::class])
class HikeApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalid(e: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val fields = e.bindingResult.fieldErrors.associate { it.field to (it.defaultMessage ?: "Invalid value.") }
        return error(HttpStatus.BAD_REQUEST, "Some fields need attention.", fields)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun unreadable(e: HttpMessageNotReadableException) =
        error(HttpStatus.BAD_REQUEST, "The request body is not valid JSON or has a value in the wrong format.")

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun badPath(e: MethodArgumentTypeMismatchException) =
        error(HttpStatus.BAD_REQUEST, "'${e.value}' is not a valid ${e.name}.")

    @ExceptionHandler(NotAuthenticatedException::class)
    fun unauthenticated(e: NotAuthenticatedException) = error(HttpStatus.UNAUTHORIZED, e.message!!)

    @ExceptionHandler(HikeForbiddenException::class)
    fun forbidden(e: HikeForbiddenException) = error(HttpStatus.FORBIDDEN, e.message!!)

    @ExceptionHandler(HikeNotFoundException::class, TrailNotFoundException::class)
    fun notFound(e: RuntimeException) = error(HttpStatus.NOT_FOUND, e.message!!)

    @ExceptionHandler(HikeConflictException::class)
    fun conflict(e: HikeConflictException) = error(HttpStatus.CONFLICT, e.message!!)

    @ExceptionHandler(SignUpRejectedException::class)
    fun signUpRejected(e: SignUpRejectedException): ResponseEntity<ApiError> {
        val status = when (e.reason) {
            SignUpRejection.HIKE_NOT_FOUND, SignUpRejection.SIGN_UP_NOT_FOUND -> HttpStatus.NOT_FOUND
            SignUpRejection.HIKER_REQUIRED, SignUpRejection.INACTIVE_MEMBERSHIP,
            SignUpRejection.OWN_HIKE, SignUpRejection.NOT_ELIGIBLE -> HttpStatus.FORBIDDEN
            SignUpRejection.REGISTRATION_CLOSED, SignUpRejection.DEADLINE_PASSED,
            SignUpRejection.ALREADY_REGISTERED, SignUpRejection.ALREADY_CANCELLED,
            SignUpRejection.CANCELLATION_CLOSED -> HttpStatus.CONFLICT
        }
        return error(status, e.reason.message)
    }

    @ExceptionHandler(HikeRejectedException::class)
    fun rejected(e: HikeRejectedException) = error(HttpStatus.UNPROCESSABLE_ENTITY, e.message!!)

    private fun error(status: HttpStatus, message: String, fields: Map<String, String> = emptyMap()) =
        ResponseEntity.status(status).body(ApiError(status.value(), status.reasonPhrase, message, fields))
}
