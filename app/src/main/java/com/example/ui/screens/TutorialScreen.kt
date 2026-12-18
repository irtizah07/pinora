package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PinoraAmber
import com.example.ui.theme.PinoraDarkBg
import com.example.ui.theme.PinoraDarkBorder
import com.example.ui.theme.PinoraDarkSurface
import com.example.ui.theme.PinoraDarkTextPrimary
import com.example.ui.theme.PinoraDarkTextSecondary
import com.example.ui.theme.PinoraGreen
import com.example.ui.theme.PinoraYellow
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.delay

private const val TOTAL_DURATION_MS = 24_000L
private const val SCENE_COUNT = 7 // 6 scenes + end card

private data class TutorialSceneMeta(
    val title: String,
    val caption: String,
    val startMs: Long,
    val endMs: Long
)

private val TUTORIAL_SCENES = listOf(
    TutorialSceneMeta("1 · Open Camera", "PINORA launches straight into the camera viewfinder.", 0L, 3_500L),
    TutorialSceneMeta("2 · Capture Moment", "Tap the shutter for an instant crisp photograph.", 3_500L, 7_000L),
    TutorialSceneMeta("3 · Locate Automatically", "Live GPS coordinates and place name lock on in the background.", 7_000L, 10_800L),
    TutorialSceneMeta("4 · Photo Preview", "See your photo with location, timestamp, and accuracy.", 10_800L, 14_500L),
    TutorialSceneMeta("5 · Save or Share", "Two effortless actions: SAVE to device or SHARE anywhere.", 14_500L, 18_000L),
    TutorialSceneMeta("6 · Map Explorer", "Revisit every captured memory pinned on your interactive map.", 18_000L, 21_500L),
    TutorialSceneMeta("PINORA", "Every photo has a place.", 21_500L, TOTAL_DURATION_MS)
)

