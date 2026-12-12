package com.ola.companion.ui.ridehistory

import org.junit.Assert.assertEquals
import org.junit.Test

class RideMapViewportTest {
    @Test
    fun `requests visible xyz tiles on both sides of the antimeridian`() {
        val center = MapPoint.project(latitude = 0.0, longitude = 180.0)
        val viewport = RideMapViewport(center, zoom = 2.0)
        val tiles = viewport.visibleTiles(width = 512, height = 256, baseTileSize = 256.0)

        assertEquals(setOf(3 to 1, 0 to 1, 3 to 2, 0 to 2), tiles.map { it.x to it.y }.toSet())
        assertEquals(4, tiles.size)
    }

    @Test
    fun `keeps the geographic point under the pinch anchored as zoom changes`() {
        val center = MapPoint.project(latitude = 12.0, longitude = 77.0)
        val viewport = RideMapViewport(center, zoom = 16.0)
        val zoomed = viewport.transform(
            panX = 0.0, panY = 0.0, zoomFactor = 2.0,
            anchorX = 64.0, anchorY = -32.0, baseTileSize = 256.0,
        )
        val (x, y) = zoomed.pixelOffset(center, baseTileSize = 256.0)

        assertEquals(17.0, zoomed.zoom, 0.0)
        assertEquals(-64.0, x, 0.001)
        assertEquals(32.0, y, 0.001)
    }

    @Test
    fun `keeps a marker close to the center when it crosses the antimeridian`() {
        val center = MapPoint.project(latitude = 0.0, longitude = 179.9)
        val marker = MapPoint.project(latitude = 0.0, longitude = -179.9)
        val (x, y) = RideMapViewport(center, zoom = 2.0).pixelOffset(marker, baseTileSize = 256.0)

        assertEquals(0.569, x, 0.001)
        assertEquals(0.0, y, 0.0)
    }
}
