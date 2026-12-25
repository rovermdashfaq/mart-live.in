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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.mart.live.model.FirestoreSyncStatus
import com.mart.live.model.NamePlateAnimTiming
import com.mart.live.model.NamePlateItem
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
    onSyncFirestore: () -> Unit = {},
    onTriggerNamePlate: (NamePlateItem) -> Unit = {}
) {
    val hasFirestoreLayer2Or3 = state.settings.bulletinMode && (
        state.settings.chromaLayers.getOrNull(1)?.let { it.enabled && it.imageUri.isNotBlank() } == true ||
            state.settings.chromaLayers.getOrNull(2)?.let { it.enabled && it.imageUri.isNotBlank() } == true
        )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
            .windowInsetsPadding(WindowInsets.displayCutout.union(WindowInsets.navigationBars))
    ) {
        // 1. Slim Top Tally Bar (sits cleanly ABOVE the 16:9 video — never covers Live/READY/DB artwork)
        TopTallyBar(
            state = state,
            onToggleMute = onToggleMute,
            onFlipCamera = onFlipCamera,
            onToggleEditOverlays = onToggleEditOverlays,
            onSyncFirestore = onSyncFirestore
        )

        // 2. Centered Exact 16:9 Program Monitor (matches YouTube Live / MP4 output 1:1)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(16f / 9f, matchHeightConstraintsFirst = true)
                    .clipToBounds()
                    .background(StudioObsidian)
            ) {
                if (state.hasPermissions) {
                    // Live GL SurfaceView already draws Camera + Layer 1 + Headlines + Layer 2 + Layer 3 + Timer + Logos + Badge + NamePlate.
                    // ZERO duplicate Compose images/text are drawn on top so there is NEVER any ghosting or double logo!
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

                    // Drag-only transparent outlines appear ONLY when user taps the Move/Drag icon in top bar
                    if (state.editOverlaysMode) {
                        OverlayDragCanvas(
                            state = state,
                            liveSurfaceActive = true,
                            onOverlayDragged = onOverlayDragged,
                            onSelectOverlay = onSelectOverlay
                        )
                    }
                } else {
                    // Standby preview (before camera permission or on camera-less emulator)
                    PermissionStandbyView(onRequestPermissions = onRequestPermissions)

                    if (state.settings.bulletinMode) {
                        FirestoreLayerImage(
                            layer = state.settings.chromaLayers.getOrNull(0),
                            assetVersion = state.firestoreAssetVersion,
                            contentDescription = "Firestore Layer 1",
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (state.settings.showTicker) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            NewsBulletinLiveBar(
                                title1 = state.settings.tickerText,
                                title2 = state.settings.title2Text,
                                scrollSpeedFactor = state.settings.scrollSpeedFactor,
                                bulletinLabel = state.settings.bulletinHeadline.ifBlank { "BULLETIN" },
                                timerCycleFlow = timerCycleFlow,
                                drawBoxes = !hasFirestoreLayer2Or3,
                                drawTimer = !hasFirestoreLayer2Or3,
                                onClick = { onOpenSheet(StudioSheet.TICKER) }
                            )
                        }
                    }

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

                    if (state.settings.showTicker && hasFirestoreLayer2Or3) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 6.dp, bottom = 8.dp)
                                .width(84.dp)
                                .height(30.dp)
                        ) {
                            TimerBoxText(
                                timerCycleFlow = timerCycleFlow,
                                barRed = Color.Transparent,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    OverlayDragCanvas(
                        state = state,
                        liveSurfaceActive = false,
                        onOverlayDragged = onOverlayDragged,
                        onSelectOverlay = onSelectOverlay
                    )
                }
            }
        }

        // 3. Slim Bottom Director Dock (sits cleanly BELOW the 16:9 video — never covers the ticker bar!)
        BottomDirectorDock(
            state = state,
            onToggleLive = onToggleLive,
            onToggleRecord = onToggleRecord,
            onPickMedia = onPickMedia,
            onOpenSheet = onOpenSheet,
            onOpenCameraMode = onOpenCameraMode,
            onTriggerNamePlate = onTriggerNamePlate
        )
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
    liveSurfaceActive: Boolean,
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

        if (liveSurfaceActive && state.editOverlaysMode) {
            // Subtle hint badge while positioning overlays over the live 16:9 feed
            Surface(
                color = StudioObsidian.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .border(1.dp, StudioAmber.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "Drag boxes to reposition • Tap move icon when done",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Logo 1 draggable box
        if (s.showLogo) {
            DraggableOverlayHandle(
                label = "Logo 1",
                uri = s.logoUri,
                assetVersion = state.firestoreAssetVersion,
                showArtwork = !liveSurfaceActive,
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

        // Logo 2 draggable box
        if (s.showLogo2) {
            DraggableOverlayHandle(
                label = "Logo 2",
                uri = s.logo2Uri,
                assetVersion = state.firestoreAssetVersion,
                showArtwork = !liveSurfaceActive,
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
                showArtwork = !liveSurfaceActive,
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
        if (s.showVideoLogo) {
            DraggableOverlayHandle(
                label = "Video Logo",
                uri = s.videoLogoUri,
                showArtwork = !liveSurfaceActive,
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

        // Nameplate draggable box (matches redesigned 560x118 GL nameplate 1:1)
        if (s.showNamePlate) {
            val npW = with(density) { (560f * scaleX).toDp() }.coerceAtLeast(120.dp)
            val npH = with(density) { (118f * scaleY).toDp() }.coerceAtLeast(48.dp)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset((s.nameX * scaleX).roundToInt(), (s.nameY * scaleY).roundToInt())
                    }
                    .size(width = npW, height = npH)
                    .then(
                        if (liveSurfaceActive) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (state.selectedOverlay == OverlayType.NAMEPLATE) 2.dp else 1.5.dp,
                                    color = if (state.selectedOverlay == OverlayType.NAMEPLATE) LiveCrimson else Color.White.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                        } else {
                            Modifier
                        }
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
            ) {
                if (liveSurfaceActive) {
                    Text(
                        text = "Name Plate",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .background(LiveCrimson.copy(alpha = 0.85f), RoundedCornerShape(bottomStart = 6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                } else {
                    // Animated standby preview of the active (or first) redesigned two-tier Name Plate
                    val activeItem = s.namePlates.firstOrNull { it.id == state.activeNamePlateId }
                    val displayItem = activeItem ?: s.namePlates.firstOrNull()
                    val tSec = state.activeNamePlateProgress * NamePlateAnimTiming.TOTAL_SEC
                    val animScale = when {
                        activeItem == null -> 1f // static preview when idle in standby
                        tSec < NamePlateAnimTiming.IN_SEC -> (tSec / NamePlateAnimTiming.IN_SEC).coerceIn(0f, 1f)
                        tSec < NamePlateAnimTiming.IN_SEC + NamePlateAnimTiming.HOLD_SEC -> 1f
                        else -> (1f - (tSec - NamePlateAnimTiming.IN_SEC - NamePlateAnimTiming.HOLD_SEC) / NamePlateAnimTiming.OUT_SEC).coerceIn(0f, 1f)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = animScale
                                translationX = (1f - animScale) * -40f
                            },
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                                .background(Color.White)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(26.dp)
                                        .background(Color(0xFFD92534))
                                )
                                Text(
                                    displayItem?.title?.ifBlank { "Presenter" } ?: s.nameTitle.ifBlank { "Presenter" },
                                    color = Color(0xFF111111),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFDF4252))
                                .padding(start = 15.dp, end = 16.dp, top = 3.dp, bottom = 3.dp)
                        ) {
                            Text(
                                displayItem?.subtitle?.ifBlank { "MART Live News" } ?: s.nameSubtitle.ifBlank { "MART Live News" },
                                color = Color.White,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
    showArtwork: Boolean = true,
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
            .background(
                if (showArtwork && uri.isNotBlank()) Color.Transparent
                else if (!showArtwork) Color.Transparent
                else StudioObsidian.copy(alpha = 0.25f)
            )
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = if (selected) accentColor else Color.White.copy(alpha = 0.7f),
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
        if (showArtwork && uri.isNotBlank()) {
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
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .background(accentColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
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
            .background(StudioObsidian)
            .padding(horizontal = 10.dp, vertical = 4.dp)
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
    onTriggerNamePlate: (NamePlateItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioObsidian)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Dynamic Name Plate trigger row: 1 dedicated animated button per saved Name Plate!
        if (state.settings.showNamePlate) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.settings.namePlates.forEachIndexed { idx, plate ->
                    val isPlaying = state.activeNamePlateId == plate.id
                    Surface(
                        onClick = { onTriggerNamePlate(plate) },
                        color = if (isPlaying) LiveCrimson.copy(alpha = 0.28f) else StudioPanel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(
                                width = 1.dp,
                                color = if (isPlaying) LiveCrimson else StudioOutline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .testTag("nameplate_trigger_${idx}")
                    ) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Show ${plate.title}",
                                    tint = if (isPlaying) LiveCrimson else StudioAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = plate.title.ifBlank { "Plate ${idx + 1}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPlaying) Color.White else TextIce,
                                    maxLines = 1
                                )
                            }
                            if (isPlaying) {
                                Box(modifier = Modifier.matchParentSize()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .fillMaxWidth(state.activeNamePlateProgress.coerceIn(0f, 1f))
                                            .height(3.dp)
                                            .background(LiveCrimson)
                                    )
                                }
                            }
                        }
                    }
                }
                Surface(
                    onClick = { onOpenSheet(StudioSheet.TICKER) },
                    color = StudioSlate,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                        .testTag("add_nameplate_quick_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add or edit name plates",
                            tint = TallyGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Name Plate",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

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
                label = "Layers",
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
