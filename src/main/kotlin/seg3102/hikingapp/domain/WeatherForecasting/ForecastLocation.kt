package seg3102.hikingapp.domain.WeatherForecasting

/** Value object: where the forecast is requested (the trail's starting point). */
data class ForecastLocation(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude must be between -90 and 90: $latitude" }
        require(longitude in -180.0..180.0) { "longitude must be between -180 and 180: $longitude" }
    }
}
