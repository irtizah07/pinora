package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

@Immutable
@Entity(tableName = "photos")
data class PhotoRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val originalPath: String,
    val watermarkedPath: String? = null,
    val galleryUri: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val capturedAtMillis: Long = System.currentTimeMillis(),
    val timeZoneId: String = TimeZone.getDefault().id,
    val locationName: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAtMillis: Long? = null,
    val collectionId: Long? = null,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val fileSizeBytes: Long = 0L,
    val exifEmbedded: Boolean = false,
    val aspectRatioLabel: String = "4:3"
) {
    val hasLocation: Boolean
        get() = latitude != null && longitude != null

    val displayPlace: String
        get() = when {
            !locationName.isNullOrBlank() -> locationName
            !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city, $country"
            !city.isNullOrBlank() -> city
            !state.isNullOrBlank() -> state
            !country.isNullOrBlank() -> country
            hasLocation -> formatCoordinatesShort(latitude!!, longitude!!)
            else -> "Untagged location"
        }

    val placeGroupKey: String
        get() = when {
            !city.isNullOrBlank() -> city.trim()
            !locationName.isNullOrBlank() -> locationName.trim()
            !state.isNullOrBlank() -> state.trim()
            !country.isNullOrBlank() -> country.trim()
            else -> ""
        }

    val formattedDate: String
        get() {
            val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            fmt.timeZone = runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())
            return fmt.format(Date(capturedAtMillis))
        }

    val formattedTime: String
        get() {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            fmt.timeZone = runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())
            return fmt.format(Date(capturedAtMillis))
        }

    val formattedDateTime: String
        get() = "$formattedDate · $formattedTime"

    val formattedCoordinates: String
        get() = if (latitude != null && longitude != null) {
            formatCoordinatesFull(latitude, longitude)
        } else {
            "No coordinates"
        }
}

@Immutable
@Entity(tableName = "collections")
data class PlaceCollection(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Immutable
data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val timestampMillis: Long = System.currentTimeMillis(),
    val timeZoneId: String = TimeZone.getDefault().id,
    val locationName: String? = null,
    val city: String? = null,
    val state: String? = null,
    val country: String? = null,
    val isFresh: Boolean = true
) {
    val displayName: String
        get() = when {
            !locationName.isNullOrBlank() -> locationName
            !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city, $country"
            !city.isNullOrBlank() -> city
            else -> formatCoordinatesShort(latitude, longitude)
        }

    val isPoorAccuracy: Boolean
        get() = accuracyMeters != null && accuracyMeters > 50f
}

sealed interface LocationStatus {
    data object Idle : LocationStatus
    data object PermissionRequired : LocationStatus
    data object Searching : LocationStatus
    data object Unavailable : LocationStatus
    data class Locked(val snapshot: LocationSnapshot) : LocationStatus
}

enum class WatermarkStyle(val label: String, val subtitle: String) {
    SIGNATURE("Signature", "PINORA GeoInfo overlay"),
    MINIMAL("Minimal", "Location name & date"),
    COORDINATES("Coordinates", "Lat/lon & timestamp"),
    TRAVEL("Travel", "Location, date & country"),
    PROFESSIONAL("Professional", "Coords, altitude, accuracy & time")
}

enum class WatermarkPosition(val label: String) {
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right"),
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right")
}

@Immutable
data class WatermarkConfig(
    val style: WatermarkStyle = WatermarkStyle.SIGNATURE,
    val position: WatermarkPosition = WatermarkPosition.BOTTOM_CENTER,
    val textSizeSp: Float = 14f,
    val textColorHex: Long = 0xFFF8FAFC,
    val secondaryTextColorHex: Long = 0xFFCBD5E1,
    val borderColorHex: Long = 0xFFFACC15,
    val borderThicknessDp: Float = 1.25f,
    val backgroundOpacity: Float = 0.60f,
    val cornerRadiusDp: Float = 16f,
    val panelWidthFraction: Float = 0.92f,
    val paddingHorizontalDp: Float = 16f,
    val paddingVerticalDp: Float = 14f,
    val showLocationName: Boolean = true,
    val showCoordinates: Boolean = true,
    val showDateTime: Boolean = true,
    val showAltitude: Boolean = true,
    val showAccuracy: Boolean = true,
    val showBrandMark: Boolean = false
)

