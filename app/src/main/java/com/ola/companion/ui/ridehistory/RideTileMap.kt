package com.ola.companion.ui.ridehistory

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.disk.DiskCache
import coil.request.ImageRequest
import coil.size.Size
import com.ola.companion.BuildConfig
import com.ola.companion.data.model.ScooterPosition
import okhttp3.OkHttpClient
import java.io.File
import kotlin.math.roundToInt

@Composable
internal fun RideTileMap(position: ScooterPosition, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tileLoader = remember(context) { rideTileLoader(context.applicationContext) }
    val point = remember(position.latitude, position.longitude) {
        MapPoint.project(position.latitude, position.longitude)
    }
    var viewport by remember(point) { mutableStateOf(RideMapViewport(point)) }
    var mapSize by remember { mutableStateOf(IntSize.Zero) }
    var tileAttempt by remember { mutableIntStateOf(0) }
    val tileLoads = remember(tileAttempt) { mutableStateMapOf<Triple<Int, Int, Int>, Boolean>() }
    val tileSize = with(LocalDensity.current) { 192.dp.toPx().toDouble() }
    val tiles = remember(viewport, mapSize, tileSize) {
        viewport.visibleTiles(mapSize.width, mapSize.height, tileSize)
    }
    val centerTile = tiles.firstOrNull { tile ->
        mapSize.width / 2.0 >= tile.left && mapSize.width / 2.0 < tile.left + tile.size &&
            mapSize.height / 2.0 >= tile.top && mapSize.height / 2.0 < tile.top + tile.size
    }
    val centerTileReady = centerTile?.let { tileLoads[it.renderKey] }
    val colors = MaterialTheme.colorScheme

    Box(
        modifier
            .height(248.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceContainerHighest),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { mapSize = it }
                .semantics { contentDescription = "Interactive scooter location map" }
                .pointerInput(tileSize) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        viewport = viewport.transform(
                            panX = pan.x.toDouble(), panY = pan.y.toDouble(), zoomFactor = zoom.toDouble(),
                            anchorX = centroid.x - size.width / 2.0, anchorY = centroid.y - size.height / 2.0,
                            baseTileSize = tileSize,
                        )
                    }
                },
        ) {
            key(tileAttempt) {
                RideMapTiles(tiles, tileLoader) { tile, loaded ->
                    if (loaded == null) tileLoads.remove(tile.renderKey)
                    else tileLoads[tile.renderKey] = loaded
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                val (x, y) = viewport.pixelOffset(point, tileSize)
                val marker = Offset(center.x + x.toFloat(), center.y + y.toFloat())
                drawCircle(colors.onPrimary, radius = 11.dp.toPx(), center = marker)
                drawCircle(colors.primary, radius = 8.dp.toPx(), center = marker)
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            shadowElevation = 2.dp,
        ) {
            Column {
                IconButton(onClick = { viewport = RideMapViewport(point, viewport.zoom) }) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Center on scooter")
                }
                IconButton(
                    enabled = viewport.zoom < MAX_RIDE_MAP_ZOOM,
                    onClick = { viewport = viewport.copy(zoom = (viewport.zoom + 1).coerceAtMost(MAX_RIDE_MAP_ZOOM)) },
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in")
                }
                IconButton(
                    enabled = viewport.zoom > MIN_RIDE_MAP_ZOOM,
                    onClick = { viewport = viewport.copy(zoom = (viewport.zoom - 1).coerceAtLeast(MIN_RIDE_MAP_ZOOM)) },
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out")
                }
            }
        }

        if (centerTileReady == false) {
            Surface(Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 34.dp), shape = RoundedCornerShape(14.dp)) {
                TextButton(onClick = { tileAttempt++ }) { Text("Retry map tiles") }
            }
        }

        Surface(Modifier.align(Alignment.BottomEnd), shape = RoundedCornerShape(topStart = 8.dp)) {
            Text(
                "© OpenStreetMap contributors",
                modifier = Modifier
                    .clickable { launchRideMapLink(context, Uri.parse("https://www.openstreetmap.org/copyright")) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
private fun RideMapTiles(
    tiles: List<MapTile>,
    imageLoader: ImageLoader,
    onTileLoad: (tile: MapTile, loaded: Boolean?) -> Unit,
) {
    val context = LocalContext.current
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            tiles.forEach { tile ->
                key(tile.renderKey) {
                    DisposableEffect(Unit) { onDispose { onTileLoad(tile, null) } }
                    val request = remember(tile.zoom, tile.x, tile.y) {
                        ImageRequest.Builder(context)
                            .data("${BuildConfig.RIDE_MAP_TILE_BASE_URL}/${tile.zoom}/${tile.x}/${tile.y}.png")
                            .size(Size.ORIGINAL)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        imageLoader = imageLoader,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        onSuccess = { onTileLoad(tile, true) },
                        onError = { onTileLoad(tile, false) },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val placeables = measurables.mapIndexed { index, measurable ->
            val tile = tiles[index]
            val width = (tile.left + tile.size).roundToInt() - tile.left.roundToInt()
            val height = (tile.top + tile.size).roundToInt() - tile.top.roundToInt()
            measurable.measure(Constraints.fixed(width, height))
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                val tile = tiles[index]
                placeable.place(tile.left.roundToInt(), tile.top.roundToInt())
            }
        }
    }
}

private val MapTile.renderKey get() = Triple(zoom, column, y)

@Volatile private var mapImageLoader: ImageLoader? = null

private fun rideTileLoader(context: Context): ImageLoader = mapImageLoader ?: synchronized(RideMapImageLoaderLock) {
    mapImageLoader ?: ImageLoader.Builder(context)
        // Use the tile service's HTTP expiry and validation headers with a dedicated on-device cache.
        .memoryCache(null)
        .respectCacheHeaders(true)
        .diskCache { DiskCache.Builder().directory(File(context.cacheDir, "ride-map-tiles")).maxSizeBytes(16L * 1024 * 1024).build() }
        .okHttpClient {
            OkHttpClient.Builder()
                .followRedirects(false)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "CompanionRides/${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})")
                        .build()
                    chain.proceed(request)
                }
                .build()
        }
        .build()
        .also { mapImageLoader = it }
}

private object RideMapImageLoaderLock
