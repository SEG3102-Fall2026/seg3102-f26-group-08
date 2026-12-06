package seg3102.hikingapp.infrastructure.external

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import seg3102.hikingapp.domain.WeatherForecasting.ForecastLocation
import seg3102.hikingapp.domain.WeatherForecasting.PrecipitationType
import seg3102.hikingapp.domain.WeatherForecasting.WeatherForecastingFacade
import seg3102.hikingapp.domain.WeatherForecasting.WeatherUnavailableException
import java.net.InetSocketAddress
import java.time.Duration
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Runs the adapter against a local fake Open-Meteo server. */
class OpenMeteoWeatherServiceTest {
    private val date = LocalDate.parse("2026-12-06")
    private val location = ForecastLocation(45.4664, -75.8098)
    private var server: HttpServer? = null
    private var lastQuery: String? = null

    @AfterEach
    fun stop() { server?.stop(0) }

    private fun serve(status: Int = 200, delayMs: Long = 0, body: String): String {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/v1/forecast") { exchange ->
            lastQuery = exchange.requestURI.rawQuery
            Thread.sleep(delayMs)
            val bytes = body.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        s.start()
        server = s
        return "http://127.0.0.1:${s.address.port}/v1/forecast"
    }

    private fun daily(rain: String, showers: String, snow: String) =
        """{"daily":{"time":["$date"],"rain_sum":[$rain],"showers_sum":[$showers],"snowfall_sum":[$snow]}}"""

    private fun service(url: String, timeoutMs: Long = 2000) =
        OpenMeteoWeatherService(url, Duration.ofMillis(timeoutMs), Duration.ofMillis(timeoutMs))

    @Test
    fun `snowfall gives snow, even with rain`() {
        val url = serve(body = daily("1.5", "0.0", "0.4"))
        assertEquals(PrecipitationType.SNOW, service(url).forecastFor(location, date).precipitation)
        val query = lastQuery.orEmpty()
        assertTrue("daily=rain_sum" in query && "start_date=$date" in query && "latitude=45.4664" in query, query)
    }

    @Test
    fun `rain or showers give rain`() {
        val url = serve(body = daily("0.0", "2.0", "0.0"))
        assertEquals(PrecipitationType.RAIN, service(url).forecastFor(location, date).precipitation)
    }

    @Test
    fun `no precipitation gives none`() {
        val url = serve(body = daily("0.0", "0.0", "0.0"))
        assertEquals(PrecipitationType.NONE, service(url).forecastFor(location, date).precipitation)
    }

    @Test
    fun `http error, bad json, missing values and timeouts are unavailable`() {
        assertFailsWith<WeatherUnavailableException> { service(serve(status = 500, body = "{}")).forecastFor(location, date) }
        stop()
        assertFailsWith<WeatherUnavailableException> { service(serve(body = "not json")).forecastFor(location, date) }
        stop()
        assertFailsWith<WeatherUnavailableException> { service(serve(body = daily("null", "null", "null"))).forecastFor(location, date) }
        stop()
        assertFailsWith<WeatherUnavailableException> {
            service(serve(delayMs = 1500, body = daily("0", "0", "0")), timeoutMs = 300).forecastFor(location, date)
        }
    }

    @Test
    fun `an unreachable address means no warning through the facade`() {
        val facade = WeatherForecastingFacade(service("http://127.0.0.1:1/v1/forecast", 500))
        assertNull(facade.warningFor(location, date))
    }
}
