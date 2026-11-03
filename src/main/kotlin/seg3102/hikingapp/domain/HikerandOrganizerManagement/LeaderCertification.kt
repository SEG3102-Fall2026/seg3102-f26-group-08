package seg3102.hikingapp.domain.HikerandOrganizerManagement

import java.time.LocalDate

/** Value object inside the Hiker aggregate. */
data class LeaderCertification(
    val certificateNumber: String,
    val issueDate: LocalDate,
    val expiryDate: LocalDate
) {
    /** Non-blank number and expiry not before issue. */
    fun isWellFormed(): Boolean = certificateNumber.isNotBlank() && !expiryDate.isBefore(issueDate)

    /** D1 assumption 20: issue date <= date <= expiry date. Used by Create Hike. */
    fun isValidOn(date: LocalDate): Boolean = !date.isBefore(issueDate) && !date.isAfter(expiryDate)

    companion object {
        /**
         * Used by the application layer (diagram 5.4, level 1). It does not validate: a malformed
         * certification must reach HikerFacade, which rejects it through isWellFormed().
         */
        fun create(certificateNumber: String, issueDate: LocalDate, expiryDate: LocalDate): LeaderCertification =
            LeaderCertification(certificateNumber, issueDate, expiryDate)
    }
}
