package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GeoInfoMetadata
import com.example.data.model.WatermarkConfig
import com.example.data.model.WatermarkPosition
import com.example.data.model.buildGeoInfoMetadata
import com.example.ui.theme.InterFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlusJakartaSansFamily

/**
 * PINORA's signature floating geotag information overlay.
 *
 * Background opacity applies ONLY to the Deep Midnight fill (#0B0F17),
 * keeping text (#F8FAFC / #CBD5E1), accent icons, and Solar Yellow (#FACC15)
 * border crisp at 100% opacity. Adapts automatically across portrait,
 * landscape, square, and compact preview surfaces.
 */
@Composable
fun GeoInfoOverlay(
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
    modifier: Modifier = Modifier,
    config: WatermarkConfig = WatermarkConfig(),
    aspectRatioHint: Float? = null
) {
    val metadata = remember(
        config,
        locationName,
        city,
        state,
        country,
        latitude,
        longitude,
        altitudeMeters,
        accuracyMeters,
        capturedAtMillis,
        timeZoneId
    ) {
        buildGeoInfoMetadata(
            config = config,
            locationName = locationName,
            city = city,
            state = state,
            country = country,
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = altitudeMeters,
            accuracyMeters = accuracyMeters,
            capturedAtMillis = capturedAtMillis,
            timeZoneId = timeZoneId
        )
    }

    if (metadata.isEmpty) return

    val alignment = when (config.position) {
        WatermarkPosition.TOP_LEFT -> Alignment.TopStart
        WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
        WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
        WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
        WatermarkPosition.BOTTOM_CENTER -> Alignment.BottomCenter
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = alignment
    ) {
        val containerW = maxWidth
        val containerH = maxHeight
        val isCompact = containerW < 280.dp || containerH < 210.dp
        val effectiveAspect = aspectRatioHint ?: if (containerH > 0.dp) containerW / containerH else 0.75f
        val isLandscape = effectiveAspect > 1.18f && containerW >= 300.dp

        val densityScale = when {
            isCompact -> 0.78f
            containerW < 360.dp -> 0.90f
            else -> 1.0f
        }

        val widthFraction = config.panelWidthFraction.coerceIn(0.75f, 0.96f)
        val panelWidth = (containerW * widthFraction).coerceAtMost(640.dp)
        val bottomMargin = if (isCompact) 8.dp else 14.dp
        val horizontalMargin = ((containerW - panelWidth) / 2f).coerceAtLeast(8.dp)

        val cornerRadius = (config.cornerRadiusDp * densityScale).dp
        val shape = RoundedCornerShape(cornerRadius)
        val borderColor = Color(config.borderColorHex.toInt())
        val bgBase = Color(0xFF0B0F17)
        val bgAlpha = config.backgroundOpacity.coerceIn(0.15f, 0.95f)
        val primaryText = Color(config.textColorHex.toInt())
        val secondaryText = Color(config.secondaryTextColorHex.toInt())
        val accent = Color(0xFFFACC15)

        val padH = (config.paddingHorizontalDp * densityScale).dp
        val padV = (config.paddingVerticalDp * densityScale).dp
        val titleSize = (config.textSizeSp * 1.18f * densityScale).sp
        val regionSize = (config.textSizeSp * 0.86f * densityScale).sp
        val coordSize = (config.textSizeSp * 0.78f * densityScale).sp
        val metaSize = (config.textSizeSp * 0.76f * densityScale).sp
        val iconSize = (14f * densityScale).dp

        // Background-only translucency + subtle top specular glass sheen
        Box(
            modifier = Modifier
                .padding(
                    start = if (config.position == WatermarkPosition.BOTTOM_RIGHT || config.position == WatermarkPosition.TOP_RIGHT) 8.dp else horizontalMargin,
                    end = if (config.position == WatermarkPosition.BOTTOM_LEFT || config.position == WatermarkPosition.TOP_LEFT) 8.dp else horizontalMargin,
                    top = if (config.position == WatermarkPosition.TOP_LEFT || config.position == WatermarkPosition.TOP_RIGHT) bottomMargin else 0.dp,
                    bottom = if (config.position == WatermarkPosition.TOP_LEFT || config.position == WatermarkPosition.TOP_RIGHT) 0.dp else bottomMargin
                )
                .width(panelWidth)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF151E2E).copy(alpha = (bgAlpha + 0.08f).coerceAtMost(0.95f)),
                            bgBase.copy(alpha = bgAlpha)
                        )
                    )
                )
                .border(
                    width = config.borderThicknessDp.coerceIn(0.5f, 3.0f).dp,
                    color = borderColor,
                    shape = shape
                )
                .padding(horizontal = padH, vertical = padV)
        ) {
            if (isLandscape) {
                GeoInfoLandscapeContent(
                    metadata = metadata,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    titleSize = titleSize,
                    regionSize = regionSize,
                    coordSize = coordSize,
                    metaSize = metaSize,
                    iconSize = iconSize,
                    isCompact = isCompact
                )
            } else {
                GeoInfoPortraitContent(
                    metadata = metadata,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    titleSize = titleSize,
                    regionSize = regionSize,
                    coordSize = coordSize,
                    metaSize = metaSize,
                    iconSize = iconSize,
                    isCompact = isCompact
                )
            }
        }
    }
}

