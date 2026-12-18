package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PendingCapture
import com.example.data.model.WatermarkConfig
import com.example.data.model.formatCoordinatesFull
import com.example.ui.components.GeoInfoOverlay
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkSurface
import com.example.ui.theme.PinoraDarkTextPrimary
import com.example.ui.theme.PinoraDarkTextSecondary
import com.example.ui.theme.PinoraGreen
import com.example.ui.theme.PinoraYellow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun CapturePreviewScreen(
    pending: PendingCapture,
    isProcessing: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onRetake: () -> Unit,
    onCopyCoordinates: (Double, Double) -> Unit,
    onOpenInMaps: (Double, Double, String?) -> Unit,
    onUpdateLocation: (String, String, String, Double?, Double?) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateWatermark: (WatermarkConfig, Boolean) -> Unit,
    onOpenSavedPhotoDetails: (Long) -> Unit
) {
    BackHandler { onRetake() }

    var menuExpanded by remember { mutableStateOf(false) }
    var showEditLocationDialog by remember { mutableStateOf(false) }
    var showEditNotesDialog by remember { mutableStateOf(false) }
    var showWatermarkSheet by remember { mutableStateOf(false) }

    val tz = remember(pending.timeZoneId) {
        runCatching { TimeZone.getTimeZone(pending.timeZoneId) }.getOrDefault(TimeZone.getDefault())
    }
    val formattedDateTime = remember(pending.capturedAtMillis, tz) {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).apply {
            timeZone = tz
        }.format(Date(pending.capturedAtMillis))
    }

    val placeLabel = pending.location?.displayName ?: "Location unavailable"
    val coordsLabel = pending.location?.let {
        formatCoordinatesFull(it.latitude, it.longitude)
    } ?: "No GPS attached"
    val accuracyLabel = pending.location?.accuracyMeters?.let { "±${it.roundToInt()} m" } ?: "—"

    val photoPreviewContent: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod
                .clip(RoundedCornerShape(18.dp))
                .background(PinoraDarkSurface),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = File(pending.tempPhotoPath),
                contentDescription = "Captured photograph preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            if (pending.applyWatermarkOnSave) {
                val hint = if (pending.widthPx > 0 && pending.heightPx > 0) {
                    pending.widthPx.toFloat() / pending.heightPx.toFloat()
                } else null
                GeoInfoOverlay(
                    locationName = pending.location?.locationName,
                    city = pending.location?.city,
                    state = pending.location?.state,
                    country = pending.location?.country,
                    latitude = pending.location?.latitude,
                    longitude = pending.location?.longitude,
                    altitudeMeters = pending.location?.altitudeMeters,
                    accuracyMeters = pending.location?.accuracyMeters,
                    capturedAtMillis = pending.capturedAtMillis,
                    timeZoneId = pending.timeZoneId,
                    config = pending.watermarkConfig,
                    aspectRatioHint = hint,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    val controlsContent: @Composable () -> Unit = {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Compact location summary card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (pending.location != null) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                            contentDescription = null,
                            tint = if (pending.location != null) PinoraYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = placeLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (pending.location != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = accuracyLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pending.location.isPoorAccuracy) PinoraYellow else PinoraGreen,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = coordsLabel,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formattedDateTime + if (pending.exifEmbedded) "  •  EXIF ready" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
            }

            // ONLY TWO PRIMARY ACTIONS: SAVE | SHARE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        if (pending.savedPhotoId != null) {
                            onOpenSavedPhotoDetails(pending.savedPhotoId)
                        } else {
                            onSave()
                        }
                    },
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pending.savedPhotoId != null) PinoraGreen else PinoraYellow,
                        contentColor = PinoraDarkBg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("preview_save_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            color = PinoraDarkBg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (pending.savedPhotoId != null) Icons.Rounded.CheckCircle else Icons.Rounded.Bookmark,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (pending.savedPhotoId != null) "SAVED · VIEW" else "SAVE",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedButton(
                    onClick = onShare,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("preview_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SHARE",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isLandscape = maxWidth > maxHeight

        Column(modifier = Modifier.fillMaxSize()) {
            // Minimal top bar with back (retake) and overflow menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onRetake,
                    modifier = Modifier.testTag("preview_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to camera",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("preview_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit location") },
                            leadingIcon = { Icon(Icons.Rounded.EditLocationAlt, null) },
                            onClick = {
                                menuExpanded = false
                                showEditLocationDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit photo information") },
                            leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                            onClick = {
                                menuExpanded = false
                                showEditNotesDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Preview watermark") },
                            leadingIcon = { Icon(Icons.Rounded.Style, null) },
                            onClick = {
                                menuExpanded = false
                                showWatermarkSheet = true
                            }
                        )
                        if (pending.location != null) {
                            DropdownMenuItem(
                                text = { Text("Copy coordinates") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                onClick = {
                                    menuExpanded = false
                                    onCopyCoordinates(pending.location.latitude, pending.location.longitude)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Open location on map") },
                                leadingIcon = { Icon(Icons.Rounded.Map, null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenInMaps(
                                        pending.location.latitude,
                                        pending.location.longitude,
                                        pending.location.displayName
                                    )
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Retake photograph") },
                            leadingIcon = { Icon(Icons.Rounded.Replay, null) },
                            onClick = {
                                menuExpanded = false
                                onRetake()
                            }
                        )
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    photoPreviewContent(
                        Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        controlsContent()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    photoPreviewContent(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    controlsContent()
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }

    if (showEditLocationDialog) {
        EditLocationDialog(
            initialName = pending.location?.locationName.orEmpty(),
            initialCity = pending.location?.city.orEmpty(),
            initialCountry = pending.location?.country.orEmpty(),
            initialLat = pending.location?.latitude,
            initialLon = pending.location?.longitude,
            onDismiss = { showEditLocationDialog = false },
            onConfirm = { name, city, country, lat, lon ->
                onUpdateLocation(name, city, country, lat, lon)
                showEditLocationDialog = false
            }
        )
    }

    if (showEditNotesDialog) {
        var noteText by remember { mutableStateOf(pending.notes) }
        AlertDialog(
            onDismissRequest = { showEditNotesDialog = false },
            title = { Text("Photo information") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Caption or note") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateNotes(noteText)
                        showEditNotesDialog = false
                    }
                ) { Text("Save", color = PinoraYellow) }
            },
            dismissButton = {
                TextButton(onClick = { showEditNotesDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showWatermarkSheet) {
        WatermarkEditorSheet(
            photoFile = File(pending.tempPhotoPath),
            initialConfig = pending.watermarkConfig,
            initialApplyOnSave = pending.applyWatermarkOnSave,
            locationName = pending.location?.locationName,
            city = pending.location?.city,
            state = pending.location?.state,
            country = pending.location?.country,
            latitude = pending.location?.latitude,
            longitude = pending.location?.longitude,
            altitudeMeters = pending.location?.altitudeMeters,
            accuracyMeters = pending.location?.accuracyMeters,
            capturedAtMillis = pending.capturedAtMillis,
            timeZoneId = pending.timeZoneId,
            confirmLabel = "Apply Preview",
            onDismiss = { showWatermarkSheet = false },
            onApply = { cfg, apply ->
                onUpdateWatermark(cfg, apply)
                showWatermarkSheet = false
            }
        )
    }
}

@Composable
fun EditLocationDialog(
    initialName: String,
    initialCity: String,
    initialCountry: String,
    initialLat: Double?,
    initialLon: Double?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, city: String, country: String, lat: Double?, lon: Double?) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var city by remember { mutableStateOf(initialCity) }
    var country by remember { mutableStateOf(initialCountry) }
    var latText by remember { mutableStateOf(initialLat?.toString().orEmpty()) }
    var lonText by remember { mutableStateOf(initialLon?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Place name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val lat = latText.toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
                    val lon = lonText.toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
                    onConfirm(name, city, country, lat, lon)
                }
            ) { Text("Update", color = PinoraYellow) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
