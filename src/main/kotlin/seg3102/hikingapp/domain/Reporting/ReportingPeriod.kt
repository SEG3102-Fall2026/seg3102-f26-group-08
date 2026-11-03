package seg3102.hikingapp.domain.Reporting

import java.time.LocalDate

/** Value object: inclusive reporting period (D1 assumption 17). */
data class ReportingPeriod(val startDate: LocalDate, val endDate: LocalDate) {
    init {
        require(!endDate.isBefore(startDate)) { "the end date must not be before the start date" }
    }

    fun contains(date: LocalDate): Boolean = !date.isBefore(startDate) && !date.isAfter(endDate)
}
