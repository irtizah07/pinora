package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.WatermarkConfig
import com.example.data.model.WatermarkPosition
import com.example.data.model.WatermarkStyle
import com.example.ui.components.GeoInfoOverlay
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraYellow
import java.io.File

private val WATERMARK_TEXT_COLORS = listOf(
    0xFFF8FAFC,
    0xFFFACC15,
    0xFFF59E0B,
    0xFF94A3B8,
    0xFFFFFFFF
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkEditorSheet(
    photoFile: File,
    initialConfig: WatermarkConfig,
    initialApplyOnSave: Boolean,
    locationName: String?,
    city: String?,
    state: String? = null,
    country: String?,
    latitude: Double?,
    longitude: Double?,
    altitudeMeters: Double?,
    accuracyMeters: Float?,
    capturedAtMillis: Long,
    timeZoneId: String,
    confirmLabel: String = "Save Watermarked Copy",
    onDismiss: () -> Unit,
    onApply: (WatermarkConfig, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var config by remember { mutableStateOf(initialConfig) }
    var applyEnabled by remember { mutableStateOf(initialApplyOnSave) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Watermark Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Original photo stays untouched",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = applyEnabled,
                    onCheckedChange = { applyEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = PinoraYellow,
                        checkedThumbColor = PinoraDarkBg
                    )
                )
            }

            // Live preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PinoraDarkBg)
            ) {
                AsyncImage(
                    model = photoFile,
                    contentDescription = "Watermark live preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (applyEnabled) {
                    GeoInfoOverlay(
                        locationName = locationName,
                        city = city,
                        state = state,
                        country = country,
                        latitude = latitude,
                        longitude = longitude,
                        altitudeMeters = altitudeMeters,
                        accuracyMeters = accuracyMeters,
                        capturedAtMillis = capturedAtMillis,
                        timeZoneId = timeZoneId,
                        config = config,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Style selector
            Text("Style", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatermarkStyle.entries.forEach { style ->
                    val selected = config.style == style
                    FilterChip(
                        selected = selected,
                        onClick = {
                            config = config.copy(
                                style = style,
                                showCoordinates = style != WatermarkStyle.MINIMAL,
                                showAltitude = style == WatermarkStyle.SIGNATURE || style == WatermarkStyle.PROFESSIONAL,
                                showAccuracy = style == WatermarkStyle.SIGNATURE || style == WatermarkStyle.PROFESSIONAL
                            )
                        },
                        label = { Text(style.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PinoraYellow.copy(alpha = 0.2f),
                            selectedLabelColor = PinoraYellow
                        )
                    )
                }
            }

            // Position selector
            Text("Position", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatermarkPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = config.position == pos,
                        onClick = { config = config.copy(position = pos) },
                        label = { Text(pos.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PinoraYellow.copy(alpha = 0.2f),
                            selectedLabelColor = PinoraYellow
                        )
                    )
                }
            }

            // Text color swatches
            Text("Text Color", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WATERMARK_TEXT_COLORS.forEach { hex ->
                    val isSelected = config.textColorHex == hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(hex.toInt()))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) PinoraYellow else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .clickable { config = config.copy(textColorHex = hex) }
                    )
                }
            }

            // Sliders for GeoInfoOverlay customization
            LabeledSlider(
                label = "Font size",
                valueText = "${config.textSizeSp.toInt()} sp",
                value = config.textSizeSp,
                range = 10f..20f,
                onChange = { config = config.copy(textSizeSp = it) }
            )
            LabeledSlider(
                label = "Panel opacity (background only)",
                valueText = "${(config.backgroundOpacity * 100).toInt()}%",
                value = config.backgroundOpacity,
                range = 0.15f..0.95f,
                onChange = { config = config.copy(backgroundOpacity = it) }
            )
            LabeledSlider(
                label = "Border thickness",
                valueText = String.format(java.util.Locale.US, "%.2f dp", config.borderThicknessDp),
                value = config.borderThicknessDp,
                range = 0.5f..3.0f,
                onChange = { config = config.copy(borderThicknessDp = it) }
            )
            LabeledSlider(
                label = "Corner radius",
                valueText = "${config.cornerRadiusDp.toInt()} dp",
                value = config.cornerRadiusDp,
                range = 8f..24f,
                onChange = { config = config.copy(cornerRadiusDp = it) }
            )
            LabeledSlider(
                label = "Panel width",
                valueText = "${(config.panelWidthFraction * 100).toInt()}%",
                value = config.panelWidthFraction,
                range = 0.78f..0.96f,
                onChange = { config = config.copy(panelWidthFraction = it) }
            )
            LabeledSlider(
                label = "Horizontal padding",
                valueText = "${config.paddingHorizontalDp.toInt()} dp",
                value = config.paddingHorizontalDp,
                range = 10f..24f,
                onChange = { config = config.copy(paddingHorizontalDp = it) }
            )
            LabeledSlider(
                label = "Vertical padding",
                valueText = "${config.paddingVerticalDp.toInt()} dp",
                value = config.paddingVerticalDp,
                range = 8f..22f,
                onChange = { config = config.copy(paddingVerticalDp = it) }
            )

            // Individual metadata field toggles
            Text("Visible Metadata", style = MaterialTheme.typography.labelLarge)
            MetadataToggleRow("Location name", config.showLocationName) {
                config = config.copy(showLocationName = it)
            }
            MetadataToggleRow("Coordinates", config.showCoordinates) {
                config = config.copy(showCoordinates = it)
            }
            MetadataToggleRow("Date & time", config.showDateTime) {
                config = config.copy(showDateTime = it)
            }
            MetadataToggleRow("Altitude", config.showAltitude) {
                config = config.copy(showAltitude = it)
            }
            MetadataToggleRow("GPS accuracy", config.showAccuracy) {
                config = config.copy(showAccuracy = it)
            }
            MetadataToggleRow("PINORA mark", config.showBrandMark) {
                config = config.copy(showBrandMark = it)
            }

            Button(
                onClick = { onApply(config, applyEnabled) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PinoraYellow,
                    contentColor = PinoraDarkBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                valueText,
                style = MaterialTheme.typography.labelSmall,
                color = PinoraYellow
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = PinoraYellow,
                activeTrackColor = PinoraYellow
            )
        )
    }
}

@Composable
private fun MetadataToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = PinoraYellow,
                checkedThumbColor = PinoraDarkBg
            )
        )
    }
}
