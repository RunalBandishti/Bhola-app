package com.ola.companion.ui.ridehistory

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

internal const val MIN_RIDE_MAP_ZOOM = 2.0
internal const val MAX_RIDE_MAP_ZOOM = 19.0

internal data class MapPoint(val x: Double, val y: Double) {
    companion object {
        fun project(latitude: Double, longitude: Double): MapPoint {
            // Web Mercator ends at the latitude where the projected world forms a square.
            val radians = Math.toRadians(latitude.coerceIn(-85.05112878, 85.05112878))
            val x = (longitude + 180) / 360
            val y = (1 - ln(tan(PI / 4 + radians / 2)) / PI) / 2
            return MapPoint(x.mod(1.0), y.coerceIn(0.0, 1.0))
        }
    }
}

internal data class MapTile(
    val zoom: Int,
    val x: Int,
    val y: Int,
    val column: Int,
    val left: Double,
    val top: Double,
    val size: Double,
)

internal data class RideMapViewport(val center: MapPoint, val zoom: Double = 16.0) {
    private fun worldSize(baseTileSize: Double) = baseTileSize * 2.0.pow(zoom)

    fun transform(
        panX: Double,
        panY: Double,
        zoomFactor: Double,
        anchorX: Double,
        anchorY: Double,
        baseTileSize: Double,
    ): RideMapViewport {
        val nextZoom = (zoom + ln(zoomFactor) / ln(2.0)).coerceIn(MIN_RIDE_MAP_ZOOM, MAX_RIDE_MAP_ZOOM)
        val oldSize = worldSize(baseTileSize)
        val nextSize = baseTileSize * 2.0.pow(nextZoom)
        val x = center.x + anchorX / oldSize - (anchorX + panX) / nextSize
        val y = center.y + anchorY / oldSize - (anchorY + panY) / nextSize
        return RideMapViewport(MapPoint(x.mod(1.0), y.coerceIn(0.0, 1.0)), nextZoom)
    }

    fun pixelOffset(point: MapPoint, baseTileSize: Double): Pair<Double, Double> {
        val size = worldSize(baseTileSize)
        val nearestWrappedX = (point.x - center.x + 0.5).mod(1.0) - 0.5
        return nearestWrappedX * size to (point.y - center.y) * size
    }

    fun visibleTiles(width: Int, height: Int, baseTileSize: Double): List<MapTile> {
        if (width == 0 || height == 0) return emptyList()

        val tileZoom = floor(zoom).toInt()
        val tilesPerSide = 1 shl tileZoom
        val worldSize = worldSize(baseTileSize)
        val tileSize = worldSize / tilesPerSide
        val leftEdge = center.x * worldSize - width / 2.0
        val topEdge = center.y * worldSize - height / 2.0
        val firstColumn = floor(leftEdge / tileSize).toInt()
        val endColumn = ceil((leftEdge + width) / tileSize).toInt()
        val firstRow = floor(topEdge / tileSize).toInt().coerceAtLeast(0)
        val endRow = ceil((topEdge + height) / tileSize).toInt().coerceAtMost(tilesPerSide)

        return buildList {
            for (row in firstRow until endRow) {
                for (column in firstColumn until endColumn) {
                    add(MapTile(
                        zoom = tileZoom,
                        x = Math.floorMod(column, tilesPerSide),
                        y = row,
                        column = column,
                        left = column * tileSize - leftEdge,
                        top = row * tileSize - topEdge,
                        size = tileSize,
                    ))
                }
            }
        }
    }
}
