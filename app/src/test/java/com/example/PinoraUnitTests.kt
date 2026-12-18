package com.example

import com.example.data.model.LocationSnapshot
import com.example.data.model.PhotoRecord
import com.example.data.model.WatermarkConfig
import com.example.data.model.WatermarkStyle
import com.example.data.model.buildGeoInfoMetadata
import com.example.data.model.formatCoordinatesFull
import com.example.data.model.formatCoordinatesShort
import com.example.data.model.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PinoraUnitTests {

    private fun sampleTimestampUtc(): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 19, 16, 35, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun geoInfoMetadata_southernWesternCoordinatesFormatCorrectly() {
        val meta = buildGeoInfoMetadata(
            config = WatermarkConfig(style = WatermarkStyle.SIGNATURE),
            locationName = "Patagonia Ridge",
            city = "El Calafate",
            state = "Santa Cruz",
            country = "Argentina",
            latitude = -50.3379,
            longitude = -72.2648,
            altitudeMeters = 187.4,
            accuracyMeters = 8.2f,
            capturedAtMillis = sampleTimestampUtc(),
            timeZoneId = "UTC"
        )
        assertEquals("Patagonia Ridge", meta.primaryLocation)
        assertEquals("El Calafate, Santa Cruz, Argentina", meta.secondaryRegion)
        assertEquals("LAT 50.3379° S", meta.latitudeLabel)
        assertEquals("LON 72.2648° W", meta.longitudeLabel)
        assertEquals("ALT 187 m", meta.altitudeLabel)
        assertEquals("GPS ACCURACY ±8 m", meta.accuracyLabel)
        assertFalse(meta.isEmpty)
    }

    @Test
    fun geoInfoMetadata_minimalStyleHidesSecondaryFieldsAndTime() {
        val meta = buildGeoInfoMetadata(
            config = WatermarkConfig(style = WatermarkStyle.MINIMAL),
            locationName = "Dal Lake",
            city = "Srinagar",
            state = "Jammu & Kashmir",
            country = "India",
            latitude = 34.0837,
            longitude = 74.7973,
            altitudeMeters = 1585.0,
            accuracyMeters = 5f,
            capturedAtMillis = sampleTimestampUtc(),
            timeZoneId = "UTC"
        )
        assertEquals("Dal Lake", meta.primaryLocation)
        assertNull(meta.secondaryRegion)
        assertNull(meta.latitudeLabel)
        assertNull(meta.longitudeLabel)
        assertEquals("19 DEC 2026", meta.dateLabel)
        assertNull(meta.timeLabel)
        assertNull(meta.altitudeLabel)
        assertNull(meta.accuracyLabel)
    }

    @Test
    fun geoInfoMetadata_allFieldsHiddenMarksEmpty() {
        val meta = buildGeoInfoMetadata(
            config = WatermarkConfig(
                showLocationName = false,
                showCoordinates = false,
                showDateTime = false,
                showAltitude = false,
                showAccuracy = false
            ),
            locationName = "Dal Lake",
            city = "Srinagar",
            state = null,
            country = "India",
            latitude = 34.0837,
            longitude = 74.7973,
            altitudeMeters = 1585.0,
            accuracyMeters = 5f,
            capturedAtMillis = sampleTimestampUtc(),
            timeZoneId = "UTC"
        )
        assertTrue(meta.isEmpty)
    }

    @Test
    fun geoInfoMetadata_deduplicatesCityMatchingPrimaryLocation() {
        val meta = buildGeoInfoMetadata(
            config = WatermarkConfig(),
            locationName = "Tokyo",
            city = "tokyo",
            state = "Tokyo",
            country = "Japan",
            latitude = 35.6762,
            longitude = 139.6503,
            altitudeMeters = 40.0,
            accuracyMeters = 12f,
            capturedAtMillis = sampleTimestampUtc(),
            timeZoneId = "UTC"
        )
        assertEquals("Tokyo", meta.primaryLocation)
        assertEquals("Japan", meta.secondaryRegion)
        assertNotNull(meta.latitudeLabel)
    }

    @Test
    fun geoInfoMetadata_missingPartialCoordinatesHidesBothLatLon() {
        val meta = buildGeoInfoMetadata(
            config = WatermarkConfig(),
            locationName = "Unknown Peak",
            city = null,
            state = null,
            country = null,
            latitude = 34.0837,
            longitude = null,
            altitudeMeters = null,
            accuracyMeters = -1f,
            capturedAtMillis = sampleTimestampUtc(),
            timeZoneId = "UTC"
        )
        assertNull(meta.latitudeLabel)
        assertNull(meta.longitudeLabel)
        assertFalse(meta.hasCoordinates)
        assertNull(meta.altitudeLabel)
        assertNull(meta.accuracyLabel)
    }

    @Test
    fun photoRecord_displayPlaceAndGroupKeyFallbacks() {
        val untagged = PhotoRecord(originalPath = "/tmp/a.jpg")
        assertFalse(untagged.hasLocation)
        assertEquals("Untagged location", untagged.displayPlace)
        assertEquals("", untagged.placeGroupKey)
        assertEquals("No coordinates", untagged.formattedCoordinates)

        val coordsOnly = PhotoRecord(
            originalPath = "/tmp/b.jpg",
            latitude = 0.0,
            longitude = 0.0
        )
        assertTrue(coordsOnly.hasLocation)
        assertEquals("0.000° N, 0.000° E", coordsOnly.displayPlace)
        assertEquals("", coordsOnly.placeGroupKey)

        val cityCountry = PhotoRecord(
            originalPath = "/tmp/c.jpg",
            city = "Kyoto",
            country = "Japan",
            latitude = 35.0116,
            longitude = 135.7681
        )
        assertEquals("Kyoto, Japan", cityCountry.displayPlace)
        assertEquals("Kyoto", cityCountry.placeGroupKey)

        val namedSpot = cityCountry.copy(locationName = "Fushimi Inari")
        assertEquals("Fushimi Inari", namedSpot.displayPlace)
        assertEquals("Kyoto", namedSpot.placeGroupKey)
    }

    @Test
    fun locationSnapshot_accuracyThresholdEvaluatesProperly() {
        val good = LocationSnapshot(latitude = 10.0, longitude = 20.0, accuracyMeters = 12f)
        val boundary = LocationSnapshot(latitude = 10.0, longitude = 20.0, accuracyMeters = 50f)
        val poor = LocationSnapshot(latitude = 10.0, longitude = 20.0, accuracyMeters = 75f)
        val missing = LocationSnapshot(latitude = 10.0, longitude = 20.0, accuracyMeters = null)

        assertFalse(good.isPoorAccuracy)
        assertFalse(boundary.isPoorAccuracy)
        assertTrue(poor.isPoorAccuracy)
        assertFalse(missing.isPoorAccuracy)
    }

    @Test
    fun formatters_coordinatesAndFileSizeWorkAcrossRanges() {
        assertEquals("34.08370° N, 74.79730° E", formatCoordinatesFull(34.0837, 74.7973))
        assertEquals("33.86880° S, 151.20930° E", formatCoordinatesFull(-33.8688, 151.2093))
        assertEquals("40.713° N, 74.006° W", formatCoordinatesShort(40.7128, -74.0060))

        assertEquals("0 KB", formatFileSize(0L))
        assertEquals("0 KB", formatFileSize(-42L))
        assertEquals("1.0 KB", formatFileSize(1024L))
        assertEquals("2.50 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
    }
}
