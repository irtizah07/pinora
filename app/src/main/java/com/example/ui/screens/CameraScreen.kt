package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.AppSettings
import com.example.data.model.AspectRatioOption
import com.example.data.model.DefaultLens
import com.example.data.model.LocationStatus
import com.example.data.model.PhotoRecord
import com.example.ui.components.GpsStatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkSurface
import com.example.ui.theme.PinoraDarkTextPrimary
import com.example.ui.theme.PinoraDarkTextSecondary
import com.example.ui.theme.PinoraYellow
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    settings: AppSettings,
    locationStatus: LocationStatus,
    latestPhoto: PhotoRecord?,
    isProcessingCapture: Boolean,
    createCaptureFile: () -> File,
    onStartLocation: () -> Unit,
    onRefreshLocation: () -> Unit,
    onPhotoCaptured: (File, String) -> Unit,
    onImportPhoto: (Uri) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val locGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locGranted) onStartLocation()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportPhoto(uri)
    }

    LaunchedEffect(Unit) {
        val permsToAsk = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
        if (permsToAsk.isNotEmpty()) {
            permissionLauncher.launch(permsToAsk.toTypedArray())
        } else {
            onStartLocation()
        }
    }

    var lensFacing by remember(settings.defaultLens) {
        mutableIntStateOf(
            if (settings.defaultLens == DefaultLens.FRONT) CameraSelector.LENS_FACING_FRONT
            else CameraSelector.LENS_FACING_BACK
        )
    }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showGrid by remember(settings.showGrid) { mutableStateOf(settings.showGrid) }
    var aspectRatio by remember(settings.defaultAspectRatio) { mutableStateOf(settings.defaultAspectRatio) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(4f) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var triggerShutterFlash by remember { mutableStateOf(false) }
    var isShutterPressed by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val cameraProviderRef = remember { arrayOfNulls<ProcessCameraProvider>(1) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val shutterSound = remember {
        runCatching { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { shutterSound?.release() }
    }

    LaunchedEffect(triggerShutterFlash) {
        if (triggerShutterFlash) {
            delay(130L)
            triggerShutterFlash = false
            isShutterPressed = false
        }
    }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1100L)
            focusPoint = null
        }
    }

    // Bind CameraX whenever camera permission, lens, or aspect ratio changes
    LaunchedEffect(hasCameraPermission, lensFacing, aspectRatio) {
        if (!hasCameraPermission) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                cameraProviderRef[0] = provider
                val ratioStrategy = when (aspectRatio) {
                    AspectRatioOption.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
                    else -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
                }
                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(ratioStrategy)
                    .build()

                val preview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(resolutionSelector)
                    .setFlashMode(flashMode)
                    .setJpegQuality(settings.imageQualityPercent.coerceIn(65, 100))
                    .build()

                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                provider.unbindAll()
                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                activeCamera = cam
                imageCapture = capture
                maxZoom = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 4f
                zoomRatio = 1f
                cameraError = null
            }.onFailure { err ->
                cameraError = err.localizedMessage ?: "Camera unavailable on this device"
            }
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(flashMode, imageCapture) {
        imageCapture?.flashMode = flashMode
    }

    DisposableEffect(context) {
        onDispose {
            runCatching {
                cameraProviderRef[0]?.unbindAll()
                cameraProviderRef[0] = null
            }
        }
    }

    // Pinch-to-zoom & tap-to-focus on viewfinder
    DisposableEffect(previewView, activeCamera) {
        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val cam = activeCamera ?: return false
                    val currentZoom = cam.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                    val target = (currentZoom * detector.scaleFactor).coerceIn(1f, maxZoom)
                    cam.cameraControl.setZoomRatio(target)
                    zoomRatio = target
                    return true
                }
            }
        )
        previewView.setOnTouchListener { v, event ->
            scaleDetector.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_UP && !scaleDetector.isInProgress) {
                v.performClick()
                val cam = activeCamera
                if (cam != null) {
                    val factory = previewView.meteringPointFactory
                    val point = factory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                    focusPoint = Offset(event.x, event.y)
                }
            }
            true
        }
        onDispose { previewView.setOnTouchListener(null) }
    }

    fun takePhoto() {
        val cap = imageCapture ?: return
        if (isProcessingCapture) return
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
        if (settings.captureSoundEnabled) {
            runCatching { shutterSound?.play(MediaActionSound.SHUTTER_CLICK) }
        }
        isShutterPressed = true
        triggerShutterFlash = true

        val outputFile = createCaptureFile()
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        cap.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onPhotoCaptured(outputFile, aspectRatio.label)
                }

                override fun onError(exception: ImageCaptureException) {
                    cameraError = "Capture failed: ${exception.localizedMessage ?: "try again"}"
                    isShutterPressed = false
                }
            }
        )
    }

    val cycleFlash = {
        flashMode = when (flashMode) {
            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
            else -> ImageCapture.FLASH_MODE_AUTO
        }
    }

    val cycleAspectRatio = {
        aspectRatio = when (aspectRatio) {
            AspectRatioOption.RATIO_4_3 -> AspectRatioOption.RATIO_16_9
            AspectRatioOption.RATIO_16_9 -> AspectRatioOption.RATIO_1_1
            AspectRatioOption.RATIO_1_1 -> AspectRatioOption.RATIO_4_3
        }
    }

    val toggleLens = {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PinoraDarkBg)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (!hasCameraPermission) {
            CameraPermissionFallback(
                onGrantPermission = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.CAMERA,
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onImportPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenLibrary = onOpenLibrary
            )
        } else {
            // Full-bleed live camera viewfinder
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                // Optional rule-of-thirds grid overlay
                if (showGrid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridColor = Color.White.copy(alpha = 0.22f)
                        val w3 = size.width / 3f
                        val h3 = size.height / 3f
                        drawLine(gridColor, Offset(w3, 0f), Offset(w3, size.height), 1.2f)
                        drawLine(gridColor, Offset(w3 * 2, 0f), Offset(w3 * 2, size.height), 1.2f)
                        drawLine(gridColor, Offset(0f, h3), Offset(size.width, h3), 1.2f)
                        drawLine(gridColor, Offset(0f, h3 * 2), Offset(size.width, h3 * 2), 1.2f)
                    }
                }

                // 1:1 framing mask when square ratio is selected
                if (aspectRatio == AspectRatioOption.RATIO_1_1) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val squareSize = size.minDimension
                        val maskColor = PinoraDarkBg.copy(alpha = 0.58f)
                        if (size.height > squareSize) {
                            val barH = (size.height - squareSize) / 2f
                            drawRect(maskColor, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, barH))
                            drawRect(maskColor, Offset(0f, size.height - barH), androidx.compose.ui.geometry.Size(size.width, barH))
                        } else if (size.width > squareSize) {
                            val barW = (size.width - squareSize) / 2f
                            drawRect(maskColor, Offset.Zero, androidx.compose.ui.geometry.Size(barW, size.height))
                            drawRect(maskColor, Offset(size.width - barW, 0f), androidx.compose.ui.geometry.Size(barW, size.height))
                        }
                    }
                }

                // Tap-to-focus yellow reticle
                focusPoint?.let { pt ->
                    val half = with(LocalDensity.current) { 30.dp.toPx() }
                    Canvas(
                        modifier = Modifier
                            .offset { IntOffset((pt.x - half).roundToInt(), (pt.y - half).roundToInt()) }
                            .size(60.dp)
                    ) {
                        drawCircle(
                            color = PinoraYellow,
                            radius = size.minDimension / 2f,
                            style = Stroke(width = 3f)
                        )
                        drawCircle(
                            color = PinoraYellow,
                            radius = 3.5f
                        )
                    }
                }

                // Shutter flash overlay
                AnimatedVisibility(
                    visible = triggerShutterFlash,
                    enter = fadeIn(tween(40)),
                    exit = fadeOut(tween(120))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.65f))
                    )
                }

                // Camera error banner if needed
                cameraError?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xD9151B26),
                        border = BorderStroke(1.dp, PinoraDarkBorder),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PinoraDarkTextPrimary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Text("Import photo instead", color = PinoraYellow)
                            }
                        }
                    }
                }

                if (isLandscape) {
                    // Landscape adaptive control rails
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GpsStatusPill(
                            status = locationStatus,
                            onClick = onRefreshLocation
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FlashButton(flashMode = flashMode, onClick = cycleFlash)
                            GridButton(showGrid = showGrid, onClick = { showGrid = !showGrid })
                            AspectRatioChip(label = aspectRatio.label, onClick = cycleAspectRatio)
                            SettingsIconButton(onClick = onOpenSettings)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GalleryShortcutButton(
                            latestPhoto = latestPhoto,
                            onClick = onOpenLibrary
                        )
                        ShutterButton(
                            isPressed = isShutterPressed,
                            isBusy = isProcessingCapture,
                            onClick = { takePhoto() }
                        )
                        SwitchCameraButton(onClick = toggleLens)
                    }
                } else {
                    // Portrait immersive overlay layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GpsStatusPill(
                                status = locationStatus,
                                onClick = onRefreshLocation,
                                modifier = Modifier.testTag("camera_gps_pill")
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xA80B0F17),
                                border = BorderStroke(1.dp, Color(0x55262F3F))
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    FlashButton(flashMode = flashMode, onClick = cycleFlash)
                                    GridButton(showGrid = showGrid, onClick = { showGrid = !showGrid })
                                    AspectRatioChip(label = aspectRatio.label, onClick = cycleAspectRatio)
                                    SettingsIconButton(onClick = onOpenSettings)
                                }
                            }
                        }

                        // Bottom controls section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Minimal live location overlay preview + zoom control
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MinimalLocationBadge(
                                    locationStatus = locationStatus,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                ZoomTogglePill(
                                    zoomRatio = zoomRatio,
                                    onSelectZoom = { target ->
                                        val clamped = target.coerceIn(1f, maxZoom)
                                        activeCamera?.cameraControl?.setZoomRatio(clamped)
                                        zoomRatio = clamped
                                    }
                                )
                            }

                            // Primary bottom shutter bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                GalleryShortcutButton(
                                    latestPhoto = latestPhoto,
                                    onClick = onOpenLibrary
                                )
                                ShutterButton(
                                    isPressed = isShutterPressed,
                                    isBusy = isProcessingCapture,
                                    onClick = { takePhoto() }
                                )
                                SwitchCameraButton(onClick = toggleLens)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionFallback(
    onGrantPermission: () -> Unit,
    onImportPhoto: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = PinoraYellow.copy(alpha = 0.14f),
            modifier = Modifier.size(84.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = PinoraYellow,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Camera Access Needed",
            style = MaterialTheme.typography.headlineMedium,
            color = PinoraDarkTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Allow camera and location access so PINORA can capture photos and stamp accurate coordinates.",
            style = MaterialTheme.typography.bodyLarge,
            color = PinoraDarkTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onGrantPermission,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PinoraYellow,
                contentColor = PinoraDarkBg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("camera_grant_permission_button")
        ) {
            Text("Enable Camera & GPS", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onImportPhoto,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PinoraDarkBorder)
            ) {
                Text("Import Photo", color = PinoraDarkTextPrimary)
            }
            OutlinedButton(
                onClick = onOpenLibrary,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PinoraDarkBorder)
            ) {
                Text("Open Library", color = PinoraDarkTextPrimary)
            }
        }
    }
}

