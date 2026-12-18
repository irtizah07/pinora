package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PhotoRecord
import com.example.data.model.PlaceCollection
import com.example.data.model.WatermarkConfig
import com.example.data.model.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkSurface
import com.example.ui.theme.PinoraGreen
import com.example.ui.theme.PinoraYellow
import java.io.File
import kotlin.math.roundToInt

@Composable
fun PhotoDetailsScreen(
    photo: PhotoRecord?,
    collections: List<PlaceCollection>,
    onBack: () -> Unit,
    onToggleFavorite: (PhotoRecord) -> Unit,
    onShare: (PhotoRecord, Boolean) -> Unit,
    onExport: (PhotoRecord, Boolean) -> Unit,
    onCopyCoordinates: (Double, Double) -> Unit,
    onOpenInMaps: (Double, Double, String?) -> Unit,
    onUpdateDetails: (PhotoRecord, String, String, String, String, String, Double?, Double?) -> Unit,
    onGenerateWatermark: (PhotoRecord, WatermarkConfig) -> Unit,
    onAssignCollection: (Long, Long?) -> Unit,
    onDelete: (PhotoRecord) -> Unit,
    onRestore: (PhotoRecord) -> Unit
) {
    BackHandler { onBack() }

    if (photo == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text("Photo not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val hasWatermarked = !photo.watermarkedPath.isNullOrBlank() && File(photo.watermarkedPath).exists()
    var showWatermarked by remember(photo.watermarkedPath) { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showWatermarkSheet by remember { mutableStateOf(false) }
    var showCollectionDialog by remember { mutableStateOf(false) }

    val activeFile = remember(photo, showWatermarked) {
        if (showWatermarked && hasWatermarked) File(photo.watermarkedPath!!)
        else File(photo.originalPath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
            }
            Text(
                text = photo.displayPlace,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onToggleFavorite(photo) }) {
                Icon(
                    imageVector = if (photo.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favourite",
                    tint = if (photo.isFavorite) PinoraYellow else MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(onClick = { showCollectionDialog = true }) {
                Icon(Icons.Rounded.Collections, "Assign collection")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large photo preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(PinoraDarkSurface),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = activeFile,
                    contentDescription = photo.displayPlace,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                if (hasWatermarked) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showWatermarked,
                            onClick = { showWatermarked = false },
                            label = { Text("Original") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PinoraYellow,
                                selectedLabelColor = PinoraDarkBg
                            )
                        )
                        FilterChip(
                            selected = showWatermarked,
                            onClick = { showWatermarked = true },
                            label = { Text("Watermarked") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PinoraYellow,
                                selectedLabelColor = PinoraDarkBg
                            )
                        )
                    }
                }
            }

            // Quick interactive action strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailActionButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    onClick = { onShare(photo, showWatermarked && hasWatermarked) },
                    modifier = Modifier.weight(1f)
                )
                DetailActionButton(
                    icon = Icons.Rounded.Download,
                    label = "Export",
                    onClick = { onExport(photo, showWatermarked && hasWatermarked) },
                    modifier = Modifier.weight(1f)
                )
                DetailActionButton(
                    icon = Icons.Rounded.Style,
                    label = "Watermark",
                    onClick = { showWatermarkSheet = true },
                    modifier = Modifier.weight(1f)
                )
                DetailActionButton(
                    icon = Icons.Rounded.EditLocationAlt,
                    label = "Edit",
                    onClick = { showEditDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Location & selectable coordinates card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, tint = PinoraYellow)
                            Text("Location & GPS", style = MaterialTheme.typography.titleMedium)
                        }
                        if (photo.hasLocation) {
                            Row {
                                IconButton(
                                    onClick = { onCopyCoordinates(photo.latitude!!, photo.longitude!!) }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, "Copy coordinates", tint = PinoraYellow, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = { onOpenInMaps(photo.latitude!!, photo.longitude!!, photo.displayPlace) }
                                ) {
                                    Icon(Icons.Rounded.Map, "Open in Maps", tint = PinoraYellow, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }

                    MetadataLine("Place", photo.displayPlace)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Coordinates",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectionContainer {
                            Text(
                                text = photo.formattedCoordinates,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (photo.hasLocation) PinoraYellow else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    MetadataLine("Captured", photo.formattedDateTime)
                    MetadataLine("Time zone", photo.timeZoneId)
                    MetadataLine(
                        "Altitude",
                        photo.altitudeMeters?.let { "${it.roundToInt()} m" } ?: "Not available"
                    )
                    MetadataLine(
                        "GPS Accuracy",
                        photo.accuracyMeters?.let { "±${it.roundToInt()} m" } ?: "Not available"
                    )

                    if (photo.hasLocation) {
                        // Interactive mini map preview card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PinoraDarkBg)
                                .clickable {
                                    onOpenInMaps(photo.latitude!!, photo.longitude!!, photo.displayPlace)
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val step = 36f
                                var x = step
                                while (x < size.width) {
                                    drawLine(PinoraDarkBorder.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), 1f)
                                    x += step
                                }
                                var y = step
                                while (y < size.height) {
                                    drawLine(PinoraDarkBorder.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 1f)
                                    y += step
                                }
                                val c = Offset(size.width / 2f, size.height / 2f)
                                drawCircle(PinoraYellow.copy(alpha = 0.22f), 26f, c)
                                drawCircle(PinoraYellow, 9f, c)
                                drawCircle(PinoraDarkBg, 3.5f, c)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PinoraDarkSurface.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "Open in Maps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PinoraYellow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // File information card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("File Information", style = MaterialTheme.typography.titleMedium)
                    MetadataLine(
                        "Resolution",
                        if (photo.widthPx > 0 && photo.heightPx > 0) "${photo.widthPx} × ${photo.heightPx} px" else "Unknown"
                    )
                    MetadataLine("File size", formatFileSize(photo.fileSizeBytes))
                    MetadataLine(
                        "EXIF Metadata",
                        if (photo.exifEmbedded) "Embedded" else "Not embedded",
                        valueColor = if (photo.exifEmbedded) PinoraGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (photo.notes.isNotBlank()) {
                        MetadataLine("Note", photo.notes)
                    }
                }
            }

            // Delete / Restore action
            Surface(
                onClick = {
                    if (photo.isDeleted) onRestore(photo) else onDelete(photo)
                    onBack()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (photo.isDeleted) PinoraYellow.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (photo.isDeleted) Icons.Rounded.RestoreFromTrash else Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = if (photo.isDeleted) PinoraYellow else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (photo.isDeleted) "Restore Photo" else "Move to Trash",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (photo.isDeleted) PinoraYellow else MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showEditDialog) {
        EditLocationDialog(
            initialName = photo.locationName.orEmpty(),
            initialCity = photo.city.orEmpty(),
            initialCountry = photo.country.orEmpty(),
            initialLat = photo.latitude,
            initialLon = photo.longitude,
            onDismiss = { showEditDialog = false },
            onConfirm = { name, city, country, lat, lon ->
                onUpdateDetails(photo, name, city, photo.state.orEmpty(), country, photo.notes, lat, lon)
                showEditDialog = false
            }
        )
    }

    if (showWatermarkSheet) {
        WatermarkEditorSheet(
            photoFile = File(photo.originalPath),
            initialConfig = WatermarkConfig(),
            initialApplyOnSave = true,
            locationName = photo.locationName,
            city = photo.city,
            state = photo.state,
            country = photo.country,
            latitude = photo.latitude,
            longitude = photo.longitude,
            altitudeMeters = photo.altitudeMeters,
            accuracyMeters = photo.accuracyMeters,
            capturedAtMillis = photo.capturedAtMillis,
            timeZoneId = photo.timeZoneId,
            confirmLabel = "Generate Watermarked Copy",
            onDismiss = { showWatermarkSheet = false },
            onApply = { cfg, apply ->
                if (apply) {
                    onGenerateWatermark(photo, cfg)
                    showWatermarked = true
                }
                showWatermarkSheet = false
            }
        )
    }

    if (showCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            title = { Text("Add to collection") },
            text = {
                if (collections.isEmpty()) {
                    Text("Create a custom collection in the Places tab first.")
                } else {
                    Column {
                        TextButton(
                            onClick = {
                                onAssignCollection(photo.id, null)
                                showCollectionDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("None")
                        }
                        collections.forEach { col ->
                            TextButton(
                                onClick = {
                                    onAssignCollection(photo.id, col.id)
                                    showCollectionDialog = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = col.name,
                                    color = if (photo.collectionId == col.id) PinoraYellow else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCollectionDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DetailActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PinoraYellow,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetadataLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
