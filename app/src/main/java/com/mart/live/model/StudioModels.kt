package com.mart.live.model

enum class OverlayType(val labelBn: String) {
    LOGO("Logo 1"),
    LOGO2("Logo 2"),
    BADGE("Badge"),
    VIDEO_LOGO("Video Logo"),
    NAMEPLATE("Name Plate")
}

enum class CameraSourceType(val labelBn: String) {
    LOCAL_PHONE("This Phone"),
    CAM_2("Cam 2"),
    CAM_3("Cam 3")
}

enum class StreamStatus(val labelBn: String) {
    IDLE("READY"),
    CONNECTING("CONNECTING..."),
    LIVE("LIVE"),
    RECONNECTING("RECONNECTING..."),
    ERROR("ERROR")
}

enum class StudioSheet {
    NONE,
    SETTINGS,
    BULLETIN,
    TICKER,
    MULTICAM,
    CAM_IPS
}

enum class FirestoreSyncStatus {
    IDLE,
    LOADING,
    LOADED,
    EMPTY,
    ERROR
}

data class BulletinLinkItem(
    val title: String,
    val url: String,
    val thumbnail: String = ""
)

data class NamePlateItem(
    val id: String,
    val title: String,
    val subtitle: String
)

object NamePlateAnimTiming {
    const val IN_SEC = 0.55f
    const val HOLD_SEC = 3.50f
    const val OUT_SEC = 0.50f
    const val TOTAL_SEC = IN_SEC + HOLD_SEC + OUT_SEC // 4.55s total

    fun totalSec(holdSec: Float): Float = IN_SEC + holdSec.coerceIn(1.5f, 10.0f) + OUT_SEC
}

enum class BroadcastPreset(
    val label: String,
    val width: Int,
    val height: Int,
    val bitrateKbps: Int,
    val fps: Int,
    val audioBitrateKbps: Int
) {
    DATA_SAVER("480p Saver", 854, 480, 1200, 30, 96),
    HD_720("720p HD", 1280, 720, 2500, 30, 128),
    PRO_1080("1080p Pro", 1920, 1080, 4500, 30, 192)
}

data class FirestoreAssetState(
    val status: FirestoreSyncStatus = FirestoreSyncStatus.IDLE,
    val layer1Loaded: Boolean = false,
    val layer2Loaded: Boolean = false,
    val layer3Loaded: Boolean = false,
    val logoLoaded: Boolean = false,
    val logoType: String = "",
    val logoVideoUrl: String = "",
    val otherLinksCount: Int = 0,
    val message: String = "Waiting to sync Firestore",
    val lastSyncedAtMs: Long = 0L
) {
    val hasAnyLayer: Boolean get() = layer1Loaded || layer2Loaded || layer3Loaded
    val hasAnyAsset: Boolean get() = hasAnyLayer || logoLoaded
}

data class ChromaLayerConfig(
    val id: Int,
    val labelBn: String,
    val enabled: Boolean = true,
    val imageUri: String = "",
    val keyColorHex: String = "#00FF00",
    val similarity: Float = 0.32f,
    val smoothness: Float = 0.12f
)

