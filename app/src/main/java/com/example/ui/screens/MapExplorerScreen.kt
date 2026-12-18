package com.example.ui.screens

import android.location.Location
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.model.LocationStatus
import com.example.data.model.MapStyleOption
import com.example.data.model.PhotoRecord
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraAmber
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkSurface
import com.example.ui.theme.PinoraDarkTextPrimary
import com.example.ui.theme.PinoraDarkTextSecondary
import com.example.ui.theme.PinoraGreen
import com.example.ui.theme.PinoraYellow
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

private data class MapCluster(
    val photos: List<PhotoRecord>,
    val screenX: Float,
    val screenY: Float
) {
    val isCluster: Boolean get() = photos.size > 1
    val leadPhoto: PhotoRecord get() = photos.first()
}

private fun isGoogleMapsKeyConfigured(): Boolean {
    val key = BuildConfig.MAPS_API_KEY
    return key.isNotBlank() &&
        !key.equals("YOUR_MAPS_API_KEY", ignoreCase = true) &&
        !key.contains("PLACEHOLDER", ignoreCase = true)
}

@Composable
fun MapExplorerScreen(
    photos: List<PhotoRecord>,
    locationStatus: LocationStatus,
    onOpenPhoto: (Long) -> Unit,
    onOpenInExternalMaps: (Double, Double, String?) -> Unit,
    onRefreshLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locatedPhotos = remember(photos) { photos.filter { it.hasLocation } }
    var searchQuery by remember { mutableStateOf("") }
    var mapStyle by remember { mutableStateOf(MapStyleOption.DARK) }
    var selectedPhoto by remember { mutableStateOf<PhotoRecord?>(null) }
    var showKeyInfoDialog by remember { mutableStateOf(false) }

    val filteredLocated by remember(locatedPhotos, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) locatedPhotos
            else locatedPhotos.filter {
                it.displayPlace.lowercase().contains(q) ||
                    (it.city?.lowercase()?.contains(q) == true) ||
                    (it.country?.lowercase()?.contains(q) == true)
            }
        }
    }

    val currentSnapshot = (locationStatus as? LocationStatus.Locked)?.snapshot
    val initialCenter = remember(currentSnapshot, locatedPhotos) {
        when {
            currentSnapshot != null -> currentSnapshot.latitude to currentSnapshot.longitude
            locatedPhotos.isNotEmpty() -> locatedPhotos.first().latitude!! to locatedPhotos.first().longitude!!
            else -> 34.0837 to 74.7973
        }
    }

    // Nearby sorted saved photos
    val nearbyPhotos = remember(filteredLocated, currentSnapshot) {
        if (currentSnapshot == null) filteredLocated.take(10)
        else filteredLocated.sortedBy { p ->
            val out = FloatArray(1)
            Location.distanceBetween(
                currentSnapshot.latitude,
                currentSnapshot.longitude,
                p.latitude!!,
                p.longitude!!,
                out
            )
            out[0]
        }.take(10)
    }

    val hasMapsKey = remember { isGoogleMapsKeyConfigured() }

    Box(modifier = modifier.fillMaxSize().background(PinoraDarkBg)) {
        if (hasMapsKey) {
            GoogleMapsSurface(
                photos = filteredLocated,
                currentLat = currentSnapshot?.latitude,
                currentLon = currentSnapshot?.longitude,
                mapStyle = mapStyle,
                selectedPhoto = selectedPhoto,
                onSelectPhoto = { selectedPhoto = it }
            )
        } else {
            InteractiveVectorPinMap(
                photos = filteredLocated,
                currentLat = currentSnapshot?.latitude,
                currentLon = currentSnapshot?.longitude,
                initialCenterLat = initialCenter.first,
                initialCenterLon = initialCenter.second,
                mapStyle = mapStyle,
                selectedPhoto = selectedPhoto,
                onSelectPhoto = { selectedPhoto = it },
                onShowKeyInfo = { showKeyInfoDialog = true }
            )
        }

        // Top search & style bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search saved places…",
                            color = PinoraDarkTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, null, tint = PinoraYellow)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, "Clear search", tint = PinoraDarkTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PinoraDarkSurface.copy(alpha = 0.94f),
                        unfocusedContainerColor = PinoraDarkSurface.copy(alpha = 0.9f),
                        focusedBorderColor = PinoraYellow,
                        unfocusedBorderColor = PinoraDarkBorder,
                        focusedTextColor = PinoraDarkTextPrimary,
                        unfocusedTextColor = PinoraDarkTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_search_input")
                )

                Surface(
                    onClick = {
                        mapStyle = if (mapStyle == MapStyleOption.DARK) MapStyleOption.SATELLITE else MapStyleOption.DARK
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = PinoraDarkSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, if (mapStyle == MapStyleOption.SATELLITE) PinoraYellow else PinoraDarkBorder),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("map_style_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Toggle map style",
                            tint = if (mapStyle == MapStyleOption.SATELLITE) PinoraYellow else PinoraDarkTextPrimary
                        )
                    }
                }
            }

            // Discreet mode badge when using built-in pin map
            if (!hasMapsKey) {
                Surface(
                    onClick = { showKeyInfoDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    color = PinoraDarkSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, PinoraDarkBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Map, null, tint = PinoraYellow, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Offline Pin Map · Add MAPS_API_KEY for live tiles",
                            style = MaterialTheme.typography.labelSmall,
                            color = PinoraDarkTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Bottom nearby strip or selected photo preview card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    onClick = onRefreshLocation,
                    shape = CircleShape,
                    color = PinoraDarkSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, PinoraDarkBorder),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Locate me",
                            tint = if (currentSnapshot != null) PinoraYellow else PinoraDarkTextSecondary
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedPhoto != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                selectedPhoto?.let { photo ->
                    MapPhotoPreviewCard(
                        photo = photo,
                        onClose = { selectedPhoto = null },
                        onOpenDetails = { onOpenPhoto(photo.id) },
                        onOpenMaps = {
                            if (photo.latitude != null && photo.longitude != null) {
                                onOpenInExternalMaps(photo.latitude, photo.longitude, photo.displayPlace)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }

            if (selectedPhoto == null && nearbyPhotos.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(nearbyPhotos, key = { it.id }) { photo ->
                        Surface(
                            onClick = { selectedPhoto = photo },
                            shape = RoundedCornerShape(14.dp),
                            color = PinoraDarkSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, PinoraDarkBorder),
                            modifier = Modifier.width(204.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = File(photo.originalPath),
                                    contentDescription = photo.displayPlace,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = photo.displayPlace,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PinoraDarkTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = photo.formattedDate,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PinoraDarkTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (selectedPhoto == null && locatedPhotos.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PinoraDarkSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, PinoraDarkBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.LocationOn, null, tint = PinoraYellow)
                        Text(
                            text = "Capture a geotagged photo to see it pinned here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = PinoraDarkTextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showKeyInfoDialog) {
        AlertDialog(
            onDismissRequest = { showKeyInfoDialog = false },
            title = { Text("Google Maps Platform") },
            text = {
                Text(
                    "PINORA integrates Google Maps with dark & satellite styles. Add your restricted MAPS_API_KEY in the Secrets panel to enable live map tiles. In the meantime, you can pan, zoom, inspect clustered pins, and open any photo directly in the native Maps app."
                )
            },
            confirmButton = {
                TextButton(onClick = { showKeyInfoDialog = false }) {
                    Text("Got it", color = PinoraYellow)
                }
            }
        )
    }
}

@Composable
private fun GoogleMapsSurface(
    photos: List<PhotoRecord>,
    currentLat: Double?,
    currentLon: Double?,
    mapStyle: MapStyleOption,
    selectedPhoto: PhotoRecord?,
    onSelectPhoto: (PhotoRecord) -> Unit
) {
    val context = LocalContext.current
    val darkStyle = remember(context) {
        runCatching { MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark) }.getOrNull()
    }
    val startTarget = remember(photos, currentLat, currentLon) {
        when {
            photos.isNotEmpty() -> LatLng(photos.first().latitude!!, photos.first().longitude!!)
            currentLat != null && currentLon != null -> LatLng(currentLat, currentLon)
            else -> LatLng(34.0837, 74.7973)
        }
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startTarget, if (photos.isEmpty()) 4f else 11f)
    }

    LaunchedEffect(selectedPhoto) {
        if (selectedPhoto?.latitude != null && selectedPhoto.longitude != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(selectedPhoto.latitude, selectedPhoto.longitude),
                    14f
                )
            )
        }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            mapType = if (mapStyle == MapStyleOption.SATELLITE) MapType.SATELLITE else MapType.NORMAL,
            mapStyleOptions = if (mapStyle == MapStyleOption.DARK) darkStyle else null
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            myLocationButtonEnabled = false
        )
    ) {
        photos.forEach { photo ->
            val lat = photo.latitude ?: return@forEach
            val lon = photo.longitude ?: return@forEach
            val isSelected = selectedPhoto?.id == photo.id
            androidx.compose.runtime.key(photo.id) {
                val markerState = remember(photo.id, lat, lon) {
                    MarkerState(position = LatLng(lat, lon))
                }
                Marker(
                    state = markerState,
                    title = photo.displayPlace,
                    snippet = photo.formattedDate,
                    icon = BitmapDescriptorFactory.defaultMarker(
                        if (isSelected) BitmapDescriptorFactory.HUE_YELLOW else BitmapDescriptorFactory.HUE_ORANGE
                    ),
                    onClick = {
                        onSelectPhoto(photo)
                        true
                    }
                )
            }
        }
    }
}

@Composable
private fun InteractiveVectorPinMap(
    photos: List<PhotoRecord>,
    currentLat: Double?,
    currentLon: Double?,
    initialCenterLat: Double,
    initialCenterLon: Double,
    mapStyle: MapStyleOption,
    selectedPhoto: PhotoRecord?,
    onSelectPhoto: (PhotoRecord?) -> Unit,
    onShowKeyInfo: () -> Unit
) {
    var centerLat by remember(initialCenterLat) { mutableDoubleStateOf(initialCenterLat) }
    var centerLon by remember(initialCenterLon) { mutableDoubleStateOf(initialCenterLon) }
    var zoom by remember { mutableFloatStateOf(if (photos.isEmpty()) 3.5f else 10f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    fun latLonToWorld(lat: Double, lon: Double, z: Float): Pair<Double, Double> {
        val scale = 256.0 * 2.0.pow(z.toDouble())
        val clampedLat = lat.coerceIn(-85.05, 85.05)
        val x = (lon + 180.0) / 360.0 * scale
        val rad = clampedLat * PI / 180.0
        val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldToScreen(wx: Double, wy: Double, cx: Double, cy: Double): Offset {
        return Offset(
            (canvasSize.width / 2.0 + (wx - cx)).toFloat(),
            (canvasSize.height / 2.0 + (wy - cy)).toFloat()
        )
    }

    fun buildClusters(): List<MapCluster> {
        if (canvasSize.width == 0 || canvasSize.height == 0) return emptyList()
        val (cx, cy) = latLonToWorld(centerLat, centerLon, zoom)
        val thresholdPx = 68f
        val clusters = mutableListOf<MutableList<Triple<PhotoRecord, Float, Float>>>()
        photos.forEach { photo ->
            val lat = photo.latitude ?: return@forEach
            val lon = photo.longitude ?: return@forEach
            val (wx, wy) = latLonToWorld(lat, lon, zoom)
            val pt = worldToScreen(wx, wy, cx, cy)
            val existing = clusters.firstOrNull { list ->
                val lead = list.first()
                hypot((pt.x - lead.second).toDouble(), (pt.y - lead.third).toDouble()) < thresholdPx
            }
            if (existing != null) existing.add(Triple(photo, pt.x, pt.y))
            else clusters.add(mutableListOf(Triple(photo, pt.x, pt.y)))
        }
        return clusters.map { list ->
            MapCluster(
                photos = list.map { it.first },
                screenX = list.map { it.second }.average().toFloat(),
                screenY = list.map { it.third }.average().toFloat()
            )
        }
    }

    val clusters = remember(photos, centerLat, centerLon, zoom, canvasSize) { buildClusters() }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(zoom) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        val nextZoom = (zoom + ln(gestureZoom.coerceAtLeast(0.5f)) / ln(2f)).coerceIn(2f, 17f)
                        val scale = 256.0 * 2.0.pow(zoom.toDouble())
                        val lonDelta = -pan.x / scale * 360.0
                        val latDelta = pan.y / scale * 170.0
                        centerLon = (centerLon + lonDelta).coerceIn(-180.0, 180.0)
                        centerLat = (centerLat + latDelta).coerceIn(-80.0, 80.0)
                        zoom = nextZoom
                    }
                }
                .pointerInput(clusters) {
                    detectTapGestures { tap ->
                        val hit = clusters.minByOrNull {
                            hypot((tap.x - it.screenX).toDouble(), (tap.y - it.screenY).toDouble())
                        }
                        if (hit != null && hypot((tap.x - hit.screenX).toDouble(), (tap.y - hit.screenY).toDouble()) < 54.0) {
                            if (hit.isCluster) {
                                val lead = hit.leadPhoto
                                centerLat = lead.latitude!!
                                centerLon = lead.longitude!!
                                zoom = (zoom + 2f).coerceAtMost(17f)
                            } else {
                                onSelectPhoto(hit.leadPhoto)
                            }
                        } else {
                            onSelectPhoto(null)
                        }
                    }
                }
        ) {
            val bgColors = if (mapStyle == MapStyleOption.SATELLITE) {
                listOf(Color(0xFF0A1416), Color(0xFF0D1D20), Color(0xFF081014))
            } else {
                listOf(Color(0xFF0B0F17), Color(0xFF101724), Color(0xFF0B0F17))
            }
            drawRect(Brush.verticalGradient(bgColors))

            // Latitude/longitude graticule lines for real spatial orientation
            val gridColor = if (mapStyle == MapStyleOption.SATELLITE) {
                Color(0xFF1D3A3E).copy(alpha = 0.35f)
            } else {
                Color(0xFF262F3F).copy(alpha = 0.45f)
            }
            val spacing = 84f
            var x = (-(centerLon * 12.0) % spacing).toFloat()
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
                x += spacing
            }
            var y = ((centerLat * 12.0) % spacing).toFloat()
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
                y += spacing
            }

            // Current device location beacon
            if (currentLat != null && currentLon != null) {
                val (cx, cy) = latLonToWorld(centerLat, centerLon, zoom)
                val (lx, ly) = latLonToWorld(currentLat, currentLon, zoom)
                val pt = worldToScreen(lx, ly, cx, cy)
                drawCircle(PinoraGreen.copy(alpha = 0.22f), 28f, pt)
                drawCircle(PinoraGreen, 9f, pt)
                drawCircle(Color.White, 9f, pt, style = Stroke(width = 2.5f))
            }

            // Clustered yellow pins
            clusters.forEach { cluster ->
                val isSelected = selectedPhoto != null && cluster.photos.any { it.id == selectedPhoto.id }
                val center = Offset(cluster.screenX, cluster.screenY)
                if (cluster.isCluster) {
                    drawCircle(PinoraAmber.copy(alpha = 0.28f), 34f, center)
                    drawCircle(PinoraYellow, 22f, center)
                    drawCircle(PinoraDarkBg, 22f, center, style = Stroke(width = 3f))
                } else {
                    drawCircle(
                        color = PinoraYellow.copy(alpha = if (isSelected) 0.38f else 0.18f),
                        radius = if (isSelected) 32f else 22f,
                        center = center
                    )
                    drawCircle(
                        color = if (isSelected) PinoraYellow else PinoraAmber,
                        radius = if (isSelected) 14f else 11f,
                        center = center
                    )
                    drawCircle(
                        color = PinoraDarkBg,
                        radius = 4.5f,
                        center = center
                    )
                }
            }
        }

        // Cluster count labels overlay (Compose Text for crisp rendering)
        val density = androidx.compose.ui.platform.LocalDensity.current
        clusters.filter { it.isCluster }.forEach { cluster ->
            val halfPx = with(density) { 18.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            (cluster.screenX - halfPx).toInt(),
                            (cluster.screenY - halfPx).toInt()
                        )
                    }
                    .size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = cluster.photos.size.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = PinoraDarkBg
                )
            }
        }

        // Right-edge zoom controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { zoom = (zoom + 1f).coerceAtMost(17f) },
                shape = CircleShape,
                color = PinoraDarkSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, PinoraDarkBorder),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, "Zoom in", tint = PinoraDarkTextPrimary)
                }
            }
            Surface(
                onClick = { zoom = (zoom - 1f).coerceAtLeast(2f) },
                shape = CircleShape,
                color = PinoraDarkSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, PinoraDarkBorder),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, "Zoom out", tint = PinoraDarkTextPrimary)
                }
            }
        }

        // Bottom-left coordinate readout
        Surface(
            onClick = onShowKeyInfo,
            shape = RoundedCornerShape(8.dp),
            color = PinoraDarkBg.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp)
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%.2f°, %.2f°  •  z%.0f", centerLat, centerLon, zoom),
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = PinoraDarkTextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun MapPhotoPreviewCard(
    photo: PhotoRecord,
    onClose: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(18.dp),
        color = PinoraDarkSurface,
        border = BorderStroke(1.dp, PinoraYellow.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = File(photo.originalPath),
                contentDescription = photo.displayPlace,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = photo.displayPlace,
                    style = MaterialTheme.typography.titleMedium,
                    color = PinoraDarkTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = photo.formattedCoordinates,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = PinoraYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = photo.formattedDateTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = PinoraDarkTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, "Close preview", tint = PinoraDarkTextSecondary)
                }
                IconButton(onClick = onOpenMaps) {
                    Icon(Icons.Rounded.OpenInNew, "Open in Maps", tint = PinoraYellow)
                }
            }
        }
    }
}
