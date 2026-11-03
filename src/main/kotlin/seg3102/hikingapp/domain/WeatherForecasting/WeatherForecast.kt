package seg3102.hikingapp.domain.WeatherForecasting

import java.time.LocalDate

/** Value object: the forecast for one date and location. */
data class WeatherForecast(
    val date: LocalDate,
    val location: ForecastLocation,
    val precipitation: PrecipitationType
) {
    /** A warning for rain or snow, or null when no precipitation is forecast. */
    fun warning(): WeatherWarning? = when (precipitation) {
        PrecipitationType.NONE -> null
        PrecipitationType.RAIN -> WeatherWarning(PrecipitationType.RAIN, "Rain is forecast for $date at the trail's starting point.")
        PrecipitationType.SNOW -> WeatherWarning(PrecipitationType.SNOW, "Snow is forecast for $date at the trail's starting point.")
    }
}
