package seg3102.hikingapp.domain.SignUpandWaitlistManagement

data class WaitlistPosition(
    val position: Int
) {
    init {
        require(position > 0) {
            "Waitlist position must be greater than zero."
        }
    }
}