@Composable
private fun GeoInfoPortraitContent(
    metadata: GeoInfoMetadata,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    titleSize: androidx.compose.ui.unit.TextUnit,
    regionSize: androidx.compose.ui.unit.TextUnit,
    coordSize: androidx.compose.ui.unit.TextUnit,
    metaSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp,
    isCompact: Boolean
) {
    val gap = if (isCompact) 5.dp else 8.dp
    val separatorColor = accent.copy(alpha = 0.20f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        if (metadata.hasLocationHeader) {
            LocationIdentityBlock(
                primary = metadata.primaryLocation,
                secondary = metadata.secondaryRegion,
                primaryText = primaryText,
                secondaryText = secondaryText,
                accent = accent,
                titleSize = titleSize,
                regionSize = regionSize,
                iconSize = iconSize + 2.dp
            )
        }

        if (metadata.hasLocationHeader && (metadata.hasCoordinates || metadata.hasCaptureInfo)) {
            HorizontalDivider(thickness = 0.75.dp, color = separatorColor)
        }

        if (metadata.hasCoordinates) {
            CoordinatesBlock(
                lat = metadata.latitudeLabel!!,
                lon = metadata.longitudeLabel!!,
                textColor = primaryText,
                fontSize = coordSize
            )
        }

        if (metadata.hasCaptureInfo) {
            CaptureInfoBlock(
                date = metadata.dateLabel,
                time = metadata.timeLabel,
                altitude = metadata.altitudeLabel,
                textColor = secondaryText,
                accent = accent,
                fontSize = metaSize,
                iconSize = iconSize - 1.dp
            )
        }

        if (!metadata.accuracyLabel.isNullOrBlank()) {
            AccuracyBadgeRow(
                label = metadata.accuracyLabel,
                textColor = secondaryText,
                accent = accent,
                fontSize = metaSize,
                iconSize = iconSize - 1.dp
            )
        }
    }
}