@Composable
private fun FlashButton(flashMode: Int, onClick: () -> Unit) {
    val icon = when (flashMode) {
        ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
        ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
        else -> Icons.Rounded.FlashAuto
    }
    IconButton(onClick = onClick, modifier = Modifier.testTag("camera_flash_button")) {
        Icon(
            imageVector = icon,
            contentDescription = "Flash mode",
            tint = if (flashMode == ImageCapture.FLASH_MODE_ON) PinoraYellow else PinoraDarkTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun GridButton(showGrid: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.testTag("camera_grid_button")) {
        Icon(
            imageVector = if (showGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
            contentDescription = "Toggle grid",
            tint = if (showGrid) PinoraYellow else PinoraDarkTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsIconButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.testTag("camera_settings_button")) {
        Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "Camera settings",
            tint = PinoraDarkTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AspectRatioChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("camera_aspect_ratio_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = PinoraDarkTextPrimary
        )
    }
}

@Composable
private fun MinimalLocationBadge(
    locationStatus: LocationStatus,
    modifier: Modifier = Modifier
) {
    val label = when (locationStatus) {
        is LocationStatus.Locked -> locationStatus.snapshot.displayName
        LocationStatus.Searching -> "Detecting location…"
        LocationStatus.PermissionRequired -> "Location permission off"
        else -> "Capturing without GPS"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xAA0B0F17),
        border = BorderStroke(1.dp, Color(0x55262F3F)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = if (locationStatus is LocationStatus.Locked) PinoraYellow else PinoraDarkTextSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PinoraDarkTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ZoomTogglePill(
    zoomRatio: Float,
    onSelectZoom: (Float) -> Unit
) {
    val isZoomed = zoomRatio >= 1.7f
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xAA0B0F17),
        border = BorderStroke(1.dp, Color(0x55262F3F))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelectZoom(1f) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1x",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = if (!isZoomed) PinoraYellow else PinoraDarkTextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onSelectZoom(2f) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isZoomed) String.format(java.util.Locale.US, "%.1fx", zoomRatio) else "2x",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = if (isZoomed) PinoraYellow else PinoraDarkTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(
    isPressed: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "shutter_scale"
    )
    Box(
        modifier = Modifier
            .size(78.dp)
            .scale(scale)
            .clip(CircleShape)
            .border(3.5.dp, PinoraYellow, CircleShape)
            .clickable(enabled = !isBusy, onClick = onClick)
            .testTag("camera_shutter_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (isBusy) PinoraDarkSurface else Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = PinoraYellow,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun GalleryShortcutButton(
    latestPhoto: PhotoRecord?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xB8151B26),
        border = BorderStroke(1.dp, Color(0x99262F3F)),
        modifier = Modifier
            .size(52.dp)
            .testTag("camera_gallery_button")
    ) {
        if (latestPhoto != null) {
            AsyncImage(
                model = File(latestPhoto.originalPath),
                contentDescription = "Open photo library",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Open photo library",
                    tint = PinoraDarkTextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun SwitchCameraButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0xB8151B26),
        border = BorderStroke(1.dp, Color(0x99262F3F)),
        modifier = Modifier
            .size(52.dp)
            .testTag("camera_switch_button")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Cameraswitch,
                contentDescription = "Switch camera",
                tint = PinoraDarkTextPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
