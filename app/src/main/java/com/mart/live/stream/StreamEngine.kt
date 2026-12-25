package com.mart.live.stream

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.SurfaceHolder
import com.mart.live.graphics.OverlayRenderer
import com.mart.live.model.CameraSourceType
import com.mart.live.model.NamePlateAnimTiming
import com.mart.live.model.NamePlateItem
import com.mart.live.model.StreamStatus
import com.mart.live.model.StudioSettings
import com.mart.live.model.VirtualCanvas
import com.mart.live.rtsp.RtspSource
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.gl.render.filters.`object`.ImageObjectFilterRender
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.video.Camera2Source
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.library.generic.GenericStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StreamEngine(
    private val context: Context,
    private val overlayRenderer: OverlayRenderer,
    private val onStatusChanged: (StreamStatus, String) -> Unit,
    private val onBitrateUpdated: (Int) -> Unit,
    private val onReconnectCountdown: (attempt: Int, secondsLeft: Int) -> Unit,
    private val onRecordFinished: (String) -> Unit,
    private val onFpsUpdated: (Int) -> Unit = {},
    private val onAbrTargetUpdated: (Int) -> Unit = {}
) : ConnectChecker {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val tickerThread = HandlerThread("MartTickerThread").apply { start() }
    private val tickerHandler = Handler(tickerThread.looper)
    private val overlayThread = HandlerThread("MartOverlayThread").apply { start() }
    private val overlayHandler = Handler(overlayThread.looper)

    @Volatile private var tickerPaused = false
    @Volatile private var released = false
    @Volatile private var currentSettings = StudioSettings()
    private var genericStream: GenericStream? = null
    private var desiredStreaming = false
    private var reconnectAttempt = 0
    private var reconnectCountdown = 0
    private var activeSurface: Surface? = null
    private var lastSurfaceW = 1280
    private var lastSurfaceH = 720

    // GL overlay filters burned into RTMP & recording output
    private val bulletinBgFilter = ImageObjectFilterRender()
    private val bulletinMidFilter = ImageObjectFilterRender()
    private val bulletinFgFilter = ImageObjectFilterRender()
    private val logoFilter = ImageObjectFilterRender()
    private val logo2Filter = ImageObjectFilterRender()
    private val badgeFilter = ImageObjectFilterRender()
    private val videoLogoFilter = ImageObjectFilterRender()
    private val namePlateFilter = ImageObjectFilterRender()
    private val tickerFilter = ImageObjectFilterRender()
    private val timerFilter = ImageObjectFilterRender()
    private var filtersAttached = false
    @Volatile private var currentAssetVersion = 0

    private var textX1 = VirtualCanvas.WIDTH
    private var textX2 = VirtualCanvas.WIDTH
    private var lastTickerTickMs = 0L
    private val clockCycle = com.mart.live.util.BulletinClockCycle()
    private var badgeFront = true
    private val emptyBitmap: Bitmap by lazy { Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888) }
    private var lastLogoKey = ""
    private var lastLogo2Key = ""
    private var lastBadgeKey = ""
    private var lastVideoLogoKey = ""
    private var lastNamePlateKey = ""
    private var lastBulletinKey = ""

    // Animated Name Plate state (runs at 30 FPS ONLY while playing IN -> HOLD -> OUT)
    @Volatile private var activeAnimPlate: NamePlateItem? = null
    @Volatile private var animStartElapsedMs: Long = 0L
    @Volatile private var animHoldSec: Float = NamePlateAnimTiming.HOLD_SEC
    @Volatile private var showNamePlateForDrag = false
    private var lastDrawnAnimHoldDone = false

    // Adaptive Bitrate (ABR) & live encoder state
    private var lastAppliedVideoBitrateKbps = 0
    private var lastAppliedMicGain = -1f
    private var lastEncoderSignature = ""
    private var abrTargetKbps = 0
    private var abrLowStreak = 0
    private var abrHealthyStreak = 0
    private var abrLastChangeMs = 0L

    // Network auto-recovery callback (triggers immediate reconnect when Wi-Fi/4G returns)
    private var networkCallbackRegistered = false
    private val connectivityManager by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            mainHandler.post {
                if (!released && desiredStreaming && genericStream?.isStreaming == false && reconnectCountdown > 1) {
                    reconnectCountdown = 0
                    mainHandler.removeCallbacks(reconnectTick)
                    mainHandler.post(reconnectTick)
                }
            }
        }
    }

    private val reconnectTick = object : Runnable {
        override fun run() {
            if (!desiredStreaming || !currentSettings.autoReconnect) return
            if (reconnectCountdown > 0) {
                onReconnectCountdown(reconnectAttempt, reconnectCountdown)
                reconnectCountdown--
                mainHandler.postDelayed(this, 1000L)
            } else {
                val target = currentSettings.fullRtmpTarget()
                if (target.isNotEmpty()) {
                    onStatusChanged(StreamStatus.CONNECTING, "Reconnect attempt #$reconnectAttempt")
                    try {
                        startInternalStream(target)
                    } catch (t: Throwable) {
                        scheduleReconnect(t.message ?: "Connection failed")
                    }
                }
            }
        }
    }

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (released) return
            val nowMs = android.os.SystemClock.elapsedRealtime()
            val dtSec = if (lastTickerTickMs == 0L) 0.066f else ((nowMs - lastTickerTickMs) / 1000f).coerceIn(0f, 0.12f)
            lastTickerTickMs = nowMs

            val s = genericStream
            val settings = currentSettings
            if (!tickerPaused && s != null && (s.isOnPreview || s.isStreaming) && settings.showTicker && filtersAttached) {
                // Exact HTML speed: speed * 60 px/s @ 1080p -> scaled 2/3 for 720p; lower row is 0.9x
                val scrollAmount = settings.scrollSpeedFactor.coerceIn(0.5f, 6f) * 60f * (VirtualCanvas.WIDTH / 1920f) * dtSec
                textX1 -= scrollAmount
                textX2 -= scrollAmount * 0.9f

                val w1 = overlayRenderer.measureHeadlineWidth(settings.tickerText, isTopRow = true, fontScale = settings.headline1Scale)
                val w2 = overlayRenderer.measureHeadlineWidth(settings.title2Text, isTopRow = false, fontScale = settings.headline2Scale)
                if (textX1 < -w1 - 34f) textX1 = VirtualCanvas.WIDTH + 34f
                if (textX2 < -w2 - 34f) textX2 = VirtualCanvas.WIDTH + 34f

                val cycle = clockCycle.step(dtSec, settings)
                val hasCustomLayers = settings.bulletinMode &&
                    (settings.chromaLayers.getOrNull(1)?.imageUri?.isNotBlank() == true ||
                        settings.chromaLayers.getOrNull(2)?.imageUri?.isNotBlank() == true)
                try {
                    val bmp = overlayRenderer.drawBulletinTickerBar(
                        title1 = settings.tickerText,
                        title2 = settings.title2Text,
                        textX1 = textX1,
                        textX2 = textX2,
                        timerCycle = cycle,
                        bulletinLabel = if (settings.bulletinMode) settings.bulletinHeadline.ifBlank { "BULLETIN" } else "BULLETIN",
                        drawBoxes = !hasCustomLayers,
                        drawTimer = !hasCustomLayers,
                        headline1Scale = settings.headline1Scale,
                        headline2Scale = settings.headline2Scale
                    )
                    tickerFilter.setImage(bmp)
                    if (hasCustomLayers) {
                        val timerBmp = overlayRenderer.drawTimerOverlayOnly(cycle)
                        timerFilter.setImage(timerBmp)
                    } else {
                        clearFilter(timerFilter)
                    }
                } catch (_: Throwable) {
                    // Ignore transient GL errors during surface lifecycle
                }
            }
            if (!released) {
                val frameDelayMs = when (settings.tickerFps) {
                    60 -> 17L
                    15 -> 66L
                    else -> 33L
                }
                tickerHandler.postDelayed(this, frameDelayMs)
            }
        }
    }

    private val overlayApplyRunnable = Runnable {
        if (!released) {
            applyOverlays(currentSettings, badgeFront)
        }
    }

    private val namePlateAnimRunnable = object : Runnable {
        override fun run() {
            if (released) return
            val plate = activeAnimPlate ?: return
            if (!filtersAttached || !currentSettings.showNamePlate) {
                activeAnimPlate = null
                clearFilter(namePlateFilter)
                return
            }
            val elapsedSec = ((android.os.SystemClock.elapsedRealtime() - animStartElapsedMs) / 1000f)
                .coerceAtLeast(0f)
            val hold = animHoldSec
            val totalSec = NamePlateAnimTiming.totalSec(hold)
            if (elapsedSec >= totalSec) {
                activeAnimPlate = null
                lastNamePlateKey = "OFF"
                lastDrawnAnimHoldDone = false
                if (showNamePlateForDrag) {
                    applyOverlays(currentSettings, badgeFront)
                } else {
                    try {
                        clearFilter(namePlateFilter)
                    } catch (_: Throwable) {
                    }
                }
                return
            }

            val inHold = elapsedSec >= (NamePlateAnimTiming.IN_SEC + 0.45f) &&
                elapsedSec < (NamePlateAnimTiming.IN_SEC + hold)

            try {
                if (!inHold || !lastDrawnAnimHoldDone) {
                    val bmp = overlayRenderer.drawAnimatedNamePlateBitmap(
                        title = plate.title,
                        subtitle = plate.subtitle,
                        animElapsedSec = elapsedSec,
                        holdSec = hold
                    )
                    namePlateFilter.setImage(bmp)
                    placeFilter(namePlateFilter, currentSettings.nameX, currentSettings.nameY, 560f, 118f)
                    lastDrawnAnimHoldDone = inHold
                }
            } catch (_: Throwable) {
            }

            // 30 FPS during IN/OUT/sheen; chill 100ms check during static hold to save battery
            val nextDelay = if (inHold) 100L else 33L
            overlayHandler.postDelayed(this, nextDelay)
        }
    }

    fun triggerNamePlate(item: NamePlateItem) {
        if (released || !currentSettings.showNamePlate) return
        activeAnimPlate = item
        animHoldSec = currentSettings.namePlateHoldSec.coerceIn(1.5f, 10.0f)
        animStartElapsedMs = android.os.SystemClock.elapsedRealtime()
        lastDrawnAnimHoldDone = false
        lastNamePlateKey = "ANIM:${item.id}"
        overlayHandler.removeCallbacks(namePlateAnimRunnable)
        overlayHandler.post(namePlateAnimRunnable)
    }

    fun setDragModePreview(enabled: Boolean) {
        if (showNamePlateForDrag == enabled) return
        showNamePlateForDrag = enabled
        overlayHandler.removeCallbacks(overlayApplyRunnable)
        overlayHandler.post(overlayApplyRunnable)
    }

    fun setTickerPaused(paused: Boolean) {
        tickerPaused = paused
        if (!paused) lastTickerTickMs = 0L
    }

    fun ensureInitialized(settings: StudioSettings): GenericStream {
        currentSettings = settings
        genericStream?.let { return it }
        val stream = GenericStream(context, this, Camera2Source(context), MicrophoneSource())
        stream.setFpsListener { fps ->
            mainHandler.post { onFpsUpdated(fps) }
        }
        genericStream = stream
        registerNetworkCallbackIfNeeded()
        tickerHandler.removeCallbacks(tickerRunnable)
        tickerHandler.post(tickerRunnable)
        return stream
    }

    private fun registerNetworkCallbackIfNeeded() {
        if (networkCallbackRegistered) return
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        } catch (_: Throwable) {
        }
    }

    fun attachSurface(holder: SurfaceHolder, settings: StudioSettings) {
        currentSettings = settings
        val surface = holder.surface
        if (surface == null || !surface.isValid) return
        val stream = ensureInitialized(settings)
        activeSurface = surface
        val width = holder.surfaceFrame.width().takeIf { it > 0 } ?: 1280
        val height = holder.surfaceFrame.height().takeIf { it > 0 } ?: 720
        lastSurfaceW = width
        lastSurfaceH = height

        try {
            if (!stream.isOnPreview) {
                prepareEncoders(stream, settings)
                stream.startPreview(surface, width, height)
                attachFiltersIfNeeded(stream)
                applyOverlays(settings, badgeFront)
            }
        } catch (t: Throwable) {
            onStatusChanged(StreamStatus.ERROR, "Camera failed to start: ${t.message ?: "Unknown error"}")
        }
    }

    fun surfaceChanged(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        lastSurfaceW = width
        lastSurfaceH = height
        try {
            val stream = genericStream ?: return
            if (stream.isOnPreview) {
                stream.getGlInterface().setPreviewResolution(width, height)
            }
        } catch (_: Throwable) {
        }
    }

    fun detachSurface() {
        activeSurface = null
        try {
            genericStream?.let { if (it.isOnPreview) it.stopPreview() }
        } catch (_: Throwable) {
        }
    }

    private fun encoderSignature(s: StudioSettings): String =
        "${s.videoWidth}x${s.videoHeight}@${s.videoFps}|g${s.iFrameIntervalSec}|b${s.videoBitrateKbps}|a${s.audioSampleRate}/${s.audioStereo}/${s.audioBitrateKbps}/${s.echoCanceler}/${s.noiseSuppressor}|bt${s.forceBt709Color}|fl${s.forceFpsLimit}"

    private fun prepareEncoders(stream: GenericStream, settings: StudioSettings) {
        val safeW = settings.videoWidth.coerceIn(640, 1920)
        val safeH = settings.videoHeight.coerceIn(360, 1080)
        val safeFps = settings.videoFps.coerceIn(15, 60)
        val safeGop = settings.iFrameIntervalSec.coerceIn(1, 5)
        val safeBitrate = settings.videoBitrateKbps.coerceIn(600, 10000)

        var videoOk = try {
            stream.prepareVideo(
                safeW,
                safeH,
                safeBitrate * 1000,
                safeFps,
                safeGop,
                0
            )
        } catch (_: Throwable) {
            false
        }
        // Safe fallback to 1280x720@30 if device/emulator rejects higher encoder profile
        if (!videoOk && (safeW != 1280 || safeH != 720 || safeFps != 30)) {
            videoOk = try {
                stream.prepareVideo(1280, 720, 2_500_000, 30, 2, 0)
            } catch (_: Throwable) {
                false
            }
        }
        // Must run AFTER prepareVideo so getVideoEncoder().getFps() reflects the configured FPS
        try {
            stream.forceFpsLimit(settings.forceFpsLimit)
            stream.forceBt709Color(settings.forceBt709Color)
        } catch (_: Throwable) {
        }
        val audioOk = try {
            stream.prepareAudio(
                settings.audioSampleRate,
                settings.audioStereo,
                settings.audioBitrateKbps.coerceIn(48, 256) * 1000,
                settings.echoCanceler,
                settings.noiseSuppressor
            )
        } catch (_: Throwable) {
            false
        }
        applyMicrophoneGain(stream, settings.micGain)
        lastAppliedVideoBitrateKbps = safeBitrate
        abrTargetKbps = safeBitrate
        lastEncoderSignature = encoderSignature(settings)
        if (!videoOk || !audioOk) {
            onStatusChanged(StreamStatus.ERROR, "Encoder setup failed (${safeW}x${safeH}@${safeFps})")
        }
    }

    private fun applyMicrophoneGain(stream: GenericStream, gain: Float) {
        try {
            val audio = stream.audioSource
            if (audio is MicrophoneSource) {
                val clamped = gain.coerceIn(0f, 2.5f)
                if (kotlin.math.abs(clamped - lastAppliedMicGain) > 0.01f) {
                    audio.microphoneVolume = clamped
                    lastAppliedMicGain = clamped
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun attachFiltersIfNeeded(stream: GenericStream) {
        if (filtersAttached) return
        try {
            val gl = stream.getGlInterface()
            // Exact Rover Bulletin HTML z-order:
            // Layer 1 -> Scrolling Headlines -> Layer 2 -> Layer 3 -> Timer/Date -> Logos & Name Plate
            gl.addFilter(bulletinBgFilter)
            gl.addFilter(tickerFilter)
            gl.addFilter(bulletinMidFilter)
            gl.addFilter(bulletinFgFilter)
            gl.addFilter(timerFilter)
            gl.addFilter(logoFilter)
            gl.addFilter(logo2Filter)
            gl.addFilter(badgeFilter)
            gl.addFilter(videoLogoFilter)
            gl.addFilter(namePlateFilter)
            filtersAttached = true
        } catch (_: Throwable) {
        }
    }

    fun updateSettings(settings: StudioSettings, showBadgeFront: Boolean, assetVersion: Int = 0) {
        currentSettings = settings
        badgeFront = showBadgeFront
        genericStream?.let { stream ->
            applyMicrophoneGain(stream, settings.micGain)
            if (stream.isStreaming && settings.videoBitrateKbps != lastAppliedVideoBitrateKbps) {
                try {
                    val targetKbps = settings.videoBitrateKbps.coerceIn(600, 10000)
                    stream.setVideoBitrateOnFly(targetKbps * 1000)
                    lastAppliedVideoBitrateKbps = targetKbps
                    abrTargetKbps = targetKbps
                    onAbrTargetUpdated(targetKbps)
                } catch (_: Throwable) {
                }
            }
        }
        if (assetVersion != currentAssetVersion) {
            currentAssetVersion = assetVersion
            lastBulletinKey = ""
            lastLogoKey = ""
            lastLogo2Key = ""
            lastBadgeKey = ""
            overlayRenderer.clearAllCache()
        }
        // Coalesce rapid drag/slider events onto background thread so UI never drops frames
        overlayHandler.removeCallbacks(overlayApplyRunnable)
        overlayHandler.postDelayed(overlayApplyRunnable, 16L)
    }

    fun requestKeyframe() {
        try {
            genericStream?.let { if (it.isStreaming) it.requestKeyframe() }
        } catch (_: Throwable) {
        }
    }

    fun onTrimMemory() {
        overlayRenderer.clearAllCache()
    }

    private fun applyOverlays(settings: StudioSettings, showBadgeFront: Boolean) {
        if (!filtersAttached) return
        try {
            // 3 Chroma-Keyed / Transparent Firestore Bulletin Layers
            val bulletinKey = if (settings.bulletinMode) {
                "v$currentAssetVersion|${settings.bulletinHeadline}|${settings.chromaLayers.joinToString(";") { "${it.id}:${it.enabled}:${it.imageUri}:${it.keyColorHex}:${it.similarity}:${it.smoothness}" }}"
            } else {
                "OFF"
            }
            if (bulletinKey != lastBulletinKey) {
                lastBulletinKey = bulletinKey
                if (settings.bulletinMode) {
                    val layers = settings.chromaLayers
                    setLayerBitmap(bulletinBgFilter, layers.getOrNull(0)?.let { overlayRenderer.drawBulletinLayerBitmap(it, "") })
                    setLayerBitmap(bulletinMidFilter, layers.getOrNull(1)?.let { overlayRenderer.drawBulletinLayerBitmap(it, "") })
                    setLayerBitmap(bulletinFgFilter, layers.getOrNull(2)?.let { overlayRenderer.drawBulletinLayerBitmap(it, settings.bulletinHeadline) })
                } else {
                    clearFilter(bulletinBgFilter)
                    clearFilter(bulletinMidFilter)
                    clearFilter(bulletinFgFilter)
                }
            }

            // Logo 1 (visible in both normal mode & Bulletin mode, matching attached HTML)
            if (settings.showLogo) {
                val key = "v$currentAssetVersion|ON:${settings.logoUri}"
                if (key != lastLogoKey) {
                    lastLogoKey = key
                    logoFilter.setImage(overlayRenderer.drawLogoBitmap(settings.logoUri, "MART"))
                }
                placeFilter(logoFilter, settings.logoX, settings.logoY, settings.logoSize, settings.logoSize)
            } else if (lastLogoKey != "OFF") {
                lastLogoKey = "OFF"
                clearFilter(logoFilter)
            }

            // Logo 2 (second draggable logo)
            if (settings.showLogo2) {
                val key = "v$currentAssetVersion|ON:${settings.logo2Uri}"
                if (key != lastLogo2Key) {
                    lastLogo2Key = key
                    logo2Filter.setImage(overlayRenderer.drawLogoBitmap(settings.logo2Uri, "LIVE"))
                }
                placeFilter(logo2Filter, settings.logo2X, settings.logo2Y, settings.logo2Size, settings.logo2Size)
            } else if (lastLogo2Key != "OFF") {
                lastLogo2Key = "OFF"
                clearFilter(logo2Filter)
            }

            // Flipping badge: if Channel Name is provided, show ONLY the LIVE indicator
            if (settings.showBadge) {
                val effectiveFront = if (settings.channelName.isNotBlank()) false else showBadgeFront
                val key = "ON:${settings.badgeUri}:$effectiveFront"
                if (key != lastBadgeKey) {
                    lastBadgeKey = key
                    badgeFilter.setImage(overlayRenderer.drawBadgeBitmap(settings.badgeUri, effectiveFront))
                }
                placeFilter(badgeFilter, settings.badgeX, settings.badgeY, settings.badgeSize, settings.badgeSize)
            } else if (lastBadgeKey != "OFF") {
                lastBadgeKey = "OFF"
                clearFilter(badgeFilter)
            }

            // Video logo (image/frame fallback overlay)
            if (settings.showVideoLogo && !settings.bulletinMode) {
                val key = "ON:${settings.videoLogoUri}"
                if (key != lastVideoLogoKey) {
                    lastVideoLogoKey = key
                    videoLogoFilter.setImage(overlayRenderer.drawLogoBitmap(settings.videoLogoUri, "TV"))
                }
                placeFilter(
                    videoLogoFilter,
                    settings.videoLogoX,
                    settings.videoLogoY,
                    settings.videoLogoSize,
                    settings.videoLogoSize
                )
            } else if (lastVideoLogoKey != "OFF") {
                lastVideoLogoKey = "OFF"
                clearFilter(videoLogoFilter)
            }

            // Name plate: shown dynamically during IN->3.5s->OUT animation OR statically while dragging
            if (activeAnimPlate != null && settings.showNamePlate) {
                placeFilter(namePlateFilter, settings.nameX, settings.nameY, 560f, 118f)
            } else if (settings.showNamePlate && showNamePlateForDrag) {
                val previewPlate = settings.namePlates.firstOrNull()
                val title = previewPlate?.title ?: settings.nameTitle
                val subtitle = previewPlate?.subtitle ?: settings.nameSubtitle
                val key = "DRAG:$title|$subtitle"
                if (key != lastNamePlateKey) {
                    lastNamePlateKey = key
                    namePlateFilter.setImage(
                        overlayRenderer.drawNamePlateBitmap(title, subtitle)
                    )
                }
                placeFilter(namePlateFilter, settings.nameX, settings.nameY, 560f, 118f)
            } else if (lastNamePlateKey != "OFF") {
                lastNamePlateKey = "OFF"
                clearFilter(namePlateFilter)
            }

            // Dual-line Rover Bulletin ticker bar position (y = 632..720, height = 88px)
            if (settings.showTicker) {
                placeFilter(tickerFilter, 0f, 632f, VirtualCanvas.WIDTH, 88f)
                val hasCustomLayers = settings.bulletinMode &&
                    (settings.chromaLayers.getOrNull(1)?.imageUri?.isNotBlank() == true ||
                        settings.chromaLayers.getOrNull(2)?.imageUri?.isNotBlank() == true)
                if (hasCustomLayers) {
                    placeFilter(timerFilter, 1088f, 632f, 220f, 88f)
                } else {
                    clearFilter(timerFilter)
                }
            } else {
                clearFilter(tickerFilter)
                clearFilter(timerFilter)
            }
        } catch (_: Throwable) {
        }
    }

    private fun setLayerBitmap(filter: ImageObjectFilterRender, bmp: Bitmap?) {
        if (bmp != null) {
            filter.setImage(bmp)
            filter.setScale(100f, 100f)
            filter.setPosition(0f, 0f)
        } else {
            clearFilter(filter)
        }
    }

    private fun clearFilter(filter: ImageObjectFilterRender) {
        filter.setImage(emptyBitmap)
        filter.setScale(0.1f, 0.1f)
        filter.setPosition(-10f, -10f)
    }

    private fun placeFilter(
        filter: ImageObjectFilterRender,
        xPx: Float,
        yPx: Float,
        wPx: Float,
        hPx: Float
    ) {
        val wPercent = (wPx / VirtualCanvas.WIDTH * 100f).coerceIn(1f, 100f)
        val hPercent = (hPx / VirtualCanvas.HEIGHT * 100f).coerceIn(1f, 100f)
        val xPercent = (xPx / VirtualCanvas.WIDTH * 100f).coerceIn(0f, 100f)
        val yPercent = (yPx / VirtualCanvas.HEIGHT * 100f).coerceIn(0f, 100f)
        filter.setScale(wPercent, hPercent)
        filter.setPosition(xPercent, yPercent)
    }

    fun startStreaming(settings: StudioSettings): Boolean {
        currentSettings = settings
        val target = settings.fullRtmpTarget()
        if (target.isBlank() || settings.streamKey.isBlank()) {
            onStatusChanged(StreamStatus.ERROR, "Enter YouTube Stream Key in Settings first")
            return false
        }
        desiredStreaming = true
        reconnectAttempt = 0
        mainHandler.removeCallbacks(reconnectTick)
        onStatusChanged(StreamStatus.CONNECTING, "Connecting to YouTube Live...")
        return try {
            startInternalStream(target)
            true
        } catch (t: Throwable) {
            scheduleReconnect(t.message ?: "Connection failed")
            false
        }
    }

    private fun startInternalStream(target: String) {
        val stream = ensureInitialized(currentSettings)
        if (!stream.isStreaming) {
            val sig = encoderSignature(currentSettings)
            if (!stream.isOnPreview || sig != lastEncoderSignature) {
                prepareEncoders(stream, currentSettings)
            }
            abrLowStreak = 0
            abrHealthyStreak = 0
            abrTargetKbps = currentSettings.videoBitrateKbps
            abrLastChangeMs = android.os.SystemClock.elapsedRealtime()
            onAbrTargetUpdated(abrTargetKbps)
            stream.startStream(target)
        }
    }

    fun stopStreaming() {
        desiredStreaming = false
        reconnectAttempt = 0
        mainHandler.removeCallbacks(reconnectTick)
        try {
            genericStream?.let { if (it.isStreaming) it.stopStream() }
        } catch (_: Throwable) {
        }
        onStatusChanged(StreamStatus.IDLE, "Live stream stopped")
    }

    fun toggleRecording(): Boolean {
        val stream = genericStream ?: return false
        return try {
            if (stream.isRecording) {
                stream.stopRecord()
                false
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "MARTLive")
                if (!dir.exists()) dir.mkdirs()
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val file = File(dir, "MART_$stamp.mp4")
                stream.startRecord(file.absolutePath) { status ->
                    if (status.name.equals("STOPPED", ignoreCase = true)) {
                        onRecordFinished(file.absolutePath)
                    }
                }
                true
            }
        } catch (t: Throwable) {
            onStatusChanged(StreamStatus.ERROR, "Recording error: ${t.message ?: ""}")
            false
        }
    }

    fun setMuted(muted: Boolean) {
        try {
            val audio = genericStream?.audioSource
            if (audio is MicrophoneSource) {
                if (muted) audio.mute() else audio.unMute()
            }
        } catch (_: Throwable) {
        }
    }

    fun switchFrontBackCamera() {
        try {
            val video = genericStream?.videoSource
            if (video is Camera2Source) {
                video.switchCamera()
            }
        } catch (_: Throwable) {
        }
    }

    fun switchVideoSource(sourceType: CameraSourceType, ip: String): Boolean {
        val stream = genericStream ?: return false
        return try {
            when (sourceType) {
                CameraSourceType.LOCAL_PHONE -> {
                    stream.changeVideoSource(Camera2Source(context))
                }
                CameraSourceType.CAM_2, CameraSourceType.CAM_3 -> {
                    if (ip.isBlank()) return false
                    stream.changeVideoSource(RtspSource(context, "rtsp://${ip.trim()}:8554/"))
                }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun isCurrentlyStreaming(): Boolean = genericStream?.isStreaming == true

    private fun scheduleReconnect(reason: String) {
        if (!desiredStreaming || !currentSettings.autoReconnect) {
            onStatusChanged(StreamStatus.ERROR, reason)
            return
        }
        val maxAttempts = currentSettings.maxReconnectAttempts
        if (maxAttempts > 0 && reconnectAttempt >= maxAttempts) {
            desiredStreaming = false
            onStatusChanged(StreamStatus.ERROR, "Reconnect limit reached ($maxAttempts): $reason")
            return
        }
        reconnectAttempt++
        val baseDelay = currentSettings.reconnectDelaySec.coerceAtLeast(2)
        reconnectCountdown = if (currentSettings.exponentialBackoff) {
            val multiplier = Math.pow(1.5, (reconnectAttempt - 1).coerceAtMost(6).toDouble())
            (baseDelay * multiplier).toInt().coerceAtMost(60)
        } else {
            baseDelay
        }
        onStatusChanged(StreamStatus.RECONNECTING, "Reconnecting ($reconnectAttempt): $reason")
        mainHandler.removeCallbacks(reconnectTick)
        mainHandler.post(reconnectTick)
    }

    fun release() {
        released = true
        activeAnimPlate = null
        desiredStreaming = false
        if (networkCallbackRegistered) {
            try {
                connectivityManager?.unregisterNetworkCallback(networkCallback)
            } catch (_: Throwable) {
            }
            networkCallbackRegistered = false
        }
        mainHandler.removeCallbacks(reconnectTick)
        tickerHandler.removeCallbacksAndMessages(null)
        overlayHandler.removeCallbacksAndMessages(null)
        try {
            genericStream?.let {
                if (it.isRecording) it.stopRecord()
                if (it.isStreaming) it.stopStream()
                if (it.isOnPreview) it.stopPreview()
                it.release()
            }
        } catch (_: Throwable) {
        }
        genericStream = null
        filtersAttached = false
        try {
            tickerThread.quitSafely()
            overlayThread.quitSafely()
        } catch (_: Throwable) {
        }
        overlayRenderer.clearAllCache()
    }

    // ConnectChecker callbacks
    override fun onConnectionStarted(url: String) {
        mainHandler.post {
            onStatusChanged(StreamStatus.CONNECTING, "Connecting to YouTube Live...")
        }
    }

    override fun onConnectionSuccess() {
        reconnectAttempt = 0
        mainHandler.removeCallbacks(reconnectTick)
        val s = currentSettings
        mainHandler.post {
            onStatusChanged(
                StreamStatus.LIVE,
                "YouTube Live active (${s.videoHeight}p@${s.videoFps})"
            )
        }
    }

    override fun onConnectionFailed(reason: String) {
        mainHandler.post {
            scheduleReconnect(reason.ifBlank { "Connection failed" })
        }
    }

    override fun onNewBitrate(bitrate: Long) {
        val kbps = (bitrate / 1000L).toInt()
        val s = currentSettings
        val stream = genericStream
        if (s.adaptiveBitrate && stream != null && stream.isStreaming && abrTargetKbps > 0) {
            val now = android.os.SystemClock.elapsedRealtime()
            val configuredMax = s.videoBitrateKbps.coerceAtLeast(800)
            if (kbps in 1 until (abrTargetKbps * 0.65f).toInt()) {
                abrLowStreak++
                abrHealthyStreak = 0
                if (abrLowStreak >= 3 && now - abrLastChangeMs > 6000L && abrTargetKbps > 800) {
                    val nextKbps = (abrTargetKbps * 0.8f).toInt().coerceAtLeast(800)
                    try {
                        stream.setVideoBitrateOnFly(nextKbps * 1000)
                        abrTargetKbps = nextKbps
                        lastAppliedVideoBitrateKbps = nextKbps
                        abrLastChangeMs = now
                        abrLowStreak = 0
                        mainHandler.post { onAbrTargetUpdated(nextKbps) }
                    } catch (_: Throwable) {
                    }
                }
            } else if (kbps >= (abrTargetKbps * 0.9f).toInt()) {
                abrLowStreak = 0
                abrHealthyStreak++
                if (abrHealthyStreak >= 6 && now - abrLastChangeMs > 10000L && abrTargetKbps < configuredMax) {
                    val nextKbps = (abrTargetKbps + 300).coerceAtMost(configuredMax)
                    try {
                        stream.setVideoBitrateOnFly(nextKbps * 1000)
                        abrTargetKbps = nextKbps
                        lastAppliedVideoBitrateKbps = nextKbps
                        abrLastChangeMs = now
                        abrHealthyStreak = 0
                        mainHandler.post { onAbrTargetUpdated(nextKbps) }
                    } catch (_: Throwable) {
                    }
                }
            }
        }
        mainHandler.post {
            onBitrateUpdated(kbps)
        }
    }

    override fun onDisconnect() {
        mainHandler.post {
            if (desiredStreaming) {
                scheduleReconnect("Connection lost")
            } else {
                onStatusChanged(StreamStatus.IDLE, "Live stream stopped")
            }
        }
    }

    override fun onAuthError() {
        desiredStreaming = false
        mainHandler.post {
            onStatusChanged(StreamStatus.ERROR, "Invalid Stream Key or unauthorized")
        }
    }

    override fun onAuthSuccess() {
        // Wait for onConnectionSuccess
    }
}