data class StudioSettings(
    val channelName: String = "",
    val rtmpUrl: String = "rtmp://a.rtmp.youtube.com/live2/",
    val streamKey: String = "",
    val videoWidth: Int = 1280,
    val videoHeight: Int = 720,
    val videoFps: Int = 30,
    val iFrameIntervalSec: Int = 2,
    val videoBitrateKbps: Int = 2500,
    val audioBitrateKbps: Int = 128,
    val audioSampleRate: Int = 44100,
    val audioStereo: Boolean = true,
    val echoCanceler: Boolean = true,
    val noiseSuppressor: Boolean = true,
    val micGain: Float = 1.0f,
    val adaptiveBitrate: Boolean = true,
    val forceBt709Color: Boolean = false,
    val forceFpsLimit: Boolean = true,
    val autoReconnect: Boolean = true,
    val reconnectDelaySec: Int = 5,
    val maxReconnectAttempts: Int = 0, // 0 = Unlimited
    val exponentialBackoff: Boolean = true,
    val tickerFps: Int = 30, // 15, 30, or 60
    val headline1Scale: Float = 1.0f,
    val headline2Scale: Float = 1.0f,
    val namePlateHoldSec: Float = NamePlateAnimTiming.HOLD_SEC,
    val logoSize: Float = 160f,
    val logo2Size: Float = 160f,
    val badgeSize: Float = 120f,
    val videoLogoSize: Float = 180f,
    val logoX: Float = 40f,
    val logoY: Float = 28f,
    val logo2X: Float = 40f,
    val logo2Y: Float = 150f,
    val badgeX: Float = 1120f,
    val badgeY: Float = 28f,
    val videoLogoX: Float = 1040f,
    val videoLogoY: Float = 180f,
    val nameX: Float = 36f,
    val nameY: Float = 480f,
    val logoUri: String = "",
    val logo2Uri: String = "",
    val badgeUri: String = "",
    val videoLogoUri: String = "",
    val showLogo: Boolean = true,
    val showLogo2: Boolean = false,
    val showBadge: Boolean = true,
    val showVideoLogo: Boolean = false,
    val showNamePlate: Boolean = true,
    val showTicker: Boolean = true,
    val nameTitle: String = "Presenter",
    val nameSubtitle: String = "MART Live News",
    val namePlates: List<NamePlateItem> = listOf(
        NamePlateItem(id = "np_1", title = "Presenter", subtitle = "MART Live News")
    ),
    // Exact Rover Bulletin dual-headline ticker fields
    val tickerText: String = "Breaking News: MART Live broadcast is now on air...",
    val title2Text: String = "Stay tuned for the latest updates in our next bulletin...",
    val scrollSpeedFactor: Float = 2.5f, // 0.5..6.0 (x60 px/s @ 1080p, scaled to 720p)
    val startTimeText: String = "07:00:00",
    val startTimeIsPm: Boolean = true,
    val useLiveClock: Boolean = true,
    val customDateText: String = "", // DD-MM-YYYY (blank = next Thursday)
    val tickerSpeed: Float = 135f,
    val bulletinMode: Boolean = false,
    val bulletinHeadline: String = "BULLETIN",
    val chromaLayers: List<ChromaLayerConfig> = listOf(
        ChromaLayerConfig(
            id = 1,
            labelBn = "Layer 1 (Green Screen & Headline Background)",
            enabled = true,
            keyColorHex = "#00FF00",
            similarity = 0.0f,
            smoothness = 0.08f
        ),
        ChromaLayerConfig(
            id = 2,
            labelBn = "Layer 2 (Headline & Bulletin Label PNG)",
            enabled = true,
            keyColorHex = "#00FF00",
            similarity = 0.36f,
            smoothness = 0.14f
        ),
        ChromaLayerConfig(
            id = 3,
            labelBn = "Layer 3 (Timer Box & Date Bar PNG)",
            enabled = true,
            keyColorHex = "#000000",
            similarity = 0.25f,
            smoothness = 0.10f
        )
    ),
    val cam1Ip: String = "",
    val cam2Ip: String = "",
    // Firestore bulletin asset source (public REST read — no hardcoded API keys)
    val firestoreProjectId: String = "rover-bulletin-headlines",
    val firestoreCollection: String = "layers",
    val firestoreDocumentId: String = "bulletinLayers",
    val firestoreAutoLoad: Boolean = true,
    val firestoreLogoUrl: String = ""
) {
    fun fullRtmpTarget(): String {
        val base = rtmpUrl.trim().trimEnd('/')
        val key = streamKey.trim()
        return if (base.isEmpty()) "" else if (key.isEmpty()) base else "$base/$key"
    }
}

data class TimerCycleState(
    val displayText: String = "07:00:00 PM",
    val isTimerPhase: Boolean = true,
    val alpha: Float = 1f,
    val translateXPx1080: Float = 0f
)

data class StudioUiState(
    val settings: StudioSettings = StudioSettings(),
    val streamStatus: StreamStatus = StreamStatus.IDLE,
    val isRecording: Boolean = false,
    val lastRecordingPath: String = "",
    val isMuted: Boolean = false,
    val isFrontCamera: Boolean = false,
    val activeCamera: CameraSourceType = CameraSourceType.LOCAL_PHONE,
    val elapsedSec: Long = 0L,
    val liveBitrateKbps: Int = 0,
    val liveFps: Int = 0,
    val abrTargetBitrateKbps: Int = 0,
    val statusDetail: String = "Ready for YouTube Live",
    val reconnectAttempt: Int = 0,
    val reconnectCountdownSec: Int = 0,
    val activeSheet: StudioSheet = StudioSheet.NONE,
    val editOverlaysMode: Boolean = false,
    val selectedOverlay: OverlayType? = null,
    val badgeFlipFront: Boolean = true,
    val hasPermissions: Boolean = false,
    val toastMessage: String? = null,
    val timerCycle: TimerCycleState = TimerCycleState(),
    val firestoreState: FirestoreAssetState = FirestoreAssetState(),
    val otherLinks: List<BulletinLinkItem> = emptyList(),
    // Cache-bust version incremented whenever Firestore refreshes local PNG files
    val firestoreAssetVersion: Int = 0,
    val activeNamePlateId: String? = null,
    val activeNamePlateProgress: Float = 0f
) {
    val isStreamingOrConnecting: Boolean
        get() = streamStatus == StreamStatus.LIVE ||
            streamStatus == StreamStatus.CONNECTING ||
            streamStatus == StreamStatus.RECONNECTING
}

object VirtualCanvas {
    const val WIDTH = 1280f
    const val HEIGHT = 720f
}
