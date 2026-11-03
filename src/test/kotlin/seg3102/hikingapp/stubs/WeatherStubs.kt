package seg3102.hikingapp.stubs

import seg3102.hikingapp.domain.WeatherForecasting.ForecastLocation
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecast
import seg3102.hikingapp.domain.WeatherForecasting.WeatherService
import seg3102.hikingapp.domain.WeatherForecasting.WeatherUnavailableException
import java.time.LocalDate

/** Returns [forecast], or throws [failure] (or WeatherUnavailableException when there is neither). */
class StubWeatherService : WeatherService {
    var forecast: WeatherForecast? = null
    var failure: Exception? = null
    val requests: MutableList<Pair<ForecastLocation, LocalDate>> = mutableListOf()

    override fun forecastFor(location: ForecastLocation, date: LocalDate): WeatherForecast {
        requests.add(location to date)
        val error = failure
        if (error != null) throw error
        return forecast ?: throw WeatherUnavailableException("no forecast available")
    }
}
