package seg3102.hikingapp.domain.WeatherForecasting

import java.time.LocalDate

/** Raised by a WeatherService implementation when the external service cannot provide a forecast. */
class WeatherUnavailableException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * Port towards the external weather service. Stubbed in the test sources until deliverable 3.
 * Implementations signal an unavailable forecast by throwing; the facade turns that into "no warning".
 */
interface WeatherService {
    fun forecastFor(location: ForecastLocation, date: LocalDate): WeatherForecast
}
