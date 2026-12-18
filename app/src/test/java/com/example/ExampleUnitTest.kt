package com.example

import com.example.data.model.WatermarkConfig
import com.example.data.model.buildGeoInfoMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

  @Test
  fun geoInfoMetadata_formatsFullValuesCleanly() {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(2026, Calendar.DECEMBER, 19, 16, 35, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val meta = buildGeoInfoMetadata(
      config = WatermarkConfig(),
      locationName = "Dal Lake",
      city = "Srinagar",
      state = "Jammu & Kashmir",
      country = "India",
      latitude = 34.0837,
      longitude = 74.7973,
      altitudeMeters = 1585.0,
      accuracyMeters = 5f,
      capturedAtMillis = cal.timeInMillis,
      timeZoneId = "UTC"
    )
    assertEquals("Dal Lake", meta.primaryLocation)
    assertEquals("Srinagar, Jammu & Kashmir, India", meta.secondaryRegion)
    assertEquals("LAT 34.0837° N", meta.latitudeLabel)
    assertEquals("LON 74.7973° E", meta.longitudeLabel)
    assertEquals("19 DEC 2026", meta.dateLabel)
    assertEquals("04:35 PM", meta.timeLabel)
    assertEquals("ALT 1,585 m", meta.altitudeLabel)
    assertEquals("GPS ACCURACY ±5 m", meta.accuracyLabel)
  }

  @Test
  fun geoInfoMetadata_hidesUnavailableOrZeroOptionalFields() {
    val meta = buildGeoInfoMetadata(
      config = WatermarkConfig(),
      locationName = "Srinagar",
      city = "Srinagar",
      state = null,
      country = "India",
      latitude = null,
      longitude = null,
      altitudeMeters = 0.0,
      accuracyMeters = 0f,
      capturedAtMillis = 1766162100000L,
      timeZoneId = "UTC"
    )
    assertEquals("Srinagar", meta.primaryLocation)
    assertEquals("India", meta.secondaryRegion)
    assertNull(meta.latitudeLabel)
    assertNull(meta.longitudeLabel)
    assertNull(meta.altitudeLabel)
    assertNull(meta.accuracyLabel)
  }
}
