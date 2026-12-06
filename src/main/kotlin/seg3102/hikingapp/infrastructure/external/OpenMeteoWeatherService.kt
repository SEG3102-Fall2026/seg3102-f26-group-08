package seg3102.hikingapp.infrastructure.external

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.web.client.RestClient
import seg3102.hikingapp.domain.WeatherForecasting.ForecastLocation
import seg3102.hikingapp.domain.WeatherForecasting.PrecipitationType
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecast
import seg3102.hikingapp.domain.WeatherForecasting.WeatherService
import seg3102.hikingapp.domain.WeatherForecasting.WeatherUnavailableException
import java.time.Duration
import java.time.LocalDate

/**
 * WeatherService adapter for Open-Meteo (no API key). It asks for the daily rain, showers and snowfall
 * totals of one date at one location. Snow wins over rain; no precipitation means no warning.
 *
 * Any failure (bad URL, timeout, HTTP error, unexpected JSON, date outside the forecast range) is thrown as
 * WeatherUnavailableException. WeatherForecastingFacade turns that into "no warning", so the reminder is still sent.
 */
class OpenMeteoWeatherService(
    private val baseUrl: String,
    connectTimeout: Duration,
    readTimeout: Duration
) : WeatherService {

    private val client: RestClient = RestClient.builder()
        .requestFactory(SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(connectTimeout)
            setReadTimeout(readTimeout)
        })
        .build()

    override fun forecastFor(location: ForecastLocation, date: LocalDate): WeatherForecast {
        try {
            val body = client.get()
                .uri(baseUrl) {
                    it.queryParam("latitude", location.latitude)
                        .queryParam("longitude", location.longitude)
                        .queryParam("daily", "rain_sum,showers_sum,snowfall_sum")
                        .queryParam("timezone", "America/Toronto")
                        .queryParam("start_date", date.toString())
                        .queryParam("end_date", date.toString())
                        .build()
                }
                .retrieve()
                .body(JsonNode::class.java)
                ?: throw WeatherUnavailableException("Open-Meteo returned an empty response")
            return WeatherForecast(date, location, precipitationOn(body, date))
        } catch (e: WeatherUnavailableException) {
            throw e
        } catch (e: Exception) {
            throw WeatherUnavailableException("Open-Meteo forecast failed for $date at $location: ${e.message}", e)
        }
    }

    private fun precipitationOn(body: JsonNode, date: LocalDate): PrecipitationType {
        val daily = body.path("daily")
        val index = daily.path("time").indexOfFirst { it.asText() == date.toString() }
        if (index < 0) throw WeatherUnavailableException("Open-Meteo has no daily forecast for $date")
        fun amount(field: String): Double? = daily.path(field).path(index).takeIf { it.isNumber }?.asDouble()
        val rain = amount("rain_sum")
        val showers = amount("showers_sum")
        val snow = amount("snowfall_sum")
        if (rain == null && showers == null && snow == null) {
            throw WeatherUnavailableException("Open-Meteo returned no precipitation values for $date")
        }
        return when {
            (snow ?: 0.0) > 0.0 -> PrecipitationType.SNOW
            (rain ?: 0.0) + (showers ?: 0.0) > 0.0 -> PrecipitationType.RAIN
            else -> PrecipitationType.NONE
        }
    }
}
