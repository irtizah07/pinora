<div align="center">
  <img src="assets/pinora-logo.svg" alt="Pinora logo" width="132" />
  <h1>Pinora</h1>
  <p><strong>Capture the moment. Keep the place.</strong></p>
  <p>A location-aware camera app that adds meaningful location context to your photos.</p>
</div>

---

## About

Pinora is an Android geotagging camera designed to help you remember not only what you captured, but where and when you captured it. It brings photo capture together with location details such as GPS coordinates, area name, date, and time.

## Highlights

- **Location-stamped photos** — capture images with useful place and time context.
- **GPS coordinates** — keep precise latitude and longitude with your photo details.
- **Readable location details** — show the area name alongside coordinates.
- **Camera-first experience** — built around Android camera capabilities.
- **Map integration** — uses Google Maps and location services.

## Tech Stack

- Kotlin
- Jetpack Compose and Material 3
- CameraX
- Google Maps Compose
- Google Play Services Location
- Room and DataStore
- AndroidX ExifInterface
- Coil

## Requirements

- Android 7.0 (API 24) or later
- Camera and location permissions
- Internet access for map-related features

## Setup

1. Clone the repository:
   ```bash
   git clone https://github.com/irtizah07/pinora.git
   ```
2. Open the project in Android Studio.
3. Add your Google Maps API key through the project's local secrets configuration. **Do not commit API keys or other secrets.**
4. Sync Gradle and run the `app` configuration on an Android device or emulator.

## Permissions

Pinora may request:
- **Camera** — to capture photos.
- **Location** — to associate photos with location information.
- **Internet** — for map-related services.

Location access should be granted only when you want location features to work.

## Project

- **Repository:** [irtizah07/pinora](https://github.com/irtizah07/pinora)
- **Platform:** Android
- **Package:** `com.aistudio.pinora.kqzvmn`

---

<div align="center">
  <sub>Made with care by <a href="https://github.com/irtizah07">IRTIZAH07</a></sub>
</div>
