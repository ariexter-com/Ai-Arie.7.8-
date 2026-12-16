package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val TAG = "ArieCutscenePlayer"
const val CINEMATIC_LOOP_DURATION_MS = 9950

private data class CinematicStar(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val speedMultiplier: Float,
    val isCrossStar: Boolean,
    val colorIndex: Int
)

@Composable
fun ArieCinematic995Background(
    isId: Boolean,
    modifier: Modifier = Modifier,
    customCutsceneUri: String = "",
    showTimelineHud: Boolean = true,
    showLetterboxBars: Boolean = false,
    hudModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoPositionMs by remember { mutableIntStateOf(0) }
    var videoDurationMs by remember { mutableIntStateOf(CINEMATIC_LOOP_DURATION_MS) }
    var isVideoReady by remember { mutableStateOf(false) }

    // Twinkling anime stars & 3D Blender HUD pulse layered cleanly on top of the MP4 cutscene
    val infiniteTransition = rememberInfiniteTransition(label = "arie_cutscene_twinkle")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = CINEMATIC_LOOP_DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )

    // Poll real MediaPlayer currentPosition for accurate cutscene timeline indicator
    LaunchedEffect(activePlayer, isVideoReady) {
        while (true) {
            val mp = activePlayer
            if (mp != null && isVideoReady) {
                try {
                    if (mp.isPlaying) {
                        videoPositionMs = mp.currentPosition.coerceAtLeast(0)
                        val dur = mp.duration
                        if (dur > 0) videoDurationMs = dur
                    }
                } catch (_: Exception) {
                }
            }
            delay(50)
        }
    }

    // Pause/resume cutscene playback cleanly with Android lifecycle
    DisposableEffect(lifecycleOwner, activePlayer) {
        val observer = LifecycleEventObserver { _, event ->
            val mp = activePlayer ?: return@LifecycleEventObserver
            try {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> if (mp.isPlaying) mp.pause()
                    Lifecycle.Event.ON_RESUME -> if (isVideoReady && !mp.isPlaying) mp.start()
                    else -> Unit
                }
            } catch (_: Exception) {
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val safeDuration = videoDurationMs.coerceAtLeast(1)
    val progress = (videoPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    val colors = MaterialTheme.colorScheme
    val blenderOrange = colors.primary
    val cyberCyan = colors.secondary
    val animeViolet = colors.tertiary
    val backdropBase = colors.background
    val primaryText = colors.onSurface

    val stars = remember {
        listOf(
            CinematicStar(0.08f, 0.11f, 3.2f, 0.2f, 2f, true, 0),
            CinematicStar(0.18f, 0.06f, 2.0f, 1.1f, 3f, false, 1),
            CinematicStar(0.28f, 0.16f, 3.8f, 2.3f, 2f, true, 2),
            CinematicStar(0.42f, 0.09f, 2.2f, 0.7f, 4f, false, 3),
            CinematicStar(0.57f, 0.12f, 3.4f, 3.1f, 2f, true, 1),
            CinematicStar(0.73f, 0.08f, 2.5f, 1.9f, 3f, false, 0),
            CinematicStar(0.87f, 0.14f, 4.0f, 4.2f, 2f, true, 1),
            CinematicStar(0.93f, 0.25f, 2.3f, 0.5f, 4f, false, 2),
            CinematicStar(0.12f, 0.28f, 2.8f, 2.7f, 3f, true, 1),
            CinematicStar(0.81f, 0.31f, 3.0f, 1.4f, 2f, false, 0),
            CinematicStar(0.06f, 0.44f, 3.6f, 3.8f, 2f, true, 2),
            CinematicStar(0.91f, 0.48f, 3.2f, 0.9f, 3f, true, 0),
            CinematicStar(0.14f, 0.62f, 2.1f, 4.7f, 4f, false, 3),
            CinematicStar(0.86f, 0.67f, 2.6f, 2.1f, 3f, false, 1),
            CinematicStar(0.09f, 0.79f, 3.5f, 1.6f, 2f, true, 0),
            CinematicStar(0.23f, 0.88f, 2.4f, 3.4f, 3f, false, 2),
            CinematicStar(0.48f, 0.91f, 3.1f, 0.4f, 2f, true, 1),
            CinematicStar(0.74f, 0.86f, 2.2f, 2.9f, 4f, false, 3),
            CinematicStar(0.90f, 0.90f, 3.9f, 5.0f, 2f, true, 0),
            CinematicStar(0.35f, 0.24f, 1.9f, 1.5f, 4f, false, 1),
            CinematicStar(0.65f, 0.22f, 2.2f, 4.1f, 3f, false, 0),
            CinematicStar(0.50f, 0.34f, 2.5f, 2.6f, 3f, false, 2),
            CinematicStar(0.22f, 0.52f, 1.8f, 0.8f, 4f, false, 3),
            CinematicStar(0.77f, 0.55f, 2.0f, 3.9f, 4f, false, 1)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropBase)
    ) {
        // Instant poster frame under the video surface so there is zero black flash on first frame
        Image(
            painter = painterResource(id = R.drawable.img_anime_pc_desk_1797398767037),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (isVideoReady) 0f else 0.9f)
        )

        // Hardware-accelerated MP4 Cutscene Video Player (TextureView + MediaPlayer)
        key(customCutsceneUri) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val textureView = TextureView(ctx)
                    var localPlayer: MediaPlayer? = null
                    var localSurface: AndroidSurface? = null
                    var videoW = 720
                    var videoH = 1280

                    fun applyCenterCropTransform(viewWidth: Int, viewHeight: Int) {
                        if (viewWidth <= 0 || viewHeight <= 0 || videoW <= 0 || videoH <= 0) return
                        val scaleX = viewWidth.toFloat() / videoW.toFloat()
                        val scaleY = viewHeight.toFloat() / videoH.toFloat()
                        val maxScale = max(scaleX, scaleY)
                        val matrix = Matrix()
                        matrix.setScale(
                            maxScale / scaleX,
                            maxScale / scaleY,
                            viewWidth / 2f,
                            viewHeight / 2f
                        )
                        textureView.setTransform(matrix)
                    }

                    textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            val surface = AndroidSurface(surfaceTexture)
                            localSurface = surface
                            val mp = MediaPlayer()
                            localPlayer = mp
                            activePlayer = mp
                            isVideoReady = false

                            try {
                                var loadedCustom = false
                                if (customCutsceneUri.isNotBlank()) {
                                    try {
                                        mp.setDataSource(ctx, Uri.parse(customCutsceneUri))
                                        loadedCustom = true
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Custom cutscene URI failed, using built-in 9.95s MP4", e)
                                        mp.reset()
                                    }
                                }
                                if (!loadedCustom) {
                                    ctx.resources.openRawResourceFd(R.raw.arie_cutscene_995).use { afd ->
                                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                    }
                                }
                                mp.setSurface(surface)
                                mp.isLooping = true
                                mp.setVolume(0f, 0f)
                                mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                    if (vw > 0 && vh > 0) {
                                        videoW = vw
                                        videoH = vh
                                        applyCenterCropTransform(textureView.width, textureView.height)
                                    }
                                }
                                mp.setOnPreparedListener { prepared ->
                                    videoW = prepared.videoWidth.takeIf { it > 0 } ?: 720
                                    videoH = prepared.videoHeight.takeIf { it > 0 } ?: 1280
                                    applyCenterCropTransform(textureView.width, textureView.height)
                                    val dur = prepared.duration
                                    if (dur > 0) videoDurationMs = dur
                                    isVideoReady = true
                                    prepared.start()
                                }
                                mp.setOnErrorListener { _, what, extra ->
                                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                                    false
                                }
                                mp.prepareAsync()
                            } catch (e: Exception) {
                                Log.e(TAG, "Failed to start cutscene video", e)
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surface: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            applyCenterCropTransform(width, height)
                        }

                        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                            isVideoReady = false
                            if (activePlayer === localPlayer) {
                                activePlayer = null
                            }
                            try {
                                localPlayer?.stop()
                            } catch (_: Exception) {
                            }
                            try {
                                localPlayer?.release()
                            } catch (_: Exception) {
                            }
                            localPlayer = null
                            localSurface?.release()
                            localSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                    }
                    textureView
                }
            )
        }

        // Subtle dark gradient scrim for crisp foreground legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            backdropBase.copy(alpha = 0.50f),
                            backdropBase.copy(alpha = 0.24f),
                            backdropBase.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        // Kelap-kelip Anime Starlight + Live Blender 3D Wireframe Overlay on top of the MP4 cutscene
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle rotating 3D Blender wireframe during Blender/3D stages
            val modelCenter = Offset(w * 0.5f, h * 0.25f)
            val modelRadius = minOf(w, h) * 0.16f
            val rotY = phase * 2f
            val rotX = phase * 1.15f
            val vertices = arrayOf(
                floatArrayOf(-1f, -1f, -1f),
                floatArrayOf(1f, -1f, -1f),
                floatArrayOf(1f, 1f, -1f),
                floatArrayOf(-1f, 1f, -1f),
                floatArrayOf(-1f, -1f, 1f),
                floatArrayOf(1f, -1f, 1f),
                floatArrayOf(1f, 1f, 1f),
                floatArrayOf(-1f, 1f, 1f)
            )
            val projected = vertices.map { v ->
                val x1 = v[0] * cos(rotY) - v[2] * sin(rotY)
                val z1 = v[0] * sin(rotY) + v[2] * cos(rotY)
                val y2 = v[1] * cos(rotX) - z1 * sin(rotX)
                val z2 = v[1] * sin(rotX) + z1 * cos(rotX)
                val depth = 3.2f / (3.2f - z2 * 0.55f)
                Offset(
                    modelCenter.x + x1 * modelRadius * depth,
                    modelCenter.y + y2 * modelRadius * depth
                )
            }
            val edges = arrayOf(
                0 to 1, 1 to 2, 2 to 3, 3 to 0,
                4 to 5, 5 to 6, 6 to 7, 7 to 4,
                0 to 4, 1 to 5, 2 to 6, 3 to 7
            )
            val wireAlpha = 0.22f + 0.30f * ((sin(phase * 6f) + 1f) * 0.5f)
            edges.forEachIndexed { idx, (a, b) ->
                val lineColor = if (idx % 2 == 0) blenderOrange else cyberCyan
                drawLine(
                    color = lineColor.copy(alpha = wireAlpha),
                    start = projected[a],
                    end = projected[b],
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Twinkling Anime Stars ("kelap-kelip")
            val palette = listOf(blenderOrange, cyberCyan, animeViolet, primaryText)
            stars.forEach { star ->
                val rawWave = (sin(phase * star.speedMultiplier * 2f + star.phaseOffset) + 1f) * 0.5f
                val twinkleAlpha = 0.14f + 0.86f * rawWave
                val cx = w * star.xFraction
                val cy = h * star.yFraction
                val baseColor = palette[star.colorIndex % palette.size]
                val rPx = star.radiusDp.dp.toPx() * (0.75f + 0.45f * rawWave)

                drawCircle(
                    color = baseColor.copy(alpha = twinkleAlpha * 0.35f),
                    radius = rPx * 2.8f,
                    center = Offset(cx, cy)
                )
                if (star.isCrossStar) {
                    val arm = rPx * 2.5f
                    val crossPath = Path().apply {
                        moveTo(cx, cy - arm)
                        lineTo(cx + rPx * 0.45f, cy - rPx * 0.45f)
                        lineTo(cx + arm, cy)
                        lineTo(cx + rPx * 0.45f, cy + rPx * 0.45f)
                        lineTo(cx, cy + arm)
                        lineTo(cx - rPx * 0.45f, cy + rPx * 0.45f)
                        lineTo(cx - arm, cy)
                        lineTo(cx - rPx * 0.45f, cy - rPx * 0.45f)
                        close()
                    }
                    drawPath(crossPath, color = baseColor.copy(alpha = twinkleAlpha))
                } else {
                    drawCircle(
                        color = baseColor.copy(alpha = twinkleAlpha),
                        radius = rPx,
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        // Optional cinematic cutscene widescreen letterbox bars when watching full cutscene
        if (showLetterboxBars) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.TopCenter)
                    .background(colors.scrim.copy(alpha = 0.88f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .align(Alignment.BottomCenter)
                    .background(colors.scrim.copy(alpha = 0.88f))
            )
        }

        if (showTimelineHud) {
            val currentSec = videoPositionMs / 1000f
            val totalSec = safeDuration / 1000f
            val stageLabel = if (customCutsceneUri.isNotBlank()) {
                if (isId) "KATSIN VIDEO KUSTOM" else "CUSTOM CUTSCENE VIDEO"
            } else {
                when {
                    progress < 0.33f -> if (isId) "KATSIN 1/3 • Menuju PC Studio" else "CUTSCENE 1/3 • PC Desk"
                    progress < 0.67f -> if (isId) "KATSIN 2/3 • Buka Blender 3D" else "CUTSCENE 2/3 • Blender 3D"
                    else -> if (isId) "KATSIN 3/3 • Buat Model 3D" else "CUTSCENE 3/3 • 3D Modeling"
                }
            }
            val timeFormatted = String.format(Locale.US, "%05.2fs / %05.2fs", currentSec, totalSec)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainer.copy(alpha = 0.78f),
                modifier = hudModifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .border(1.dp, cyberCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(blenderOrange)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = timeFormatted,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = MonoFontFamily,
                            color = cyberCyan
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = blenderOrange,
                        trackColor = colors.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}