@Composable
fun TutorialScreen(
    isReplay: Boolean = false,
    onFinish: () -> Unit
) {
    BackHandler { onFinish() }

    var elapsedMs by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var soundEnabled by remember { mutableStateOf(false) }
    var lastSceneIndex by remember { mutableIntStateOf(-1) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 25) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying && elapsedMs < TOTAL_DURATION_MS) {
            delay(50L)
            elapsedMs = (elapsedMs + 50L).coerceAtMost(TOTAL_DURATION_MS)
        }
        if (elapsedMs >= TOTAL_DURATION_MS) {
            isPlaying = false
        }
    }

    val sceneIndex = TUTORIAL_SCENES.indexOfFirst { elapsedMs < it.endMs }
        .takeIf { it >= 0 } ?: (SCENE_COUNT - 1)
    val scene = TUTORIAL_SCENES[sceneIndex]
    val sceneProgress = ((elapsedMs - scene.startMs).toFloat() / (scene.endMs - scene.startMs).coerceAtLeast(1L))
        .coerceIn(0f, 1f)
    val overallProgress = (elapsedMs.toFloat() / TOTAL_DURATION_MS).coerceIn(0f, 1f)

    LaunchedEffect(sceneIndex, soundEnabled) {
        if (soundEnabled && sceneIndex != lastSceneIndex && isPlaying) {
            val tone = if (sceneIndex == 1) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK
            runCatching { toneGenerator?.startTone(tone, 90) }
        }
        lastSceneIndex = sceneIndex
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PinoraDarkBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: scene indicator, sound, skip
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isReplay) "WALKTHROUGH REPLAY" else "QUICK TOUR",
                        style = MaterialTheme.typography.labelSmall,
                        color = PinoraYellow,
                        letterSpacing = 1.4.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { soundEnabled = !soundEnabled },
                            modifier = Modifier.testTag("tutorial_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = if (soundEnabled) "Mute sound" else "Enable sound",
                                tint = PinoraDarkTextSecondary
                            )
                        }
                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("tutorial_skip_button")
                        ) {
                            Text(
                                text = "Skip",
                                color = PinoraDarkTextPrimary,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Segmented scene progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TUTORIAL_SCENES.forEachIndexed { idx, _ ->
                        val p = when {
                            idx < sceneIndex -> 1f
                            idx == sceneIndex -> sceneProgress
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { p },
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = PinoraYellow,
                            trackColor = PinoraDarkBorder
                        )
                    }
                }
            }

            // Center animated walkthrough viewport
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PinoraDarkSurface,
                border = BorderStroke(1.dp, PinoraDarkBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .weight(1f, fill = false)
                    .padding(vertical = 20.dp)
                    .height(380.dp)
            ) {
                AnimatedContent(
                    targetState = sceneIndex,
                    transitionSpec = {
                        (fadeIn(tween(320)) + scaleIn(initialScale = 0.96f, animationSpec = tween(320)))
                            .togetherWith(fadeOut(tween(240)))
                    },
                    label = "tutorial_scene"
                ) { idx ->
                    TutorialSceneCanvas(sceneIndex = idx, progress = sceneProgress)
                }
            }

            // Captions + playback controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (sceneIndex == 6) PinoraYellow else PinoraDarkTextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = scene.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PinoraDarkTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (elapsedMs >= TOTAL_DURATION_MS) {
                                    elapsedMs = 0L
                                    isPlaying = true
                                } else {
                                    isPlaying = !isPlaying
                                }
                            },
                            modifier = Modifier.testTag("tutorial_play_pause_button")
                        ) {
                            Icon(
                                imageVector = when {
                                    elapsedMs >= TOTAL_DURATION_MS -> Icons.Rounded.Replay
                                    isPlaying -> Icons.Rounded.Pause
                                    else -> Icons.Rounded.PlayArrow
                                },
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = PinoraYellow
                            )
                        }
                        Text(
                            text = "${(elapsedMs / 1000)}s / ${(TOTAL_DURATION_MS / 1000)}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = PinoraDarkTextSecondary
                        )
                    }

                    Button(
                        onClick = onFinish,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (overallProgress > 0.85f) PinoraYellow else PinoraDarkSurface,
                            contentColor = if (overallProgress > 0.85f) PinoraDarkBg else PinoraDarkTextPrimary
                        ),
                        border = if (overallProgress > 0.85f) null else BorderStroke(1.dp, PinoraDarkBorder),
                        modifier = Modifier.testTag("tutorial_done_button")
                    ) {
                        Text(
                            text = if (isReplay) "CLOSE" else if (overallProgress > 0.85f) "OPEN CAMERA" else "CONTINUE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialSceneCanvas(sceneIndex: Int, progress: Float) {
    val flashAlpha by animateFloatAsState(
        targetValue = if (sceneIndex == 1 && progress in 0.25f..0.48f) 0.85f else 0f,
        animationSpec = tween(140),
        label = "shutter_flash"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF101622), Color(0xFF0B0F17))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        when (sceneIndex) {
            0 -> {
                // Scene 1: Opening PINORA & entering camera
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pinora_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = PinoraYellow,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Entering Camera",
                            style = MaterialTheme.typography.titleMedium,
                            color = PinoraDarkTextPrimary
                        )
                    }
                }
            }
            1 -> {
                // Scene 2: Taking a photograph with viewfinder grid & shutter animation
                Canvas(modifier = Modifier.fillMaxSize().padding(28.dp)) {
                    val frameW = size.width
                    val frameH = size.height * 0.72f
                    val top = 16f
                    drawRoundRect(
                        color = Color(0xFF1C2433),
                        topLeft = Offset(0f, top),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(24f, 24f)
                    )
                    // Rule of thirds
                    val thirdW = frameW / 3f
                    val thirdH = frameH / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = PinoraDarkTextSecondary.copy(alpha = 0.25f),
                            start = Offset(thirdW * i, top),
                            end = Offset(thirdW * i, top + frameH),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = PinoraDarkTextSecondary.copy(alpha = 0.25f),
                            start = Offset(0f, top + thirdH * i),
                            end = Offset(frameW, top + thirdH * i),
                            strokeWidth = 1.5f
                        )
                    }
                    // Mountain silhouette
                    val mountain = Path().apply {
                        moveTo(20f, top + frameH - 18f)
                        lineTo(frameW * 0.32f, top + frameH * 0.42f)
                        lineTo(frameW * 0.56f, top + frameH * 0.68f)
                        lineTo(frameW * 0.76f, top + frameH * 0.30f)
                        lineTo(frameW - 20f, top + frameH - 18f)
                        close()
                    }
                    drawPath(mountain, color = Color(0xFF283448))
                    // Shutter button pulsing
                    val shutterCenter = Offset(frameW / 2f, size.height - 28f)
                    val scale = if (progress in 0.25f..0.45f) 0.84f else 1f
                    drawCircle(
                        color = PinoraYellow.copy(alpha = 0.35f),
                        radius = 36f * scale,
                        center = shutterCenter,
                        style = Stroke(width = 4f)
                    )
                    drawCircle(
                        color = PinoraYellow,
                        radius = 26f * scale,
                        center = shutterCenter
                    )
                }
                if (flashAlpha > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = flashAlpha))
                    )
                }
            }
            2 -> {
                // Scene 3: GPS detection pulse
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height * 0.44f)
                        val ring1 = (progress * 150f) % 150f
                        val ring2 = ((progress + 0.5f) * 150f) % 150f
                        drawCircle(
                            color = PinoraYellow.copy(alpha = (1f - ring1 / 150f) * 0.5f),
                            radius = 30f + ring1,
                            center = c,
                            style = Stroke(width = 3f)
                        )
                        drawCircle(
                            color = PinoraAmber.copy(alpha = (1f - ring2 / 150f) * 0.4f),
                            radius = 30f + ring2,
                            center = c,
                            style = Stroke(width = 2.5f)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PinoraYellow.copy(alpha = 0.16f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GpsFixed,
                                    contentDescription = null,
                                    tint = PinoraYellow,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = PinoraDarkBg,
                            border = BorderStroke(1.dp, PinoraGreen.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "GPS Locked  •  ±4m",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = PinoraGreen,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
            3 -> {
                // Scene 4: Preview card with metadata strip
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1C2433),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = PinoraAmber.copy(alpha = 0.28f),
                                    radius = 52f,
                                    center = Offset(size.width * 0.72f, size.height * 0.34f)
                                )
                                val ridge = Path().apply {
                                    moveTo(0f, size.height)
                                    lineTo(size.width * 0.35f, size.height * 0.46f)
                                    lineTo(size.width * 0.62f, size.height * 0.72f)
                                    lineTo(size.width * 0.85f, size.height * 0.38f)
                                    lineTo(size.width, size.height * 0.65f)
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(ridge, Color(0xFF283448))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PinoraDarkBg.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = PinoraYellow,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Location · Coordinates · Time",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PinoraDarkTextPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Instant geotagged preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = PinoraDarkTextPrimary
                    )
                }
            }
            4 -> {
                // Scene 5: SAVE and SHARE two clear actions
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PinoraYellow,
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = PinoraDarkBg
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SAVE",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = PinoraDarkBg
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1C2433),
                            border = BorderStroke(1.dp, PinoraDarkBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = PinoraDarkTextPrimary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SHARE",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = PinoraDarkTextPrimary
                                )
                            }
                        }
                    }
                    Text(
                        text = "No extra steps between you and your shot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PinoraDarkTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
            5 -> {
                // Scene 6: Interactive map pins
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 48f
                    var x = step
                    while (x < size.width) {
                        drawLine(Color(0xFF1E2736), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(Color(0xFF1E2736), Offset(0f, y), Offset(size.width, y), 1f)
                        y += step
                    }
                    val pins = listOf(
                        Offset(size.width * 0.28f, size.height * 0.36f),
                        Offset(size.width * 0.65f, size.height * 0.32f),
                        Offset(size.width * 0.50f, size.height * 0.62f),
                        Offset(size.width * 0.78f, size.height * 0.70f)
                    )
                    pins.forEachIndexed { idx, p ->
                        val active = idx == 2
                        drawCircle(
                            color = (if (active) PinoraYellow else PinoraAmber).copy(alpha = 0.22f),
                            radius = if (active) 36f else 22f,
                            center = p
                        )
                        drawCircle(
                            color = if (active) PinoraYellow else PinoraAmber,
                            radius = if (active) 13f else 9f,
                            center = p
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PinoraDarkBg.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, PinoraDarkBorder),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = PinoraYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tap any pin to revisit the moment",
                            style = MaterialTheme.typography.labelMedium,
                            color = PinoraDarkTextPrimary
                        )
                    }
                }
            }
            else -> {
                // End card
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.pinora_logo),
                        contentDescription = "PINORA logo",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Text(
                        text = "PINORA",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = 5.sp,
                        color = PinoraDarkTextPrimary
                    )
                }
            }
        }
    }
}
