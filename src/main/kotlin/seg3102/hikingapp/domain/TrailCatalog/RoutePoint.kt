package seg3102.hikingapp.domain.TrailCatalog

/** Value object: one GPS coordinate of a trail route. */
data class RoutePoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude must be between -90 and 90: $latitude" }
        require(longitude in -180.0..180.0) { "longitude must be between -180 and 180: $longitude" }
    }
}
