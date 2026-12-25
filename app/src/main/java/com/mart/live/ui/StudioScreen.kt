package com.mart.live.ui

import android.net.Uri
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.SwitchVideo
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.mart.live.model.OverlayType
import com.mart.live.model.StreamStatus
import com.mart.live.model.StudioSheet
import com.mart.live.model.StudioUiState
import com.mart.live.model.VirtualCanvas
import com.mart.live.ui.theme.JetBrainsMonoFamily
import com.mart.live.ui.theme.LiveCrimson
import com.mart.live.ui.theme.StudioAmber
import com.mart.live.ui.theme.StudioObsidian
import com.mart.live.ui.theme.StudioOutline
import com.mart.live.ui.theme.StudioPanel
import com.mart.live.ui.theme.StudioSlate
import com.mart.live.ui.theme.TallyGreen
import com.mart.live.ui.theme.TextIce
import com.mart.live.ui.theme.TextMuted
import com.mart.live.util.NetworkUtils
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.mart.live.model.FirestoreSyncStatus
import java.io.File
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    state: StudioUiState,
    timerCycleFlow: StateFlow<com.mart.live.model.TimerCycleState>,
    onSurfaceCreated: (SurfaceHolder) -> Unit,
    onSurfaceChanged: (Int, Int) -> Unit,
    onSurfaceDestroyed: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleLive: () -> Unit,
    onToggleRecord: () -> Unit,
    onToggleMute: () -> Unit,
    onFlipCamera: () -> Unit,
    onPickMedia: (String) -> Unit,
    onOpenSheet: (StudioSheet) -> Unit,
    onOpenCameraMode: () -> Unit,
    onToggleEditOverlays: () -> Unit,
    onOverlayDragged: (OverlayType, Float, Float) -> Unit,
    onSelectOverlay: (OverlayType?) -> Unit,
    onSyncFirestore: () -> Unit = {}
) {
    val hasFirestoreLayer2Or3 = state.settings.bulletinMode && (
        state.settings.chromaLayers.getOrNull(1)?.let { it.enabled && it.imageUri.isNotBlank() } == true ||
            state.settings.chromaLayers.getOrNull(2)?.let { it.enabled && it.imageUri.isNotBlank() } == true
        )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        // 1. Live camera / RTSP preview or polished standby background
        if (state.hasPermissions) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        holder.addCallback(object : SurfaceHolder.Callback {
                            override fun surfaceCreated(h: SurfaceHolder) = onSurfaceCreated(h)
                            override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) =
                                onSurfaceChanged(w, ht)
                            override fun surfaceDestroyed(h: SurfaceHolder) = onSurfaceDestroyed()
                        })
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            PermissionStandbyView(onRequestPermissions = onRequestPermissions)
        }

        // 1b. Firestore Layer 1 (background / headline strip PNG) shown on screen whenever loaded & enabled
        if (state.settings.bulletinMode) {
            FirestoreLayerImage(
                layer = state.settings.chromaLayers.getOrNull(0),
                assetVersion = state.firestoreAssetVersion,
                contentDescription = "Firestore Layer 1",
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Bottom Rover Bulletin Dual-Line Ticker (drawn between Layer 1 and Layer 2/3 when custom PNG layers exist)
        if (state.settings.showTicker && hasFirestoreLayer2Or3) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 64.dp)
                    .fillMaxWidth()
            ) {
                NewsBulletinLiveBar(
                    title1 = state.settings.tickerText,
                    title2 = state.settings.title2Text,
                    scrollSpeedFactor = state.settings.scrollSpeedFactor,
                    bulletinLabel = state.settings.bulletinHeadline.ifBlank { "BULLETIN" },
                    timerCycleFlow = timerCycleFlow,
                    drawBoxes = false,
                    drawTimer = false,
                    onClick = { onOpenSheet(StudioSheet.TICKER) }
                )
            }
        }

        // 2b. Firestore Layer 2 & Layer 3 (drawn OVER headlines, matching exact HTML draw order)
        if (state.settings.bulletinMode) {
            FirestoreLayerImage(
                layer = state.settings.chromaLayers.getOrNull(1),
                assetVersion = state.firestoreAssetVersion,
                contentDescription = "Firestore Layer 2",
                modifier = Modifier.fillMaxSize()
            )
            FirestoreLayerImage(
                layer = state.settings.chromaLayers.getOrNull(2),
                assetVersion = state.firestoreAssetVersion,
                contentDescription = "Firestore Layer 3",
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2c. Timer/Date overlay drawn ON TOP of Layer 3 PNG
        if (state.settings.showTicker && hasFirestoreLayer2Or3) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 74.dp)
                    .width(114.dp)
                    .height(40.dp)
            ) {
                TimerBoxText(
                    timerCycleFlow = timerCycleFlow,
                    barRed = Color.Transparent,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // 2d. Interactive draggable logo/badge/nameplate overlay layer (visible even when Bulletin Mode is active)
        if (state.editOverlaysMode) {
            OverlayDragCanvas(
                state = state,
                onOverlayDragged = onOverlayDragged,
                onSelectOverlay = onSelectOverlay
            )
        }

        // 3. Top Tally Strip HUD (with Firestore status pill)
        TopTallyBar(
            state = state,
            onToggleMute = onToggleMute,
            onFlipCamera = onFlipCamera,
            onToggleEditOverlays = onToggleEditOverlays,
            onSyncFirestore = onSyncFirestore,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 4. Bottom Rover Bulletin Dual-Line Ticker + 20s/10s Timer Box + Director Control Dock
        Column(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (state.settings.showTicker && !hasFirestoreLayer2Or3) {
                NewsBulletinLiveBar(
                    title1 = state.settings.tickerText,
                    title2 = state.settings.title2Text,
                    scrollSpeedFactor = state.settings.scrollSpeedFactor,
                    bulletinLabel = if (state.settings.bulletinMode) {
                        state.settings.bulletinHeadline.ifBlank { "BULLETIN" }
                    } else {
                        "BULLETIN"
                    },
                    timerCycleFlow = timerCycleFlow,
                    drawBoxes = true,
                    drawTimer = true,
                    onClick = { onOpenSheet(StudioSheet.TICKER) }
                )
            }
            BottomDirectorDock(
                state = state,
                onToggleLive = onToggleLive,
                onToggleRecord = onToggleRecord,
                onPickMedia = onPickMedia,
                onOpenSheet = onOpenSheet,
                onOpenCameraMode = onOpenCameraMode
            )
        }
    }
}

@Composable
private fun NewsBulletinLiveBar(
    title1: String,
    title2: String,
    scrollSpeedFactor: Float,
    bulletinLabel: String,
    timerCycleFlow: StateFlow<com.mart.live.model.TimerCycleState>,
    drawBoxes: Boolean = true,
    drawTimer: Boolean = true,
    onClick: () -> Unit
) {
    // Exact Rover Bulletin style:
    // Upper strip: white background, black bold text (50px @1080p ratio)
    // Lower strip: black background, white normal text (40px @1080p ratio), 0.9x speed
    // Right timer box: #D32F2F, white bold 35px (timer) / 38px (date) with dark drop shadow
    val barRed = Color(0xFFD32F2F)
    val tickerMarquee = rememberInfiniteTransition(label = "t1_scroll")
    val durationMs1 = ((22000f / scrollSpeedFactor.coerceIn(0.5f, 6f)).toInt()).coerceIn(3500, 40000)
    val durationMs2 = (durationMs1 / 0.9f).toInt()
    val shift1 = tickerMarquee.animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(tween(durationMs1, easing = androidx.compose.animation.core.LinearEasing)),
        label = "shift1"
    )
    val shift2 = tickerMarquee.animateFloat(
        initialValue = 1f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(tween(durationMs2, easing = androidx.compose.animation.core.LinearEasing)),
        label = "shift2"
    )
    val density = LocalDensity.current

    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            .testTag("bulletin_live_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (drawBoxes) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(barRed)
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                val totalW = maxWidth
                val leftW = if (drawBoxes) 92.dp else 0.dp
                val rightW = if (drawBoxes) 114.dp else 0.dp
                val midW = (totalW - leftW - rightW).coerceAtLeast(100.dp)
                val midWPx = with(density) { midW.toPx() }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (drawBoxes) {
                        // Left red bulletin label box (Layer 2)
                        Box(
                            modifier = Modifier
                                .width(leftW)
                                .fillMaxSize()
                                .background(barRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = bulletinLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    // Middle dual ticker strips (Layer 1) — GPU graphicsLayer translation avoids relayout
                    Column(
                        modifier = Modifier
                            .width(midW)
                            .fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.1f)
                                .background(if (drawBoxes) Color.White else Color.Transparent)
                                .clipToBounds(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = title1.ifBlank { "Breaking News: MART Live broadcast is now on air..." },
                                color = Color.Black,
                                fontFamily = com.mart.live.ui.theme.HindSiliguriFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer {
                                    translationX = shift1.value * midWPx
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.95f)
                                .background(if (drawBoxes) Color.Black else Color.Transparent)
                                .clipToBounds(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = title2.ifBlank { "Stay tuned for the latest updates in our next bulletin..." },
                                color = Color.White,
                                fontFamily = com.mart.live.ui.theme.HindSiliguriFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer {
                                    translationX = shift2.value * midWPx
                                }
                            )
                        }
                    }

                    if (drawTimer) {
                        // Right red timer/date box (Layer 3) — isolated flow collector recomposes ONLY this text
                        TimerBoxText(
                            timerCycleFlow = timerCycleFlow,
                            barRed = if (drawBoxes) barRed else Color.Transparent,
                            modifier = Modifier
                                .width(if (drawBoxes) rightW else 114.dp)
                                .fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerBoxText(
    timerCycleFlow: StateFlow<com.mart.live.model.TimerCycleState>,
    barRed: Color,
    modifier: Modifier = Modifier
) {
    val timerCycle by timerCycleFlow.collectAsStateWithLifecycle()
    Box(
        modifier = modifier
            .background(barRed)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = timerCycle.displayText,
            fontFamily = com.mart.live.ui.theme.HindSiliguriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (timerCycle.isTimerPhase) 13.sp else 14.sp,
            color = Color.White,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.8f),
                    offset = androidx.compose.ui.geometry.Offset(2f, 2f),
                    blurRadius = 6f
                )
            ),
            modifier = Modifier.graphicsLayer {
                alpha = timerCycle.alpha
                translationX = timerCycle.translateXPx1080 * 0.25f
            }
        )
    }
}

@Composable
private fun PermissionStandbyView(onRequestPermissions: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_bg)
    } else {
        null
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_studio_bg,
            contentDescription = "MART Live Studio background",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioObsidian.copy(alpha = 0.62f))
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioSlate.copy(alpha = 0.92f))
                .border(1.dp, StudioOutline, RoundedCornerShape(20.dp))
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Videocam,
                contentDescription = "Camera permission",
                tint = LiveCrimson,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "Allow Permissions to Start MART Live",
                style = MaterialTheme.typography.titleMedium,
                color = TextIce
            )
            Text(
                text = "Camera and Microphone access are required for live streaming and recording.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("grant_permissions_btn")
            ) {
                Text("Grant Permissions", color = TextIce)
            }
        }
    }
}

