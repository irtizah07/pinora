package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.exifinterface.media.ExifInterface
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PinoraDatabase
import com.example.data.media.ExifHelper
import com.example.data.media.PhotoStorageManager
import com.example.data.media.WatermarkRenderer
import com.example.data.model.AppSettings
import com.example.data.model.LocationSnapshot
import com.example.data.model.PendingCapture
import com.example.data.model.PhotoRecord
import com.example.data.model.WatermarkConfig
import com.example.data.repository.PhotoRepository
import com.example.ui.LibraryUiState
import com.example.ui.components.GeoInfoOverlay
import com.example.ui.screens.CapturePreviewScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlacesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.PinoraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PinoraRobolectricQaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: PinoraDatabase
    private lateinit var storageManager: PhotoStorageManager
    private lateinit var repository: PhotoRepository
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, PinoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storageManager = PhotoStorageManager(context)
        repository = PhotoRepository(
            photoDao = database.photoDao(),
            collectionDao = database.collectionDao(),
            storageManager = storageManager
        )
        tempDir = File(context.cacheDir, "qa_test_${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        database.close()
        tempDir.deleteRecursively()
    }

    private fun createSampleJpeg(name: String, width: Int, height: Int, color: Int = Color.rgb(30, 80, 120)): File {
        val file = File(tempDir, name)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bmp.recycle()
        return file
    }

    private fun fixedUtcMillis(): Long {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 19, 16, 35, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // -------------------------------------------------------------------------
    // 1. Identity, Manifest & Privacy Audit Tests
    // -------------------------------------------------------------------------

    @Test
    fun appIdentity_nameMatchesPinora() {
        assertEquals("PINORA", context.getString(R.string.app_name))
        assertEquals("com.aistudio.pinora.kqzvmn", context.packageName)
    }

    @Test
    fun manifest_permissionsFollowLeastPrivilegeAndNoBroadStorage() {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()

        assertTrue(requested.contains(Manifest.permission.CAMERA))
        assertTrue(requested.contains(Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue(requested.contains(Manifest.permission.ACCESS_COARSE_LOCATION))

        // Must NOT request broad storage or background location
        assertFalse(requested.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(requested.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse(requested.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(requested.contains("android.permission.READ_MEDIA_VIDEO"))
        assertFalse(requested.contains("android.permission.ACCESS_BACKGROUND_LOCATION"))

        // FileProvider must be registered with matching authority
        val providerAuthorities = pkgInfo.providers?.mapNotNull { it.authority }.orEmpty()
        assertTrue(providerAuthorities.contains("${context.packageName}.fileprovider"))
    }

    // -------------------------------------------------------------------------
    // 2. Room Database & Repository CRUD / Grouping Tests
    // -------------------------------------------------------------------------

    @Test
    fun repository_photoLifecycleAndCollectionsWorkCorrectly() = runTest {
        val photoFile = createSampleJpeg("orig.jpg", 320, 240)
        val watermarkedFile = createSampleJpeg("wm.jpg", 320, 240)

        val photoId = repository.savePhoto(
            PhotoRecord(
                originalPath = photoFile.absolutePath,
                watermarkedPath = watermarkedFile.absolutePath,
                latitude = 34.0837,
                longitude = 74.7973,
                city = "Srinagar",
                state = "Jammu & Kashmir",
                country = "India",
                locationName = "Dal Lake",
                capturedAtMillis = 1000L
            )
        )
        assertTrue(photoId > 0L)

        // Favorite toggle
        repository.setFavorite(photoId, true)
        assertTrue(repository.getPhoto(photoId)!!.isFavorite)

        // Collection create, assign, rename
        val colId = repository.createCollection("Kashmir Trip", "Winter shots")
        repository.assignPhotoToCollection(photoId, colId)
        val collections = repository.collections.first()
        assertEquals(1, collections.size)
        assertEquals("Kashmir Trip", collections.first().name)

        repository.renameCollection(collections.first(), "Kashmir 2026")
        assertEquals("Kashmir 2026", repository.collections.first().first().name)

        // Auto + manual grouping
        val groups = repository.placeGroups.first()
        assertEquals(2, groups.size)
        assertTrue(groups.any { it.isManualCollection && it.title == "Kashmir 2026" && it.photoCount == 1 })
        assertTrue(groups.any { !it.isManualCollection && it.title == "Srinagar" && it.photoCount == 1 })

        // Deleting collection clears foreign key on photo without deleting photo
        repository.deleteCollection(colId)
        assertNull(repository.getPhoto(photoId)?.collectionId)
        assertTrue(repository.collections.first().isEmpty())

        // Soft delete -> Trash -> Restore
        repository.softDeletePhoto(photoId)
        assertTrue(repository.activePhotos.first().isEmpty())
        assertEquals(1, repository.deletedPhotos.first().size)

        repository.restorePhoto(photoId)
        assertEquals(1, repository.activePhotos.first().size)
        assertTrue(repository.deletedPhotos.first().isEmpty())

        // Permanent delete removes DB record AND backing files
        val record = repository.getPhoto(photoId)!!
        repository.permanentlyDeletePhoto(record)
        assertNull(repository.getPhoto(photoId))
        assertFalse(photoFile.exists())
        assertFalse(watermarkedFile.exists())
    }

    // -------------------------------------------------------------------------
    // 3. EXIF Read/Write & Oriented Dimensions Tests
    // -------------------------------------------------------------------------

    @Test
    fun exifHelper_writesAndReadsGpsAltitudeAndOrientation() {
        val jpeg = createSampleJpeg("exif_pos.jpg", 800, 600)
        val loc = LocationSnapshot(
            latitude = 34.0837,
            longitude = 74.7973,
            altitudeMeters = 1585.0,
            accuracyMeters = 5f
        )
        assertTrue(ExifHelper.writeMetadata(jpeg, loc, fixedUtcMillis(), "UTC"))

        val read = ExifHelper.readMetadata(jpeg)
        assertNotNull(read.latitude)
        assertNotNull(read.longitude)
        assertEquals(34.0837, read.latitude!!, 0.001)
        assertEquals(74.7973, read.longitude!!, 0.001)
        assertNotNull(read.altitudeMeters)
        assertEquals(1585.0, read.altitudeMeters!!, 1.5)

        // Verify southern/western negative coordinates round-trip accurately
        val swJpeg = createSampleJpeg("exif_sw.jpg", 640, 480)
        val swLoc = LocationSnapshot(latitude = -33.8688, longitude = -70.6693, altitudeMeters = 570.0)
        assertTrue(ExifHelper.writeMetadata(swJpeg, swLoc, fixedUtcMillis(), "UTC"))
        val swRead = ExifHelper.readMetadata(swJpeg)
        assertEquals(-33.8688, swRead.latitude!!, 0.001)
        assertEquals(-70.6693, swRead.longitude!!, 0.001)

        // Verify readOrientedDimensions swaps W/H for rotated orientations
        val rotJpeg = createSampleJpeg("exif_rot.jpg", 800, 600)
        assertEquals(800 to 600, ExifHelper.readOrientedDimensions(rotJpeg))

        for (orientation in listOf(
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE
        )) {
            ExifInterface(rotJpeg.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            assertEquals("Orientation $orientation should swap W/H", 600 to 800, ExifHelper.readOrientedDimensions(rotJpeg))
        }
    }

    // -------------------------------------------------------------------------
    // 4. WatermarkRenderer Export Verification (Portrait/Landscape/Square/Small)
    // -------------------------------------------------------------------------

    @Test
    fun watermarkRenderer_exportsAllAspectRatiosWithoutModifyingOriginal() = runTest {
        val cases = listOf(
            Triple("portrait.jpg", 600, 900),
            Triple("landscape.jpg", 900, 600),
            Triple("square.jpg", 600, 600),
            Triple("small.jpg", 320, 240)
        )
        val snapshot = LocationSnapshot(
            latitude = 34.0837,
            longitude = 74.7973,
            altitudeMeters = 1585.0,
            accuracyMeters = 5f,
            locationName = "Dal Lake",
            city = "Srinagar",
            state = "Jammu & Kashmir",
            country = "India"
        )

        for ((name, width, height) in cases) {
            val origFile = createSampleJpeg("orig_$name", width, height, Color.rgb(60, 110, 160))
            val origBytesBefore = origFile.readBytes()
            val outFile = File(tempDir, "out_$name")

            val ok = WatermarkRenderer.renderToFile(
                context = context,
                sourceFile = origFile,
                outputFile = outFile,
                config = WatermarkConfig(),
                location = snapshot,
                capturedAtMillis = fixedUtcMillis(),
                timeZoneId = "UTC",
                qualityPercent = 92
            )

            assertTrue("Expected renderToFile success for $name", ok)
            assertTrue("Output file must exist and be non-empty for $name", outFile.exists() && outFile.length() > 0L)

            // Original must remain byte-for-byte unchanged (non-destructive)
            assertArrayEquals("Original file modified for $name", origBytesBefore, origFile.readBytes())

            // Exported JPEG must decode cleanly with preserved dimensions
            val decoded = BitmapFactory.decodeFile(outFile.absolutePath)
            assertNotNull("Decoded bitmap null for $name", decoded)
            assertEquals("Width mismatch for $name", width, decoded.width)
            assertEquals("Height mismatch for $name", height, decoded.height)

            // Bottom overlay region should differ visually from untouched top pixel color
            val topPixel = decoded.getPixel(width / 2, 10)
            val bottomSamplePixel = decoded.getPixel(width / 2, (height * 0.88).toInt())
            assertTrue(
                "Bottom GeoInfoOverlay region should darken/tint photo for $name",
                topPixel != bottomSamplePixel
            )
            decoded.recycle()

            // Exported copy should carry embedded GPS EXIF metadata
            val exif = ExifHelper.readMetadata(outFile)
            assertNotNull("Missing EXIF latitude on watermarked $name", exif.latitude)
            assertEquals(34.0837, exif.latitude!!, 0.001)
        }
    }

    // -------------------------------------------------------------------------
    // 5. PhotoStorageManager FileProvider URI Test
    // -------------------------------------------------------------------------

    @Test
    fun storageManager_createsFileProviderUriSafely() {
        val captureFile = storageManager.createCaptureFile()
        captureFile.writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()))
        val uri = storageManager.getShareableUri(captureFile)
        assertEquals("content", uri.scheme)
        assertEquals("${context.packageName}.fileprovider", uri.authority)
        assertTrue(captureFile.delete())
    }

    // -------------------------------------------------------------------------
    // 6. Compose UI Smoke & Contract Tests
    // -------------------------------------------------------------------------

    @Test
    fun welcomeScreen_displaysBrandAndFiresGetStarted() {
        var started = false
        composeTestRule.setContent {
            PinoraTheme {
                WelcomeScreen(onGetStarted = { started = true })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("PINORA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Capture. Locate. Remember.").assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_get_started_button").assertIsDisplayed().performClick()
        assertTrue(started)
    }

    @Test
    fun tutorialScreen_controlsRespondAndSkipFinishes() {
        var finished = false
        composeTestRule.setContent {
            PinoraTheme {
                TutorialScreen(isReplay = false, onFinish = { finished = true })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tutorial_sound_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tutorial_play_pause_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("tutorial_skip_button").assertIsDisplayed().performClick()
        assertTrue(finished)
    }

    @Test
    fun geoInfoOverlay_rendersLocationHierarchyAndHidesUnavailableFields() {
        composeTestRule.setContent {
            MaterialTheme {
                GeoInfoOverlay(
                    locationName = "Dal Lake",
                    city = "Srinagar",
                    state = "Jammu & Kashmir",
                    country = "India",
                    latitude = 34.0837,
                    longitude = 74.7973,
                    altitudeMeters = null,
                    accuracyMeters = 0f,
                    capturedAtMillis = fixedUtcMillis(),
                    timeZoneId = "UTC",
                    config = WatermarkConfig()
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Dal Lake").assertIsDisplayed()
        composeTestRule.onNodeWithText("Srinagar, Jammu & Kashmir, India").assertIsDisplayed()
        composeTestRule.onNodeWithText("LAT 34.0837° N").assertIsDisplayed()
        composeTestRule.onNodeWithText("LON 74.7973° E").assertIsDisplayed()
        composeTestRule.onNodeWithText("ALT 0 m").assertDoesNotExist()
        composeTestRule.onNodeWithText("GPS ACCURACY ±0 m").assertDoesNotExist()
    }

    @Test
    fun capturePreviewScreen_exposesTwoPrimaryActionsSaveAndShare() {
        val sampleFile = createSampleJpeg("preview.jpg", 400, 300)
        var saveClicks = 0
        var shareClicks = 0
        composeTestRule.setContent {
            PinoraTheme {
                CapturePreviewScreen(
                    pending = PendingCapture(
                        tempPhotoPath = sampleFile.absolutePath,
                        location = LocationSnapshot(
                            latitude = 34.0837,
                            longitude = 74.7973,
                            locationName = "Dal Lake",
                            city = "Srinagar",
                            country = "India"
                        ),
                        capturedAtMillis = fixedUtcMillis(),
                        timeZoneId = "UTC"
                    ),
                    isProcessing = false,
                    onSave = { saveClicks++ },
                    onShare = { shareClicks++ },
                    onRetake = {},
                    onCopyCoordinates = { _, _ -> },
                    onOpenInMaps = { _, _, _ -> },
                    onUpdateLocation = { _, _, _, _, _ -> },
                    onUpdateNotes = {},
                    onUpdateWatermark = { _, _ -> },
                    onOpenSavedPhotoDetails = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("preview_save_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("preview_share_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("preview_overflow_button").assertIsDisplayed()
        assertEquals(1, saveClicks)
        assertEquals(1, shareClicks)
    }

    @Test
    fun libraryScreen_emptyStateAndControlsRenderCleanly() {
        var sortToggled = false
        var viewToggled = false
        composeTestRule.setContent {
            PinoraTheme {
                LibraryScreen(
                    photos = emptyList(),
                    allActivePhotos = emptyList(),
                    uiState = LibraryUiState(),
                    onSelectFilter = {},
                    onSearchChange = {},
                    onSelectCountry = {},
                    onToggleSort = { sortToggled = true },
                    onToggleViewMode = { viewToggled = true },
                    onOpenPhoto = {},
                    onToggleFavorite = {},
                    onRestorePhoto = {},
                    onPermanentDelete = {},
                    onImportPhoto = {},
                    onOpenCamera = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("library_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_sort_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("library_view_toggle").assertIsDisplayed().performClick()
        assertTrue(sortToggled)
        assertTrue(viewToggled)
    }

    @Test
    fun placesScreen_emptyStateAndCreateFabDisplayed() {
        composeTestRule.setContent {
            PinoraTheme {
                PlacesScreen(
                    placeGroups = emptyList(),
                    collections = emptyList(),
                    onOpenPhoto = {},
                    onCreateCollection = { _, _ -> },
                    onRenameCollection = { _, _ -> },
                    onDeleteCollection = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("places_add_collection_fab").assertIsDisplayed()
    }

    @Test
    fun settingsScreen_opensPrivacyDialogAndTriggersReplayTutorial() {
        var replayed = false
        composeTestRule.setContent {
            PinoraTheme {
                SettingsScreen(
                    settings = AppSettings(),
                    storageUsageBytes = 1024L * 1024L,
                    onUpdateSettings = {},
                    onRefreshStorage = {},
                    onReplayTutorial = { replayed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
        val verticalScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeTestRule.onNode(verticalScroll)
            .performScrollToNode(hasTestTag("settings_replay_tutorial"))
        composeTestRule.onNodeWithTag("settings_replay_tutorial")
            .assertIsDisplayed()
            .performClick()
        assertTrue(replayed)

        composeTestRule.onNode(verticalScroll)
            .performScrollToNode(hasTestTag("settings_privacy_button"))
        composeTestRule.onNodeWithTag("settings_privacy_button")
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("PINORA Privacy Policy").assertIsDisplayed()
    }
}
