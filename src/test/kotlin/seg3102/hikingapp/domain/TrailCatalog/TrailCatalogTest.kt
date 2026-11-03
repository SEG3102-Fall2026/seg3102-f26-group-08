package seg3102.hikingapp.domain.TrailCatalog

import org.junit.jupiter.api.Test
import seg3102.hikingapp.application.dtos.queries.SkillLevel
import seg3102.hikingapp.stubs.InMemoryTrailRepository
import seg3102.hikingapp.stubs.StubTrailFactory
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrailCatalogTest {
    private val start = RoutePoint(45.4215, -75.6972)
    private val route = Route(listOf(start, RoutePoint(45.43, -75.70)))

    private fun trail(permitted: Boolean = true, season: OpenSeason = OpenSeason.YEAR_ROUND) =
        Trail(UUID.randomUUID(), "Pine Trail", permitted, SkillLevel.BEGINNER, season, route)

    @Test
    fun `starting point is the first point of the route`() {
        assertEquals(start, trail().startingPoint())
    }

    @Test
    fun `a route needs at least one point and coordinates must be valid`() {
        assertFailsWith<IllegalArgumentException> { Route(emptyList()) }
        assertFailsWith<IllegalArgumentException> { RoutePoint(91.0, 0.0) }
        assertFailsWith<IllegalArgumentException> { RoutePoint(0.0, 181.0) }
    }

    @Test
    fun `summer season runs from May 1 to October 31`() {
        assertFalse(OpenSeason.SUMMER_ONLY.isOpenOn(LocalDate.parse("2026-04-30")))
        assertTrue(OpenSeason.SUMMER_ONLY.isOpenOn(LocalDate.parse("2026-05-01")))
        assertTrue(OpenSeason.SUMMER_ONLY.isOpenOn(LocalDate.parse("2026-10-31")))
        assertFalse(OpenSeason.SUMMER_ONLY.isOpenOn(LocalDate.parse("2026-11-01")))
    }

    @Test
    fun `winter season runs from November 1 to April 30`() {
        assertTrue(OpenSeason.WINTER_ONLY.isOpenOn(LocalDate.parse("2026-11-01")))
        assertTrue(OpenSeason.WINTER_ONLY.isOpenOn(LocalDate.parse("2027-04-30")))
        assertFalse(OpenSeason.WINTER_ONLY.isOpenOn(LocalDate.parse("2027-05-01")))
        assertFalse(OpenSeason.WINTER_ONLY.isOpenOn(LocalDate.parse("2026-10-31")))
    }

    @Test
    fun `year round is always open`() {
        assertTrue(OpenSeason.YEAR_ROUND.isOpenOn(LocalDate.parse("2026-01-15")))
        assertTrue(OpenSeason.YEAR_ROUND.isOpenOn(LocalDate.parse("2026-07-15")))
    }

    @Test
    fun `a hike is allowed only when hiking is permitted and the trail is in season`() {
        val summer = LocalDate.parse("2026-07-01")
        assertTrue(trail(true, OpenSeason.SUMMER_ONLY).allowsHikeOn(summer))
        assertFalse(trail(true, OpenSeason.WINTER_ONLY).allowsHikeOn(summer))
        assertFalse(trail(false, OpenSeason.YEAR_ROUND).allowsHikeOn(summer))
    }

    @Test
    fun `facade imports trails through the factory and repository and lists permitted ones`() {
        val facade = TrailCatalogFacade(InMemoryTrailRepository(), StubTrailFactory())
        val permittedId = facade.importTrail("Pine Trail", true, SkillLevel.BEGINNER, OpenSeason.YEAR_ROUND, route)
        val closedId = facade.importTrail("Closed Trail", false, SkillLevel.EXPERT, OpenSeason.SUMMER_ONLY, route)

        assertEquals("Pine Trail", assertNotNull(facade.findTrail(permittedId)).name)
        assertEquals("Closed Trail", assertNotNull(facade.findTrail(closedId)).name)
        assertEquals(listOf(permittedId), facade.permittedTrails().map { it.id })
        assertNull(facade.findTrail(UUID.randomUUID()))
    }
}