@Immutable
data class GeoInfoMetadata(
    val primaryLocation: String?,
    val secondaryRegion: String?,
    val latitudeLabel: String?,
    val longitudeLabel: String?,
    val dateLabel: String?,
    val timeLabel: String?,
    val altitudeLabel: String?,
    val accuracyLabel: String?
) {
    val hasLocationHeader: Boolean
        get() = !primaryLocation.isNullOrBlank() || !secondaryRegion.isNullOrBlank()

    val hasCoordinates: Boolean
        get() = !latitudeLabel.isNullOrBlank() && !longitudeLabel.isNullOrBlank()

    val hasCaptureInfo: Boolean
        get() = !dateLabel.isNullOrBlank() || !timeLabel.isNullOrBlank() || !altitudeLabel.isNullOrBlank()

    val isEmpty: Boolean
        get() = !hasLocationHeader && !hasCoordinates && !hasCaptureInfo && accuracyLabel.isNullOrBlank()
}

fun buildGeoInfoMetadata(
    config: WatermarkConfig,
    locationName: String?,
    city: String?,
    state: String?,
    country: String?,
    latitude: Double?,
    longitude: Double?,
    altitudeMeters: Double?,
    accuracyMeters: Float?,
    capturedAtMillis: Long,
    timeZoneId: String
): GeoInfoMetadata {
    val tz = runCatching { TimeZone.getTimeZone(timeZoneId) }.getOrDefault(TimeZone.getDefault())
    val dateFmt = SimpleDateFormat("dd MMM yyyy", Locale.US).apply { timeZone = tz }
    val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).apply { timeZone = tz }

    val primary = if (config.showLocationName) {
        listOfNotNull(
            locationName?.trim()?.takeIf { it.isNotBlank() },
            city?.trim()?.takeIf { it.isNotBlank() },
            state?.trim()?.takeIf { it.isNotBlank() },
            country?.trim()?.takeIf { it.isNotBlank() }
        ).firstOrNull()
    } else null

    val regionParts = if (config.showLocationName && config.style != WatermarkStyle.MINIMAL) {
        buildList {
            city?.trim()?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }?.let(::add)
            state?.trim()?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }?.let(::add)
            country?.trim()?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }?.let(::add)
        }.distinct()
    } else emptyList()

    val secondary = regionParts.joinToString(", ").ifBlank { null }

    val latText = if (config.showCoordinates && config.style != WatermarkStyle.MINIMAL && latitude != null && longitude != null) {
        val dir = if (latitude >= 0) "N" else "S"
        String.format(Locale.US, "LAT %.4f° %s", abs(latitude), dir)
    } else null

    val lonText = if (config.showCoordinates && config.style != WatermarkStyle.MINIMAL && latitude != null && longitude != null) {
        val dir = if (longitude >= 0) "E" else "W"
        String.format(Locale.US, "LON %.4f° %s", abs(longitude), dir)
    } else null

    val showTime = config.showDateTime && config.style != WatermarkStyle.MINIMAL
    val dateText = if (config.showDateTime) dateFmt.format(Date(capturedAtMillis)).uppercase(Locale.US) else null
    val timeText = if (showTime) timeFmt.format(Date(capturedAtMillis)).uppercase(Locale.US) else null

    // Never display unavailable values or invent zero altitude/accuracy
    val altText = if (config.showAltitude && altitudeMeters != null && altitudeMeters != 0.0 && config.style != WatermarkStyle.MINIMAL) {
        String.format(Locale.US, "ALT %,.0f m", altitudeMeters)
    } else null

    val accText = if (config.showAccuracy && accuracyMeters != null && accuracyMeters > 0f && config.style != WatermarkStyle.MINIMAL) {
        String.format(Locale.US, "GPS ACCURACY ±%.0f m", accuracyMeters)
    } else null

    return GeoInfoMetadata(
        primaryLocation = primary,
        secondaryRegion = secondary,
        latitudeLabel = latText,
        longitudeLabel = lonText,
        dateLabel = dateText,
        timeLabel = timeText,
        altitudeLabel = altText,
        accuracyLabel = accText
    )
}

