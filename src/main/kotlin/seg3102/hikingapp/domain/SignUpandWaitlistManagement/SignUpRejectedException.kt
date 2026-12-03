package seg3102.hikingapp.domain.SignUpandWaitlistManagement

enum class SignUpRejection(val message: String) {
    HIKER_REQUIRED("A valid hiker account is required to sign up."),
    INACTIVE_MEMBERSHIP("Only active club members can sign up for hikes."),
    HIKE_NOT_FOUND("This hike is not available."),
    OWN_HIKE("You cannot take a participant place in a hike you organize."),
    REGISTRATION_CLOSED("This hike is no longer accepting registrations."),
    DEADLINE_PASSED("The registration deadline has passed."),
    NOT_ELIGIBLE("This hike is above your permitted skill range."),
    ALREADY_REGISTERED("You already have an active sign-up for this hike.")
}

class SignUpRejectedException(val reason: SignUpRejection) : RuntimeException(reason.message)
