package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.media.WatermarkRenderer
import com.example.data.model.LocationStatus
import com.example.data.model.WatermarkConfig
import com.example.data.model.WatermarkPosition
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraAmber
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkTextPrimary
import com.example.ui.theme.PinoraGreen
import com.example.ui.theme.PinoraYellow
import com.example.ui.theme.PlusJakartaSansFamily
import kotlin.math.roundToInt

@Composable
fun GpsStatusPill(
    status: LocationStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (dotColor, icon, label) = when (status) {
        LocationStatus.Idle -> Triple(
            Color(0xFF94A3B8),
            Icons.Rounded.GpsNotFixed,
            "GPS Idle"
        )
        LocationStatus.PermissionRequired -> Triple(
            PinoraAmber,
            Icons.Rounded.GpsOff,
            "Enable GPS"
        )
        LocationStatus.Searching -> Triple(
            PinoraYellow,
            Icons.Rounded.GpsNotFixed,
            "Locating…"
        )
        LocationStatus.Unavailable -> Triple(
            Color(0xFFEF4444),
            Icons.Rounded.GpsOff,
            "No GPS"
        )
        is LocationStatus.Locked -> {
            val acc = status.snapshot.accuracyMeters?.roundToInt()
            val poor = status.snapshot.isPoorAccuracy
            val c = if (poor) PinoraAmber else PinoraGreen
            val text = buildString {
                append(if (poor) "Weak GPS" else "GPS")
                if (acc != null) append(" ±${acc}m")
            }
            Triple(c, Icons.Rounded.GpsFixed, text)
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = Color(0xB80B0F17),
        border = BorderStroke(1.dp, Color(0x66262F3F)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = dotColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = PinoraDarkTextPrimary,
                    fontFamily = JetBrainsMonoFamily
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WatermarkPreviewOverlay(
    config: WatermarkConfig,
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
    modifier: Modifier = Modifier
) {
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
        modifier = modifier
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PlaceChip(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = PinoraYellow.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, PinoraYellow.copy(alpha = 0.3f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = PinoraYellow,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PinoraYellow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
