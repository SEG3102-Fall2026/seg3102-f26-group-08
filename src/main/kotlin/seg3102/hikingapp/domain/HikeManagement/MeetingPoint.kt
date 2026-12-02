package seg3102.hikingapp.domain.HikeManagement

/**
 * Value object of the Hike aggregate (bonus: hiking map). Where the group meets before the hike.
 * Hike Management keeps its own coordinates instead of reusing TrailCatalog.RoutePoint, so the two
 * sub-domains stay independent; the map provider is never referenced here.
 */
data class MeetingPoint(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0) { "latitude must be between -90 and 90: $latitude" }
        require(longitude in -180.0..180.0) { "longitude must be between -180 and 180: $longitude" }
    }

    companion object {
        /** Null when the coordinates are out of range, so the facade can reject the command instead of throwing. */
        fun of(latitude: Double, longitude: Double): MeetingPoint? =
            runCatching { MeetingPoint(latitude, longitude) }.getOrNull()
    }
}