@Composable
private fun GeoInfoLandscapeContent(
    metadata: GeoInfoMetadata,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    titleSize: androidx.compose.ui.unit.TextUnit,
    regionSize: androidx.compose.ui.unit.TextUnit,
    coordSize: androidx.compose.ui.unit.TextUnit,
    metaSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp,
    isCompact: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
    ) {
        if (metadata.hasLocationHeader) {
            LocationIdentityBlock(
                primary = metadata.primaryLocation,
                secondary = metadata.secondaryRegion,
                primaryText = primaryText,
                secondaryText = secondaryText,
                accent = accent,
                titleSize = titleSize,
                regionSize = regionSize,
                iconSize = iconSize + 2.dp,
                modifier = Modifier.weight(1.05f)
            )
        }

        if (metadata.hasLocationHeader && (metadata.hasCoordinates || metadata.hasCaptureInfo || !metadata.accuracyLabel.isNullOrBlank())) {
            Box(
                modifier = Modifier
                    .width(0.75.dp)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp)
                    .background(accent.copy(alpha = 0.24f))
            )
        }

        Column(
            modifier = Modifier.weight(1.25f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (metadata.hasCoordinates) {
                CoordinatesBlock(
                    lat = metadata.latitudeLabel!!,
                    lon = metadata.longitudeLabel!!,
                    textColor = primaryText,
                    fontSize = coordSize
                )
            }
            if (metadata.hasCaptureInfo) {
                CaptureInfoBlock(
                    date = metadata.dateLabel,
                    time = metadata.timeLabel,
                    altitude = metadata.altitudeLabel,
                    textColor = secondaryText,
                    accent = accent,
                    fontSize = metaSize,
                    iconSize = iconSize - 1.dp
                )
            }
            if (!metadata.accuracyLabel.isNullOrBlank()) {
                AccuracyBadgeRow(
                    label = metadata.accuracyLabel,
                    textColor = secondaryText,
                    accent = accent,
                    fontSize = metaSize,
                    iconSize = iconSize - 1.dp
                )
            }
        }
    }
}

@Composable
private fun LocationIdentityBlock(
    primary: String?,
    secondary: String?,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    titleSize: androidx.compose.ui.unit.TextUnit,
    regionSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(iconSize)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (!primary.isNullOrBlank()) {
                Text(
                    text = primary,
                    color = primaryText,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    lineHeight = titleSize * 1.18f,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!secondary.isNullOrBlank()) {
                Text(
                    text = secondary,
                    color = secondaryText,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = regionSize,
                    lineHeight = regionSize * 1.2f,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoordinatesBlock(
    lat: String,
    lon: String,
    textColor: Color,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = lat,
            color = textColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSize,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
        Text(
            text = lon,
            color = textColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSize,
            letterSpacing = 0.5.sp,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaptureInfoBlock(
    date: String?,
    time: String?,
    altitude: String?,
    textColor: Color,
    accent: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        if (!date.isNullOrBlank()) {
            MiniMetaItem(
                icon = Icons.Rounded.CalendarToday,
                label = date,
                textColor = textColor,
                accent = accent,
                fontSize = fontSize,
                iconSize = iconSize
            )
        }
        if (!date.isNullOrBlank() && !time.isNullOrBlank()) {
            Text(
                text = "|",
                color = accent.copy(alpha = 0.45f),
                fontFamily = JetBrainsMonoFamily,
                fontSize = fontSize
            )
        }
        if (!time.isNullOrBlank()) {
            MiniMetaItem(
                icon = Icons.Rounded.AccessTime,
                label = time,
                textColor = textColor,
                accent = accent,
                fontSize = fontSize,
                iconSize = iconSize
            )
        }
        if (!altitude.isNullOrBlank()) {
            MiniMetaItem(
                icon = Icons.Rounded.Terrain,
                label = altitude,
                textColor = textColor,
                accent = accent,
                fontSize = fontSize,
                iconSize = iconSize
            )
        }
    }
}

@Composable
private fun AccuracyBadgeRow(
    label: String,
    textColor: Color,
    accent: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp
) {
    MiniMetaItem(
        icon = Icons.Rounded.GpsFixed,
        label = label,
        textColor = textColor,
        accent = accent,
        fontSize = fontSize,
        iconSize = iconSize
    )
}

@Composable
private fun MiniMetaItem(
    icon: ImageVector,
    label: String,
    textColor: Color,
    accent: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    iconSize: Dp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
        Text(
            text = label,
            color = textColor,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
