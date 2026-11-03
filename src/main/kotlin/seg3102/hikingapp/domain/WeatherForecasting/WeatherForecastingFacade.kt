package seg3102.hikingapp.domain.WeatherForecasting

import java.time.LocalDate
import java.util.logging.Level
import java.util.logging.Logger

/** Facade of the Weather Forecasting sub-domain, used by Send Hike Reminder. */
class WeatherForecastingFacade(private val weatherService: WeatherService) {
    private val logger: Logger = Logger.getLogger(WeatherForecastingFacade::class.java.name)

    /**
     * Returns null when the forecast is unavailable or shows no rain or snow.
     * A failure is logged and never propagated: the reminder continues without a warning (D1 use case 11).
     */
    fun warningFor(location: ForecastLocation, date: LocalDate): WeatherWarning? =
        try {
            weatherService.forecastFor(location, date).warning()
        } catch (e: Exception) {
            logger.log(Level.WARNING, "Weather forecast unavailable for $date at $location", e)
            null
        }
}