@Composable
private fun OverlayDragCanvas(
    state: StudioUiState,
    onOverlayDragged: (OverlayType, Float, Float) -> Unit,
    onSelectOverlay: (OverlayType?) -> Unit
) {
    val s = state.settings
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val scaleX = widthPx / VirtualCanvas.WIDTH
        val scaleY = heightPx / VirtualCanvas.HEIGHT

        if (s.bulletinMode) {
            // Subtle indicator pill when bulletin chroma layers are active
            Surface(
                color = StudioAmber.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp)
                    .border(1.dp, StudioAmber, RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "Bulletin Mode (3 Chroma-Key Layers Active)",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioAmber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Logo 1 draggable box (visible in BOTH normal mode & Bulletin mode, matching attached HTML)
        if (s.showLogo) {
            DraggableOverlayHandle(
                label = "Logo 1",
                uri = s.logoUri,
                assetVersion = state.firestoreAssetVersion,
                xPx = s.logoX * scaleX,
                yPx = s.logoY * scaleY,
                wDp = with(density) { (s.logoSize * scaleX).toDp() },
                hDp = with(density) { (s.logoSize * scaleY).toDp() },
                selected = state.selectedOverlay == OverlayType.LOGO,
                accentColor = LiveCrimson,
                onSelect = { onSelectOverlay(OverlayType.LOGO) },
                onDrag = { dx, dy -> onOverlayDragged(OverlayType.LOGO, dx / scaleX, dy / scaleY) }
            )
        }

        // Logo 2 draggable box (requested second draggable logo)
        if (s.showLogo2) {
            DraggableOverlayHandle(
                label = "Logo 2",
                uri = s.logo2Uri,
                assetVersion = state.firestoreAssetVersion,
                xPx = s.logo2X * scaleX,
                yPx = s.logo2Y * scaleY,
                wDp = with(density) { (s.logo2Size * scaleX).toDp() },
                hDp = with(density) { (s.logo2Size * scaleY).toDp() },
                selected = state.selectedOverlay == OverlayType.LOGO2,
                accentColor = TallyGreen,
                onSelect = { onSelectOverlay(OverlayType.LOGO2) },
                onDrag = { dx, dy -> onOverlayDragged(OverlayType.LOGO2, dx / scaleX, dy / scaleY) }
            )
        }

        // Flipping Badge draggable box
        if (s.showBadge) {
            DraggableOverlayHandle(
                label = if (state.badgeFlipFront) "Badge" else "LIVE",
                uri = s.badgeUri,
                xPx = s.badgeX * scaleX,
                yPx = s.badgeY * scaleY,
                wDp = with(density) { (s.badgeSize * scaleX).toDp() },
                hDp = with(density) { (s.badgeSize * scaleY).toDp() },
                selected = state.selectedOverlay == OverlayType.BADGE,
                accentColor = StudioAmber,
                isRound = true,
                onSelect = { onSelectOverlay(OverlayType.BADGE) },
                onDrag = { dx, dy -> onOverlayDragged(OverlayType.BADGE, dx / scaleX, dy / scaleY) }
            )
        }

        // Video logo draggable box
        if (s.showVideoLogo && !s.bulletinMode) {
            DraggableOverlayHandle(
                label = "Video Logo",
                uri = s.videoLogoUri,
                xPx = s.videoLogoX * scaleX,
                yPx = s.videoLogoY * scaleY,
                wDp = with(density) { (s.videoLogoSize * scaleX).toDp() },
                hDp = with(density) { (s.videoLogoSize * scaleY).toDp() },
                selected = state.selectedOverlay == OverlayType.VIDEO_LOGO,
                accentColor = Color(0xFF29B6F6),
                onSelect = { onSelectOverlay(OverlayType.VIDEO_LOGO) },
                onDrag = { dx, dy -> onOverlayDragged(OverlayType.VIDEO_LOGO, dx / scaleX, dy / scaleY) }
            )
        }

        // Nameplate draggable handle
        if (s.showNamePlate) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((s.nameX * scaleX).roundToInt(), (s.nameY * scaleY).roundToInt())
                    }
                    .width(with(density) { (420f * scaleX).toDp() }.coerceAtLeast(120.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioSlate.copy(alpha = 0.72f))
                    .border(
                        width = if (state.selectedOverlay == OverlayType.NAMEPLATE) 2.dp else 1.dp,
                        color = if (state.selectedOverlay == OverlayType.NAMEPLATE) LiveCrimson else Color.White.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onSelectOverlay(OverlayType.NAMEPLATE) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onOverlayDragged(
                                    OverlayType.NAMEPLATE,
                                    dragAmount.x / scaleX,
                                    dragAmount.y / scaleY
                                )
                            }
                        )
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(28.dp)
                            .background(LiveCrimson, RoundedCornerShape(2.dp))
                    )
                    Column {
                        Text(
                            s.nameTitle.ifBlank { "Presenter" },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            s.nameSubtitle.ifBlank { "MART Live News" },
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FirestoreLayerImage(
    layer: com.mart.live.model.ChromaLayerConfig?,
    assetVersion: Int,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (layer == null || !layer.enabled || layer.imageUri.isBlank()) return
    // When chroma-key similarity > 0, GL engine removes solid background; keep Compose display crisp for transparent PNGs
    if (layer.similarity > 0.02f) return
    val context = LocalContext.current
    val data: Any = if (layer.imageUri.startsWith("/")) {
        File(layer.imageUri)
    } else {
        Uri.parse(layer.imageUri)
    }
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(data)
            .memoryCacheKey("${layer.imageUri}?v=$assetVersion")
            .diskCacheKey("${layer.imageUri}?v=$assetVersion")
            .crossfade(false)
            .build(),
        contentDescription = contentDescription,
        contentScale = ContentScale.FillBounds,
        modifier = modifier
    )
}

@Composable
private fun DraggableOverlayHandle(
    label: String,
    uri: String,
    assetVersion: Int = 0,
    xPx: Float,
    yPx: Float,
    wDp: androidx.compose.ui.unit.Dp,
    hDp: androidx.compose.ui.unit.Dp,
    selected: Boolean,
    accentColor: Color,
    isRound: Boolean = false,
    onSelect: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    val shape = if (isRound) CircleShape else RoundedCornerShape(10.dp)
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = wDp.coerceAtLeast(48.dp), height = hDp.coerceAtLeast(48.dp))
            .clip(shape)
            .background(if (uri.isNotBlank()) Color.Transparent else StudioObsidian.copy(alpha = 0.25f))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else Color.White.copy(alpha = 0.35f),
                shape = shape
            )
            .pointerInput(label) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (uri.isNotBlank()) {
            val data: Any = if (uri.startsWith("/")) File(uri) else Uri.parse(uri)
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(data)
                    .memoryCacheKey("$uri?v=$assetVersion")
                    .diskCacheKey("$uri?v=$assetVersion")
                    .crossfade(false)
                    .build(),
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.96f)
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextIce.copy(alpha = 0.85f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TopTallyBar(
    state: StudioUiState,
    onToggleMute: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleEditOverlays: () -> Unit,
    onSyncFirestore: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    val badgeColor by animateColorAsState(
        targetValue = when (state.streamStatus) {
            StreamStatus.LIVE -> LiveCrimson
            StreamStatus.CONNECTING, StreamStatus.RECONNECTING -> StudioAmber
            StreamStatus.ERROR -> LiveCrimson.copy(alpha = 0.7f)
            StreamStatus.IDLE -> StudioPanel
        },
        label = "tally_color"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xE00B0E14), Color.Transparent)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Brand + Live Status Tally + Timer + Camera Source Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (state.streamStatus == StreamStatus.IDLE) StudioOutline else Color.Transparent,
                        RoundedCornerShape(8.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .alpha(
                                    if (state.streamStatus == StreamStatus.LIVE || state.streamStatus == StreamStatus.RECONNECTING)
                                        pulseAlpha else 1f
                                )
                                .background(
                                    when (state.streamStatus) {
                                        StreamStatus.LIVE -> Color.White
                                        StreamStatus.RECONNECTING, StreamStatus.CONNECTING -> StudioObsidian
                                        else -> TextMuted
                                    }
                                )
                        )
                        Text(
                            text = if (state.streamStatus == StreamStatus.RECONNECTING) {
                                "RECONNECT (${state.reconnectCountdownSec}s)"
                            } else {
                                state.streamStatus.labelBn
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.streamStatus == StreamStatus.CONNECTING || state.streamStatus == StreamStatus.RECONNECTING)
                                StudioObsidian else TextIce
                        )
                    }
                }

                // Timer & Bitrate pill
                Surface(
                    color = StudioSlate.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(1.dp, StudioOutline, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = NetworkUtils.formatDuration(state.elapsedSec),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextIce
                        )
                        if (state.liveBitrateKbps > 0) {
                            Text(
                                text = "${state.liveBitrateKbps} kbps",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = TallyGreen
                            )
                        }
                        Text(
                            text = state.activeCamera.labelBn,
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioAmber
                        )
                    }
                }

                if (state.isRecording) {
                    Surface(
                        color = StudioAmber.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, StudioAmber, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .alpha(pulseAlpha)
                                    .background(LiveCrimson)
                            )
                            Text(
                                "REC",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = StudioAmber
                            )
                        }
                    }
                }
            }

            // Right: Firestore sync status + Quick utility icons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val fsStatus = state.firestoreState.status
                val fsColor = when (fsStatus) {
                    FirestoreSyncStatus.LOADED -> TallyGreen
                    FirestoreSyncStatus.LOADING -> StudioAmber
                    FirestoreSyncStatus.ERROR -> LiveCrimson
                    else -> TextMuted
                }
                val fsIcon = when (fsStatus) {
                    FirestoreSyncStatus.LOADED -> Icons.Default.CloudDone
                    FirestoreSyncStatus.LOADING -> Icons.Default.CloudSync
                    else -> Icons.Default.CloudOff
                }
                Surface(
                    onClick = onSyncFirestore,
                    color = fsColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, fsColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .testTag("firestore_sync_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = fsIcon,
                            contentDescription = "Refresh layers and logo from Firestore",
                            tint = fsColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when (fsStatus) {
                                FirestoreSyncStatus.LOADED -> "DB OK"
                                FirestoreSyncStatus.LOADING -> "SYNC..."
                                FirestoreSyncStatus.ERROR -> "RETRY"
                                else -> "SYNC DB"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = fsColor,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onToggleEditOverlays,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (state.editOverlaysMode) StudioAmber.copy(alpha = 0.28f) else StudioSlate.copy(alpha = 0.8f)
                        )
                        .border(
                            1.dp,
                            if (state.editOverlaysMode) StudioAmber else StudioOutline,
                            CircleShape
                        )
                        .testTag("toggle_drag_mode_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = "Drag overlays",
                        tint = if (state.editOverlaysMode) StudioAmber else TextIce,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (state.isMuted) LiveCrimson.copy(alpha = 0.35f) else StudioSlate.copy(alpha = 0.8f)
                        )
                        .border(
                            1.dp,
                            if (state.isMuted) LiveCrimson else StudioOutline,
                            CircleShape
                        )
                        .testTag("mute_btn")
                ) {
                    Icon(
                        imageVector = if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Toggle microphone",
                        tint = TextIce,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onFlipCamera,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(StudioSlate.copy(alpha = 0.8f))
                        .border(1.dp, StudioOutline, CircleShape)
                        .testTag("flip_camera_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Switch camera",
                        tint = TextIce,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomDirectorDock(
    state: StudioUiState,
    onToggleLive: () -> Unit,
    onToggleRecord: () -> Unit,
    onPickMedia: (String) -> Unit,
    onOpenSheet: (StudioSheet) -> Unit,
    onOpenCameraMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xEE0B0E14))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Primary Go Live / Stop Live CTA
            Button(
                onClick = onToggleLive,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isStreamingOrConnecting) Color(0xFF3A1212) else LiveCrimson
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .border(
                        width = if (state.isStreamingOrConnecting) 1.dp else 0.dp,
                        color = LiveCrimson,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("live_toggle_btn")
            ) {
                Icon(
                    imageVector = if (state.isStreamingOrConnecting) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = TextIce,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.isStreamingOrConnecting) "Stop Live" else "Go Live",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextIce,
                    maxLines = 1
                )
            }

            DockActionButton(
                label = "Record",
                icon = Icons.Default.FiberManualRecord,
                active = state.isRecording,
                activeColor = StudioAmber,
                tag = "record_btn",
                onClick = onToggleRecord
            )
            DockActionButton(
                label = "Logo",
                icon = Icons.Default.Image,
                active = state.settings.showLogo,
                activeColor = TallyGreen,
                tag = "pick_logo_btn",
                onClick = { onPickMedia("logo") }
            )
            DockActionButton(
                label = "Logo 2",
                icon = Icons.Default.Image,
                active = state.settings.showLogo2,
                activeColor = TallyGreen,
                tag = "pick_logo2_btn",
                onClick = { onPickMedia("logo2") }
            )
            DockActionButton(
                label = "Badge",
                icon = Icons.Default.Badge,
                active = state.settings.showBadge,
                activeColor = StudioAmber,
                tag = "pick_badge_btn",
                onClick = { onPickMedia("badge") }
            )
            DockActionButton(
                label = "Video Logo",
                icon = Icons.Default.Movie,
                active = state.settings.showVideoLogo,
                activeColor = Color(0xFF29B6F6),
                tag = "pick_videologo_btn",
                onClick = { onPickMedia("videologo") }
            )
            DockActionButton(
                label = "Bulletin",
                icon = Icons.Default.Layers,
                active = state.settings.bulletinMode,
                activeColor = LiveCrimson,
                tag = "bulletin_btn",
                onClick = { onOpenSheet(StudioSheet.BULLETIN) }
            )
            DockActionButton(
                label = "Multi-Cam",
                icon = Icons.Default.SwitchVideo,
                active = state.activeCamera != com.mart.live.model.CameraSourceType.LOCAL_PHONE,
                activeColor = TallyGreen,
                tag = "multicam_btn",
                onClick = { onOpenSheet(StudioSheet.MULTICAM) }
            )
            DockActionButton(
                label = "Camera Mode",
                icon = Icons.Default.Videocam,
                active = false,
                activeColor = TallyGreen,
                tag = "camera_mode_btn",
                onClick = onOpenCameraMode
            )
            DockActionButton(
                label = "Ticker",
                icon = Icons.Default.Subtitles,
                active = state.settings.showTicker,
                activeColor = StudioAmber,
                tag = "ticker_btn",
                onClick = { onOpenSheet(StudioSheet.TICKER) }
            )
            DockActionButton(
                label = "Settings",
                icon = Icons.Default.Settings,
                active = false,
                activeColor = StudioAmber,
                tag = "settings_btn",
                onClick = { onOpenSheet(StudioSheet.SETTINGS) }
            )
        }
    }
}

@Composable
private fun DockActionButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (active) activeColor.copy(alpha = 0.22f) else StudioSlate.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .border(
                width = 1.dp,
                color = if (active) activeColor else StudioOutline,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else TextIce,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextIce,
                maxLines = 1
            )
        }
    }
}
