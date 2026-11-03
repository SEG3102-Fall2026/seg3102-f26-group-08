package seg3102.hikingapp.domain.WeatherForecasting

import org.junit.jupiter.api.Test
import seg3102.hikingapp.stubs.StubWeatherService
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WeatherForecastingFacadeTest {
    private val location = ForecastLocation(45.4215, -75.6972)
    private val date = LocalDate.parse("2026-11-05")
    private val service = StubWeatherService()
    private val facade = WeatherForecastingFacade(service)

    @Test
    fun `rain gives a rain warning`() {
        service.forecast = WeatherForecast(date, location, PrecipitationType.RAIN)
        val warning = assertNotNull(facade.warningFor(location, date))
        assertEquals(PrecipitationType.RAIN, warning.type)
        assertEquals(listOf(location to date), service.requests)
    }

    @Test
    fun `snow gives a snow warning`() {
        service.forecast = WeatherForecast(date, location, PrecipitationType.SNOW)
        assertEquals(PrecipitationType.SNOW, assertNotNull(facade.warningFor(location, date)).type)
    }

    @Test
    fun `no precipitation gives no warning`() {
        service.forecast = WeatherForecast(date, location, PrecipitationType.NONE)
        assertNull(facade.warningFor(location, date))
    }

    @Test
    fun `an unavailable forecast gives no warning and does not fail`() {
        assertNull(facade.warningFor(location, date))
        service.failure = RuntimeException("timeout")
        assertNull(facade.warningFor(location, date))
        assertEquals(2, service.requests.size)
    }

    @Test
    fun `a warning cannot be created without rain or snow and coordinates are validated`() {
        assertFailsWith<IllegalArgumentException> { WeatherWarning(PrecipitationType.NONE, "none") }
        assertFailsWith<IllegalArgumentException> { ForecastLocation(100.0, 0.0) }
    }
}
