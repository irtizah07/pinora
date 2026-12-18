package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.DefaultLens
import com.example.data.model.ThemeMode
import com.example.data.model.WatermarkPosition
import com.example.data.model.WatermarkStyle
import com.example.data.model.formatFileSize
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraYellow

@Composable
fun SettingsScreen(
    settings: AppSettings,
    storageUsageBytes: Long,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshStorage: () -> Unit,
    onReplayTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) { onRefreshStorage() }

    var showPrivacyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "PINORA preferences & privacy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Camera Section
        item {
            SettingsCard(title = "Camera", icon = Icons.Rounded.CameraAlt) {
                Text("Default camera", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DefaultLens.entries.forEach { lens ->
                        FilterChip(
                            selected = settings.defaultLens == lens,
                            onClick = { onUpdateSettings { it.copy(defaultLens = lens) } },
                            label = { Text(lens.label) },
                            colors = chipColors()
                        )
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Framing grid",
                    subtitle = "Rule-of-thirds overlay in viewfinder",
                    checked = settings.showGrid,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showGrid = v) } }
                )
                SettingsDivider()
                Text("Default aspect ratio", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatioOption.entries.forEach { ratio ->
                        FilterChip(
                            selected = settings.defaultAspectRatio == ratio,
                            onClick = { onUpdateSettings { it.copy(defaultAspectRatio = ratio) } },
                            label = { Text(ratio.label) },
                            colors = chipColors()
                        )
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Capture sound",
                    subtitle = "Play subtle shutter sound when taking a photo",
                    checked = settings.captureSoundEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(captureSoundEnabled = v) } }
                )
            }
        }

        // Location Section
        item {
            SettingsCard(title = "Location", icon = Icons.Rounded.LocationOn) {
                SettingsInfoRow(
                    title = "Accuracy behavior",
                    value = "High-accuracy foreground GPS only"
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Auto geotagging",
                    subtitle = "Attach fresh coordinates when capturing",
                    checked = settings.autoGeotagEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoGeotagEnabled = v) } }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Reverse geocoding",
                    subtitle = "Resolve city and country names via Android Geocoder",
                    checked = settings.reverseGeocodingEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(reverseGeocodingEnabled = v) } }
                )
            }
        }

        // Watermark Section
        item {
            SettingsCard(title = "Watermark", icon = Icons.Rounded.Style) {
                Text("Default template", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatermarkStyle.entries.forEach { style ->
                        FilterChip(
                            selected = settings.defaultWatermarkStyle == style,
                            onClick = { onUpdateSettings { it.copy(defaultWatermarkStyle = style) } },
                            label = { Text(style.label) },
                            colors = chipColors()
                        )
                    }
                }
                SettingsDivider()
                Text("Default position", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WatermarkPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = settings.defaultWatermarkPosition == pos,
                            onClick = { onUpdateSettings { it.copy(defaultWatermarkPosition = pos) } },
                            label = { Text(pos.label) },
                            colors = chipColors()
                        )
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Show coordinates",
                    subtitle = "Include latitude & longitude on stamps",
                    checked = settings.watermarkShowCoords,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(watermarkShowCoords = v) } }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Show altitude",
                    subtitle = "Include elevation when reported by GPS",
                    checked = settings.watermarkShowAltitude,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(watermarkShowAltitude = v) } }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Show GPS accuracy",
                    subtitle = "Include ± metres accuracy badge",
                    checked = settings.watermarkShowAccuracy,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(watermarkShowAccuracy = v) } }
                )
            }
        }

        // Storage Section
        item {
            SettingsCard(title = "Storage", icon = Icons.Rounded.Storage) {
                SettingsInfoRow(title = "Save destination", value = "Pictures/PINORA")
                SettingsDivider()
                SettingsInfoRow(title = "App archive size", value = formatFileSize(storageUsageBytes))
                SettingsDivider()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("JPEG image quality", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${settings.imageQualityPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = PinoraYellow
                        )
                    }
                    Slider(
                        value = settings.imageQualityPercent.toFloat(),
                        onValueChange = { q ->
                            onUpdateSettings { it.copy(imageQualityPercent = q.toInt()) }
                        },
                        valueRange = 65f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = PinoraYellow,
                            activeTrackColor = PinoraYellow
                        )
                    )
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Export stamped version by default",
                    subtitle = "Always keep original file untouched locally",
                    checked = settings.exportWatermarkedByDefault,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(exportWatermarkedByDefault = v) } }
                )
            }
        }

        // General Section
        item {
            SettingsCard(title = "General", icon = Icons.Rounded.Tune) {
                Text("Theme", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) },
                            colors = chipColors()
                        )
                    }
                }
                SettingsDivider()
                SettingsInfoRow(title = "Language", value = settings.languageLabel)
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Haptic feedback",
                    subtitle = "Subtle vibration on capture",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } }
                )
                SettingsDivider()
                SettingsLinkRow(
                    icon = Icons.Rounded.PlayCircle,
                    title = "Replay welcome tutorial",
                    subtitle = "Watch the 24-second guided tour again",
                    onClick = onReplayTutorial,
                    modifier = Modifier.testTag("settings_replay_tutorial")
                )
                SettingsDivider()
                SettingsLinkRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "Privacy policy & security",
                    subtitle = "Local-first storage & permissions details",
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("settings_privacy_button")
                )
                SettingsDivider()
                SettingsInfoRow(
                    title = "App version",
                    value = "PINORA ${BuildConfig.VERSION_NAME}",
                    icon = Icons.Rounded.Info
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("PINORA Privacy Policy") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Local-first by design. PINORA never automatically uploads your photographs or transmits your location to external servers.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Camera & Location: Requested only while you actively use the camera or map. Background location access is never requested.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Zero broad storage permissions: PINORA saves to Pictures/PINORA using Android MediaStore and imports photos through the zero-permission Android Photo Picker.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Metadata control: EXIF GPS coordinates are embedded directly inside photos you capture or edit, and only shared when you explicitly tap SHARE.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Secrets & Keys: No private API keys are hardcoded in the application. Optional Google Maps tiles read MAPS_API_KEY strictly from build-time secret configuration.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = PinoraYellow)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = PinoraYellow, modifier = Modifier.size(19.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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

@Composable
private fun SettingsInfoRow(
    title: String,
    value: String,
    icon: ImageVector? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = PinoraYellow, modifier = Modifier.size(20.dp))
            Column {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = PinoraYellow.copy(alpha = 0.2f),
    selectedLabelColor = PinoraYellow
)