enum class AspectRatioOption(val label: String, val widthRatio: Float, val heightRatio: Float) {
    RATIO_4_3("4:3", 4f, 3f),
    RATIO_16_9("16:9", 16f, 9f),
    RATIO_1_1("1:1", 1f, 1f)
}

enum class DefaultLens(val label: String) {
    REAR("Rear"),
    FRONT("Front")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class MapStyleOption(val label: String) {
    DARK("Map"),
    SATELLITE("Satellite")
}

enum class LibraryFilter(val label: String) {
    ALL("All Photos"),
    RECENT("Recent"),
    LOCATED("Saved Locations"),
    FAVORITES("Favourites"),
    UNTAGGED("Untagged"),
    TRASH("Trash")
}

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest")
}

enum class LibraryViewMode {
    GRID, LIST
}

@Immutable
data class PlaceGroup(
    val key: String,
    val title: String,
    val subtitle: String,
    val photoCount: Int,
    val latestMillis: Long,
    val coverPath: String,
    val photos: List<PhotoRecord>,
    val isManualCollection: Boolean = false,
    val collectionId: Long? = null
)

@Immutable
data class AppSettings(
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenTutorial: Boolean = false,
    val defaultLens: DefaultLens = DefaultLens.REAR,
    val showGrid: Boolean = true,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val captureSoundEnabled: Boolean = true,
    val autoGeotagEnabled: Boolean = true,
    val reverseGeocodingEnabled: Boolean = true,
    val defaultWatermarkStyle: WatermarkStyle = WatermarkStyle.SIGNATURE,
    val defaultWatermarkPosition: WatermarkPosition = WatermarkPosition.BOTTOM_CENTER,
    val watermarkShowCoords: Boolean = true,
    val watermarkShowAltitude: Boolean = true,
    val watermarkShowAccuracy: Boolean = true,
    val saveOriginalAlso: Boolean = true,
    val imageQualityPercent: Int = 92,
    val exportWatermarkedByDefault: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val languageLabel: String = "English",
    val hapticsEnabled: Boolean = true
)

@Immutable
data class PendingCapture(
    val tempPhotoPath: String,
    val watermarkedPreviewPath: String? = null,
    val location: LocationSnapshot? = null,
    val capturedAtMillis: Long = System.currentTimeMillis(),
    val timeZoneId: String = TimeZone.getDefault().id,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val fileSizeBytes: Long = 0L,
    val aspectRatioLabel: String = "4:3",
    val exifEmbedded: Boolean = false,
    val notes: String = "",
    val savedPhotoId: Long? = null,
    val savedToGallery: Boolean = false,
    val applyWatermarkOnSave: Boolean = false,
    val watermarkConfig: WatermarkConfig = WatermarkConfig()
)

fun formatCoordinatesFull(lat: Double, lon: Double): String {
    val latDir = if (lat >= 0) "N" else "S"
    val lonDir = if (lon >= 0) "E" else "W"
    return String.format(Locale.US, "%.5f° %s, %.5f° %s", abs(lat), latDir, abs(lon), lonDir)
}

fun formatCoordinatesShort(lat: Double, lon: Double): String {
    val latDir = if (lat >= 0) "N" else "S"
    val lonDir = if (lon >= 0) "E" else "W"
    return String.format(Locale.US, "%.3f° %s, %.3f° %s", abs(lat), latDir, abs(lon), lonDir)
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}
