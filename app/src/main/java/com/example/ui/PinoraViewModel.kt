package com.example.ui

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PinoraDatabase
import com.example.data.local.SettingsRepository
import com.example.data.location.LocationService
import com.example.data.media.ExifHelper
import com.example.data.media.PhotoStorageManager
import com.example.data.media.WatermarkRenderer
import com.example.data.model.AppSettings
import com.example.data.model.LibraryFilter
import com.example.data.model.LibraryViewMode
import com.example.data.model.LocationSnapshot
import com.example.data.model.LocationStatus
import com.example.data.model.PendingCapture
import com.example.data.model.PhotoRecord
import com.example.data.model.PlaceCollection
import com.example.data.model.PlaceGroup
import com.example.data.model.SortOrder
import com.example.data.model.WatermarkConfig
import com.example.data.repository.PhotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.TimeZone

data class LibraryUiState(
    val filter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val selectedCountry: String? = null,
    val selectedCity: String? = null,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID
)

sealed interface PinoraEvent {
    data class Message(val text: String) : PinoraEvent
    data class SavedToGallery(val photoId: Long, val galleryUri: String?, val filePath: String) : PinoraEvent
}

class PinoraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PinoraDatabase.getInstance(application)
    val storageManager = PhotoStorageManager(application)
    val locationService = LocationService(application)
    private val settingsRepo = SettingsRepository(application)
    private val photoRepo = PhotoRepository(
        photoDao = database.photoDao(),
        collectionDao = database.collectionDao(),
        storageManager = storageManager
    )

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val activePhotos: StateFlow<List<PhotoRecord>> = photoRepo.activePhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deletedPhotos: StateFlow<List<PhotoRecord>> = photoRepo.deletedPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collections: StateFlow<List<PlaceCollection>> = photoRepo.collections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val placeGroups: StateFlow<List<PlaceGroup>> = photoRepo.placeGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _locationStatus = MutableStateFlow<LocationStatus>(LocationStatus.Idle)
    val locationStatus: StateFlow<LocationStatus> = _locationStatus.asStateFlow()

    private val _pendingCapture = MutableStateFlow<PendingCapture?>(null)
    val pendingCapture: StateFlow<PendingCapture?> = _pendingCapture.asStateFlow()

    private val _isProcessingCapture = MutableStateFlow(false)
    val isProcessingCapture: StateFlow<Boolean> = _isProcessingCapture.asStateFlow()

    private val _libraryState = MutableStateFlow(LibraryUiState())
    val libraryState: StateFlow<LibraryUiState> = _libraryState.asStateFlow()

    private val _storageUsageBytes = MutableStateFlow(0L)
    val storageUsageBytes: StateFlow<Long> = _storageUsageBytes.asStateFlow()

    private val _events = MutableSharedFlow<PinoraEvent>()
    val events: SharedFlow<PinoraEvent> = _events.asSharedFlow()

    private var locationJob: Job? = null
    private var lastReverseGeocodeCoord: Pair<Double, Double>? = null

    val filteredPhotos: StateFlow<List<PhotoRecord>> = combine(
        activePhotos,
        deletedPhotos,
        _libraryState
    ) { active, deleted, ui ->
        val base = when (ui.filter) {
            LibraryFilter.ALL -> active
            LibraryFilter.RECENT -> active.take(24)
            LibraryFilter.LOCATED -> active.filter { it.hasLocation }
            LibraryFilter.FAVORITES -> active.filter { it.isFavorite }
            LibraryFilter.UNTAGGED -> active.filter { !it.hasLocation }
            LibraryFilter.TRASH -> deleted
        }

        val q = ui.searchQuery.trim().lowercase()
        val searched = base.filter { photo ->
            val matchesQuery = q.isEmpty() ||
                photo.displayPlace.lowercase().contains(q) ||
                (photo.city?.lowercase()?.contains(q) == true) ||
                (photo.state?.lowercase()?.contains(q) == true) ||
                (photo.country?.lowercase()?.contains(q) == true) ||
                photo.formattedDate.lowercase().contains(q) ||
                photo.notes.lowercase().contains(q)
            val matchesCountry = ui.selectedCountry == null || photo.country == ui.selectedCountry
            val matchesCity = ui.selectedCity == null || photo.city == ui.selectedCity
            matchesQuery && matchesCountry && matchesCity
        }

        when (ui.sortOrder) {
            SortOrder.NEWEST -> searched.sortedByDescending { it.capturedAtMillis }
            SortOrder.OLDEST -> searched.sortedBy { it.capturedAtMillis }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            settingsRepo.settingsFlow.first()
            _settingsLoaded.value = true
            refreshStorageUsage()
        }
    }

    fun startLocationTracking() {
        if (locationJob?.isActive == true) return
        if (!locationService.hasLocationPermission()) {
            _locationStatus.value = LocationStatus.PermissionRequired
            return
        }
        locationJob = viewModelScope.launch {
            val reverseEnabled = settings.value.reverseGeocodingEnabled
            locationService.observeLocationUpdates(reverseEnabled).collect { status ->
                if (status is LocationStatus.Locked) {
                    val snap = status.snapshot
                    val prev = lastReverseGeocodeCoord
                    val needsGeocode = reverseEnabled && (
                        prev == null ||
                            snap.locationName.isNullOrBlank() ||
                            kotlin.math.abs(prev.first - snap.latitude) > 0.0005 ||
                            kotlin.math.abs(prev.second - snap.longitude) > 0.0005
                        )
                    if (needsGeocode) {
                        val requestCoord = snap.latitude to snap.longitude
                        lastReverseGeocodeCoord = requestCoord
                        _locationStatus.value = LocationStatus.Locked(
                            snap.copy(
                                locationName = null,
                                city = null,
                                state = null,
                                country = null
                            )
                        )
                        launch {
                            val geo = locationService.reverseGeocode(snap.latitude, snap.longitude)
                            if (geo != null && lastReverseGeocodeCoord == requestCoord) {
                                _locationStatus.value = LocationStatus.Locked(
                                    snap.copy(
                                        locationName = geo.locationName,
                                        city = geo.city,
                                        state = geo.state,
                                        country = geo.country
                                    )
                                )
                            }
                        }
                    } else {
                        val existing = (_locationStatus.value as? LocationStatus.Locked)?.snapshot
                        _locationStatus.value = LocationStatus.Locked(
                            snap.copy(
                                locationName = snap.locationName ?: existing?.locationName,
                                city = snap.city ?: existing?.city,
                                state = snap.state ?: existing?.state,
                                country = snap.country ?: existing?.country
                            )
                        )
                    }
                } else {
                    _locationStatus.value = status
                }
            }
        }
    }

    fun stopLocationTracking() {
        locationJob?.cancel()
        locationJob = null
    }

    fun refreshLocationNow() {
        stopLocationTracking()
        lastReverseGeocodeCoord = null
        startLocationTracking()
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepo.setOnboardingCompleted()
        }
    }

    fun markTutorialSeen() {
        viewModelScope.launch {
            settingsRepo.setTutorialSeen()
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsRepo.updateSettings(transform)
        }
    }

    fun onPhotoCaptured(file: File, aspectRatioLabel: String, onReady: () -> Unit) {
        viewModelScope.launch {
            _isProcessingCapture.value = true
            val currentSettings = settings.value
            val capturedAt = System.currentTimeMillis()
            val tzId = TimeZone.getDefault().id

            // Prefer fresh GPS fix; only use cached snapshot if genuinely fresh
            val freshSnapshot: LocationSnapshot? = if (currentSettings.autoGeotagEnabled) {
                val activeSnap = (_locationStatus.value as? LocationStatus.Locked)?.snapshot
                val isActiveFresh = activeSnap != null &&
                    activeSnap.isFresh &&
                    (System.currentTimeMillis() - activeSnap.timestampMillis) < 90_000L
                if (isActiveFresh && !activeSnap.locationName.isNullOrBlank()) {
                    activeSnap
                } else {
                    locationService.getFreshLocation(currentSettings.reverseGeocodingEnabled)
                        ?: if (isActiveFresh) activeSnap else null
                }
            } else null

            val exifEmbedded = withContext(Dispatchers.IO) {
                ExifHelper.writeMetadata(file, freshSnapshot, capturedAt, tzId)
            }
            val bounds = withContext(Dispatchers.IO) {
                ExifHelper.readOrientedDimensions(file)
            }

            val defaultWm = WatermarkConfig(
                style = currentSettings.defaultWatermarkStyle,
                position = currentSettings.defaultWatermarkPosition,
                showCoordinates = currentSettings.watermarkShowCoords,
                showAltitude = currentSettings.watermarkShowAltitude,
                showAccuracy = currentSettings.watermarkShowAccuracy
            )

            _pendingCapture.value = PendingCapture(
                tempPhotoPath = file.absolutePath,
                location = freshSnapshot,
                capturedAtMillis = capturedAt,
                timeZoneId = tzId,
                widthPx = bounds.first,
                heightPx = bounds.second,
                fileSizeBytes = file.length(),
                aspectRatioLabel = aspectRatioLabel,
                exifEmbedded = exifEmbedded,
                applyWatermarkOnSave = freshSnapshot != null && currentSettings.exportWatermarkedByDefault,
                watermarkConfig = defaultWm
            )
            _isProcessingCapture.value = false
            onReady()
        }
    }

    fun importPhotoFromPicker(uri: Uri, onReady: () -> Unit) {
        viewModelScope.launch {
            _isProcessingCapture.value = true
            val copied = storageManager.copyImportedPhoto(uri)
            if (copied == null) {
                _isProcessingCapture.value = false
                _events.emit(PinoraEvent.Message("Could not import selected photo"))
                return@launch
            }
            val exif = withContext(Dispatchers.IO) { ExifHelper.readMetadata(copied) }
            val currentSettings = settings.value
            val importedLocation = if (exif.latitude != null && exif.longitude != null) {
                val geo = if (currentSettings.reverseGeocodingEnabled) {
                    locationService.reverseGeocode(exif.latitude, exif.longitude)
                } else null
                LocationSnapshot(
                    latitude = exif.latitude,
                    longitude = exif.longitude,
                    altitudeMeters = exif.altitudeMeters,
                    timestampMillis = exif.capturedAtMillis ?: System.currentTimeMillis(),
                    timeZoneId = TimeZone.getDefault().id,
                    locationName = geo?.locationName,
                    city = geo?.city,
                    state = geo?.state,
                    country = geo?.country,
                    isFresh = true
                )
            } else {
                null
            }

            val bounds = withContext(Dispatchers.IO) {
                ExifHelper.readOrientedDimensions(copied)
            }

            _pendingCapture.value = PendingCapture(
                tempPhotoPath = copied.absolutePath,
                location = importedLocation,
                capturedAtMillis = exif.capturedAtMillis ?: System.currentTimeMillis(),
                timeZoneId = TimeZone.getDefault().id,
                widthPx = if (bounds.first > 0) bounds.first else exif.widthPx,
                heightPx = if (bounds.second > 0) bounds.second else exif.heightPx,
                fileSizeBytes = copied.length(),
                aspectRatioLabel = "Imported",
                exifEmbedded = importedLocation != null,
                applyWatermarkOnSave = importedLocation != null && currentSettings.exportWatermarkedByDefault,
                watermarkConfig = WatermarkConfig(
                    style = currentSettings.defaultWatermarkStyle,
                    position = currentSettings.defaultWatermarkPosition,
                    showCoordinates = currentSettings.watermarkShowCoords,
                    showAltitude = currentSettings.watermarkShowAltitude,
                    showAccuracy = currentSettings.watermarkShowAccuracy
                )
            )
            _isProcessingCapture.value = false
            onReady()
        }
    }

    fun updatePendingWatermark(config: WatermarkConfig, applyOnSave: Boolean) {
        val current = _pendingCapture.value ?: return
        _pendingCapture.value = current.copy(
            watermarkConfig = config,
            applyWatermarkOnSave = applyOnSave
        )
    }

    fun updatePendingLocation(
        locationName: String,
        city: String,
        country: String,
        latitude: Double?,
        longitude: Double?
    ) {
        val current = _pendingCapture.value ?: return
        val newSnap = if (latitude != null && longitude != null) {
            LocationSnapshot(
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = current.location?.altitudeMeters,
                accuracyMeters = current.location?.accuracyMeters,
                timestampMillis = current.capturedAtMillis,
                timeZoneId = current.timeZoneId,
                locationName = locationName.trim().ifBlank { null },
                city = city.trim().ifBlank { null },
                state = current.location?.state,
                country = country.trim().ifBlank { null },
                isFresh = true
            )
        } else {
            current.location?.copy(
                locationName = locationName.trim().ifBlank { null },
                city = city.trim().ifBlank { null },
                country = country.trim().ifBlank { null }
            )
        }
        viewModelScope.launch {
            val embedded = withContext(Dispatchers.IO) {
                ExifHelper.writeMetadata(
                    File(current.tempPhotoPath),
                    newSnap,
                    current.capturedAtMillis,
                    current.timeZoneId
                )
            }
            _pendingCapture.value = current.copy(location = newSnap, exifEmbedded = embedded)
        }
    }

    fun updatePendingNotes(notes: String) {
        val current = _pendingCapture.value ?: return
        _pendingCapture.value = current.copy(notes = notes)
    }

    fun savePendingCapture() {
        val pending = _pendingCapture.value ?: return
        if (_isProcessingCapture.value) return
        if (pending.savedToGallery && pending.savedPhotoId != null) {
            viewModelScope.launch {
                _events.emit(PinoraEvent.Message("Already saved to PINORA & Gallery"))
            }
            return
        }

        viewModelScope.launch {
            _isProcessingCapture.value = true
            val originalFile = File(pending.tempPhotoPath)
            if (!originalFile.exists() || originalFile.length() <= 0L) {
                _isProcessingCapture.value = false
                _events.emit(PinoraEvent.Message("Capture file missing or empty. Please retake the photo."))
                return@launch
            }
            var watermarkedPath: String? = null
            if (pending.applyWatermarkOnSave) {
                val outFile = storageManager.createWatermarkedFile()
                val ok = WatermarkRenderer.renderToFile(
                    context = getApplication(),
                    sourceFile = originalFile,
                    outputFile = outFile,
                    config = pending.watermarkConfig,
                    location = pending.location,
                    capturedAtMillis = pending.capturedAtMillis,
                    timeZoneId = pending.timeZoneId,
                    qualityPercent = settings.value.imageQualityPercent
                )
                if (ok) watermarkedPath = outFile.absolutePath
            }

            val fileForGallery = watermarkedPath?.let { File(it) } ?: originalFile
            val galleryUri = storageManager.saveToGallery(fileForGallery)

            val record = PhotoRecord(
                id = pending.savedPhotoId ?: 0L,
                originalPath = pending.tempPhotoPath,
                watermarkedPath = watermarkedPath,
                galleryUri = galleryUri?.toString(),
                latitude = pending.location?.latitude,
                longitude = pending.location?.longitude,
                altitudeMeters = pending.location?.altitudeMeters,
                accuracyMeters = pending.location?.accuracyMeters,
                capturedAtMillis = pending.capturedAtMillis,
                timeZoneId = pending.timeZoneId,
                locationName = pending.location?.locationName,
                city = pending.location?.city,
                state = pending.location?.state,
                country = pending.location?.country,
                notes = pending.notes,
                widthPx = pending.widthPx,
                heightPx = pending.heightPx,
                fileSizeBytes = originalFile.length(),
                exifEmbedded = pending.exifEmbedded,
                aspectRatioLabel = pending.aspectRatioLabel
            )
            val savedId = photoRepo.savePhoto(record)
            _pendingCapture.value = pending.copy(
                watermarkedPreviewPath = watermarkedPath,
                savedPhotoId = savedId,
                savedToGallery = galleryUri != null
            )
            _isProcessingCapture.value = false
            refreshStorageUsage()
            _events.emit(
                PinoraEvent.SavedToGallery(
                    photoId = savedId,
                    galleryUri = galleryUri?.toString(),
                    filePath = fileForGallery.absolutePath
                )
            )
        }
    }

    fun sharePendingCapture() {
        val pending = _pendingCapture.value ?: return
        viewModelScope.launch {
            val fileToShare = if (pending.applyWatermarkOnSave) {
                val existing = pending.watermarkedPreviewPath?.let { File(it) }?.takeIf { it.exists() }
                if (existing != null) existing
                else {
                    val out = storageManager.createWatermarkedFile("PINORA_SHARE")
                    val ok = WatermarkRenderer.renderToFile(
                        context = getApplication(),
                        sourceFile = File(pending.tempPhotoPath),
                        outputFile = out,
                        config = pending.watermarkConfig,
                        location = pending.location,
                        capturedAtMillis = pending.capturedAtMillis,
                        timeZoneId = pending.timeZoneId,
                        qualityPercent = settings.value.imageQualityPercent
                    )
                    if (ok) {
                        _pendingCapture.value = pending.copy(watermarkedPreviewPath = out.absolutePath)
                        out
                    } else File(pending.tempPhotoPath)
                }
            } else {
                File(pending.tempPhotoPath)
            }

            val tmpRecord = PhotoRecord(
                originalPath = fileToShare.absolutePath,
                locationName = pending.location?.locationName,
                city = pending.location?.city,
                country = pending.location?.country,
                latitude = pending.location?.latitude,
                longitude = pending.location?.longitude,
                capturedAtMillis = pending.capturedAtMillis,
                timeZoneId = pending.timeZoneId
            )
            storageManager.sharePhoto(
                file = fileToShare,
                placeLabel = tmpRecord.displayPlace,
                latitude = pending.location?.latitude,
                longitude = pending.location?.longitude,
                dateLabel = tmpRecord.formattedDateTime
            )
        }
    }

    fun discardPendingCaptureIfUnsaved() {
        val pending = _pendingCapture.value ?: return
        if (pending.savedPhotoId == null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { File(pending.tempPhotoPath).delete() }
                pending.watermarkedPreviewPath?.let { runCatching { File(it).delete() } }
            }
        }
        _pendingCapture.value = null
    }

    fun clearPendingCapture() {
        _pendingCapture.value = null
    }

    fun observePhoto(id: Long) = photoRepo.observePhoto(id)

    fun toggleFavorite(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepo.setFavorite(record.id, !record.isFavorite)
        }
    }

    fun updatePhotoDetails(
        record: PhotoRecord,
        locationName: String,
        city: String,
        state: String,
        country: String,
        notes: String,
        latitude: Double?,
        longitude: Double?
    ) {
        viewModelScope.launch {
            val updated = record.copy(
                locationName = locationName.trim().ifBlank { null },
                city = city.trim().ifBlank { null },
                state = state.trim().ifBlank { null },
                country = country.trim().ifBlank { null },
                notes = notes.trim(),
                latitude = latitude,
                longitude = longitude
            )
            val snap = if (latitude != null && longitude != null) {
                LocationSnapshot(
                    latitude = latitude,
                    longitude = longitude,
                    altitudeMeters = record.altitudeMeters,
                    accuracyMeters = record.accuracyMeters,
                    timestampMillis = record.capturedAtMillis,
                    timeZoneId = record.timeZoneId,
                    locationName = updated.locationName,
                    city = updated.city,
                    state = updated.state,
                    country = updated.country
                )
            } else null
            val exifOk = withContext(Dispatchers.IO) {
                ExifHelper.writeMetadata(
                    File(record.originalPath),
                    snap,
                    record.capturedAtMillis,
                    record.timeZoneId
                )
            }
            photoRepo.updatePhoto(updated.copy(exifEmbedded = exifOk))
            _events.emit(PinoraEvent.Message("Photo details updated"))
        }
    }

    fun generateWatermarkForRecord(record: PhotoRecord, config: WatermarkConfig) {
        viewModelScope.launch {
            _isProcessingCapture.value = true
            val out = storageManager.createWatermarkedFile("PINORA_${record.id}")
            val ok = WatermarkRenderer.renderForRecord(
                context = getApplication(),
                record = record,
                outputFile = out,
                config = config,
                qualityPercent = settings.value.imageQualityPercent
            )
            if (ok) {
                photoRepo.updatePhoto(record.copy(watermarkedPath = out.absolutePath))
                refreshStorageUsage()
                _events.emit(PinoraEvent.Message("Watermarked version saved separately"))
            } else {
                _events.emit(PinoraEvent.Message("Could not render watermark"))
            }
            _isProcessingCapture.value = false
        }
    }

    fun exportRecordToGallery(record: PhotoRecord, exportWatermarked: Boolean) {
        viewModelScope.launch {
            val file = if (exportWatermarked && !record.watermarkedPath.isNullOrBlank()) {
                File(record.watermarkedPath)
            } else {
                File(record.originalPath)
            }
            val uri = storageManager.saveToGallery(file)
            if (uri != null) {
                if (!exportWatermarked) {
                    photoRepo.updatePhoto(record.copy(galleryUri = uri.toString()))
                }
                _events.emit(PinoraEvent.Message("Exported to Pictures/PINORA"))
            } else {
                _events.emit(PinoraEvent.Message("Export failed"))
            }
        }
    }

    fun softDeletePhoto(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepo.softDeletePhoto(record.id)
            _events.emit(PinoraEvent.Message("Moved to Trash"))
        }
    }

    fun restorePhoto(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepo.restorePhoto(record.id)
            _events.emit(PinoraEvent.Message("Photo restored"))
        }
    }

    fun permanentlyDeletePhoto(record: PhotoRecord) {
        viewModelScope.launch {
            photoRepo.permanentlyDeletePhoto(record)
            refreshStorageUsage()
            _events.emit(PinoraEvent.Message("Photo permanently deleted"))
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _libraryState.value = _libraryState.value.copy(filter = filter)
    }

    fun setLibrarySearch(query: String) {
        _libraryState.value = _libraryState.value.copy(searchQuery = query)
    }

    fun setLibraryCountry(country: String?) {
        _libraryState.value = _libraryState.value.copy(selectedCountry = country, selectedCity = null)
    }

    fun setLibraryCity(city: String?) {
        _libraryState.value = _libraryState.value.copy(selectedCity = city)
    }

    fun setLibrarySort(sortOrder: SortOrder) {
        _libraryState.value = _libraryState.value.copy(sortOrder = sortOrder)
    }

    fun toggleLibraryViewMode() {
        val next = if (_libraryState.value.viewMode == LibraryViewMode.GRID) {
            LibraryViewMode.LIST
        } else {
            LibraryViewMode.GRID
        }
        _libraryState.value = _libraryState.value.copy(viewMode = next)
    }

    fun createCollection(name: String, description: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            photoRepo.createCollection(name, description)
            _events.emit(PinoraEvent.Message("Collection created"))
        }
    }

    fun renameCollection(collection: PlaceCollection, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            photoRepo.renameCollection(collection, newName)
            _events.emit(PinoraEvent.Message("Collection renamed"))
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            photoRepo.deleteCollection(collectionId)
            _events.emit(PinoraEvent.Message("Collection removed"))
        }
    }

    fun assignPhotoToCollection(photoId: Long, collectionId: Long?) {
        viewModelScope.launch {
            photoRepo.assignPhotoToCollection(photoId, collectionId)
            _events.emit(PinoraEvent.Message("Collection updated"))
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            _storageUsageBytes.value = storageManager.computeStorageBytes()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopLocationTracking()
    }
}
