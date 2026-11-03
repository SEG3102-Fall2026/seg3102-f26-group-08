package seg3102.hikingapp.domain.WeatherForecasting

/** Value object added to a hike reminder when rain or snow is predicted. */
data class WeatherWarning(val type: PrecipitationType, val message: String) {
    init {
        require(type != PrecipitationType.NONE) { "there is no warning without rain or snow" }
    }
}
