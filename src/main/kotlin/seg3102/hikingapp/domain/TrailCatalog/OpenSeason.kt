package seg3102.hikingapp.domain.TrailCatalog

import java.time.LocalDate

/** Enumeration of the seasons in which a trail is open. D1 assumption 9: summer is May 1 to Oct 31, winter is Nov 1 to Apr 30. */
enum class OpenSeason {
    YEAR_ROUND,
    SUMMER_ONLY,
    WINTER_ONLY;

    fun isOpenOn(date: LocalDate): Boolean {
        val summer = date.monthValue in 5..10
        return when (this) {
            YEAR_ROUND -> true
            SUMMER_ONLY -> summer
            WINTER_ONLY -> !summer
        }
    }
}
