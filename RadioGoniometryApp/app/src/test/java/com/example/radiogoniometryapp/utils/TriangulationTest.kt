package com.example.radiogoniometryapp.utils

import com.example.radiogoniometryapp.model.Measurement
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for [Triangulation].
 *
 * The test measurements below are the same used by the in-app test button, allowing results to be
 * verified visually on the map as well
 *
 * LOB 1: (41.166054, -8.642372), azimuth 340º
 * LOB 2: (41.182228, -8.657275), azimuth 90º
 * LOB 3: (41.185351, -8.634294), azimuth 210º
 */
class TriangulationTest {

    // =============================================================================================
    // TEST DATA — Same as the in-app test button
    // =============================================================================================

    private val now = System.currentTimeMillis()

    private val lob1 = Measurement(
        lat = 41.166054,
        lon = -8.642372,
        azimuth = 340f,
        colorIndex = 0,
        timestamp = now
    )

    private val lob2 = Measurement(
        lat = 41.182228,
        lon = -8.657275,
        azimuth = 90f,
        colorIndex = 1,
        timestamp = now + 1
    )

    private val lob3 = Measurement(
        lat = 41.185351,
        lon = -8.634294,
        azimuth = 210f,
        colorIndex = 2,
        timestamp = now + 2
    )

    // Tolerance in degrees (-11 m at this latitude
    private val DELTA = 0.0001

    // calculateIntersection — normal path ==============================================
    @Test
    fun `intersection between LOB1 and LOB2 returns expected coordinates`() {
        val result = Triangulation.calculateIntersection(listOf(lob1, lob2))

        assertNotNull("LOB1 x LOB2 should produce a valid intersection", result)
        assertEquals("Latitude", 41.1822, result!!.first, DELTA)
        assertEquals("Longitude", -8.6502, result.second, DELTA)
    }
    @Test
    fun `intersection between LOB1 and LOB3 return expected coordinates`() {
        val result = Triangulation.calculateIntersection(listOf(lob1, lob3))

        assertNotNull("LOB1 x LOB3 should produce a valid intersection", result)
        assertEquals("Latitude", 41.1714, result!!.first, DELTA)
        assertEquals("Longitude", -8.6450, result.second, DELTA)
    }
    @Test
    fun `intersection between LOB2 and LOB3 return expected coordinates`() {
        val result = Triangulation.calculateIntersection(listOf(lob2, lob3))

        assertNotNull("LOB1 x LOB3 should produce a valid intersection", result)
        assertEquals("Latitude", 41.1822, result!!.first, DELTA)
        assertEquals("Longitude", -8.6367, result.second, DELTA)
    }
    // calculateIntersection — edge cases ===============================================
    @Test
    fun `intersection with fewer than 2 measurements returns null`() {
        assertNull(Triangulation.calculateIntersection(emptyList()))
        assertNull(Triangulation.calculateIntersection(listOf(lob1)))
    }
    @Test
    fun `intersection between parallel LOBs returns null`() {
        // Both LOBs point east (90º) — lines never converge
        val parallel1 = lob1.copy(azimuth = 90f)
        val parallel2 = lob2.copy(azimuth = 90f)

        val result = Triangulation.calculateIntersection(listOf(parallel1, parallel2))

        assertNull("Parallel LOBs should not produce an intersection", result)
    }
    @Test
    fun `intersection at the same position returns null`() {
        // Two LOBs at the exact coordinates
        val samePosLob = lob1.copy(azimuth = 90f)

        val result = Triangulation.calculateIntersection(listOf(lob1, samePosLob))

        assertNull("Same position LOBs should not produce an intersection", result)
    }
    // calculateAllIntersections ========================================================
    @Test
    fun `three LOBs produce three intersections`() {
        val result = Triangulation.calculateAllIntersections(listOf(lob1, lob2, lob3))

        assertEquals("Three LOBs should produce three pairwise intersections", 3, result.intersections.size)
    }
    @Test
    fun `fewer than 2 measurements return empty result`() {
        val resultEmpty = Triangulation.calculateAllIntersections(emptyList())
        val resultOne = Triangulation.calculateAllIntersections(listOf(lob1))

        assertTrue(resultEmpty.intersections.isEmpty())
        assertNull(resultEmpty.estimatedCenter)
        assertEquals(0.0, resultEmpty.confidence, 0.0)

        assertTrue(resultOne.intersections.isEmpty())
        assertNull(resultOne.estimatedCenter)
        assertEquals(0.0, resultOne.confidence, 0.0)
    }
    @Test
    fun `three valid LOBs produce a non-null estimated center`() {
        val result = Triangulation.calculateAllIntersections(listOf(lob1, lob2, lob3))

        assertNotNull("Estimated center should not be null with three valid LOBs", result.estimatedCenter)
    }
    @Test
    fun `estimated center is within plausible range of intersection cluster`() {
        val result = Triangulation.calculateAllIntersections(listOf(lob1, lob2, lob3))
        val center = result.estimatedCenter!!

        // The center should be in the general area of Porto (rough bounding box)
        assertTrue("Center latitude out of expected range", center.latitude in 41.15..41.20)
        assertTrue("Center longitude out of expected range", center.longitude in -8.70..-8.42)
    }
    // calculateWeightedCenter ==========================================================
    @Test
    fun `weighted center of empty list returns null`() {
        val result = Triangulation.calculateWeightedCenter(emptyList())

        assertNull(result)
    }
    // confidence
    @Test
    fun `confidence is between 0 and 100`() {
        val result = Triangulation.calculateAllIntersections(listOf(lob1, lob2, lob3))

        assertTrue("Confidence should be >= 0", result.confidence >= 0.0)
        assertTrue("Confidence should be <= 100", result.confidence <= 100.0)
    }
    @Test
    fun `confidence is 0 with fewer than 2 measurements`() {
        val result = Triangulation.calculateAllIntersections(listOf(lob1))

        assertEquals(0.0, result.confidence, 0.0)
    }
}