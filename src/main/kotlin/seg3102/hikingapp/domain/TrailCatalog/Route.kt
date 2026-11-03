package seg3102.hikingapp.domain.TrailCatalog

/**
 * Value object: the ordered points of a trail (1..* RoutePoint).
 * D1 assumption 10: the starting point of a trail is the first point of its route.
 */
data class Route(val points: List<RoutePoint>) {
    init {
        require(points.isNotEmpty()) { "a route needs at least one point" }
    }

    fun startingPoint(): RoutePoint = points.first()
}
