package com.mart.live

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.mart.live.graphics.OverlayRenderer
import com.mart.live.model.CameraSourceType
import com.mart.live.model.StudioSheet
import com.mart.live.stream.StreamEngine
import com.mart.live.ui.BulletinDialogSheet
import com.mart.live.ui.CamIpDialog
import com.mart.live.ui.MultiCamDialog
import com.mart.live.ui.SettingsDialogSheet
import com.mart.live.ui.StudioScreen
import com.mart.live.ui.StudioViewModel
import com.mart.live.ui.TickerNamePlateDialogSheet
import com.mart.live.ui.theme.MartLiveTheme

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()
    private lateinit var overlayRenderer: OverlayRenderer
    private lateinit var streamEngine: StreamEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        overlayRenderer = OverlayRenderer(this)
        streamEngine = StreamEngine(
            context = this,
            overlayRenderer = overlayRenderer,
            onStatusChanged = { status, detail ->
                viewModel.updateStreamStatus(status, detail)
            },
            onBitrateUpdated = { kbps ->
                viewModel.updateLiveBitrate(kbps)
            },
            onReconnectCountdown = { attempt, sec ->
                viewModel.updateReconnectCountdown(attempt, sec)
            },
            onRecordFinished = { path ->
                runOnUiThread { viewModel.onRecordingSaved(path) }
            },
            onFpsUpdated = { fps ->
                viewModel.updateLiveFps(fps)
            },
            onAbrTargetUpdated = { targetKbps ->
                viewModel.updateAbrTarget(targetKbps)
            }
        )

        viewModel.setPermissionsGranted(hasCameraAndAudioPermission())

        setContent {
            MartLiveTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var pendingPickTarget by remember { mutableStateOf("logo") }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    val granted = results.values.all { it }
                    viewModel.setPermissionsGranted(granted)
                    if (!granted) {
                        viewModel.showToast("Camera and Microphone permissions are required to go live")
                    }
                }

                // Zero-permission Android Photo Picker (Google Play policy compliant)
                val photoPickerLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Throwable) {
                            // Some providers don't support persistable URI permissions
                        }
                        overlayRenderer.clearCacheFor(uri.toString())
                        viewModel.setMediaUri(pendingPickTarget, uri.toString())
                        viewModel.showToast("Image updated")
                    }
                }

                // Zero-permission SAF Backup Export (.json)
                val exportBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        val json = viewModel.exportSafeConfigJson()
                        lifecycleScope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching {
                                    contentResolver.openOutputStream(uri)?.use { out ->
                                        out.write(json.toByteArray(Charsets.UTF_8))
                                    } ?: error("Unable to open destination file")
                                }.isSuccess
                            }
                            viewModel.showToast(
                                if (ok) "Backup file saved (Stream Key excluded)"
                                else "Failed to save backup file"
                            )
                        }
                    }
                }

                // Zero-permission SAF Backup Import (.json)
                val importBackupLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        lifecycleScope.launch {
                            val contentResult = withContext(Dispatchers.IO) {
                                runCatching {
                                    contentResolver.openInputStream(uri)?.use { input ->
                                        input.bufferedReader(Charsets.UTF_8).readText()
                                    } ?: error("Unable to read backup file")
                                }
                            }
                            contentResult.fold(
                                onSuccess = { raw -> viewModel.importConfigJson(raw) },
                                onFailure = { viewModel.showToast("Failed to read backup file") }
                            )
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    if (!hasCameraAndAudioPermission()) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    }
                }

                // Push overlay / settings / badge flip / Firestore refresh changes live to GL filter engine
                LaunchedEffect(state.settings, state.badgeFlipFront, state.firestoreAssetVersion) {
                    streamEngine.updateSettings(
                        settings = state.settings,
                        showBadgeFront = state.badgeFlipFront,
                        assetVersion = state.firestoreAssetVersion
                    )
                }

                // Show static nameplate inside GL only while user is actively repositioning overlays
                LaunchedEffect(state.editOverlaysMode) {
                    streamEngine.setDragModePreview(state.editOverlaysMode)
                }

                LaunchedEffect(state.toastMessage) {
                    state.toastMessage?.let { msg ->
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                        viewModel.consumeToast()
                    }
                }

                StudioScreen(
                    state = state,
                    timerCycleFlow = viewModel.timerCycle,
                    onSurfaceCreated = { holder ->
                        streamEngine.attachSurface(holder, state.settings)
                    },
                    onSurfaceChanged = { w, h ->
                        streamEngine.surfaceChanged(w, h)
                    },
                    onSurfaceDestroyed = {
                        streamEngine.detachSurface()
                    },
                    onRequestPermissions = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    },
                    onToggleLive = {
                        if (state.isStreamingOrConnecting) {
                            streamEngine.stopStreaming()
                        } else {
                            if (state.settings.streamKey.isBlank()) {
                                viewModel.showToast("Enter your YouTube Stream Key in Settings first")
                                viewModel.openSheet(StudioSheet.SETTINGS)
                            } else {
                                streamEngine.startStreaming(state.settings)
                            }
                        }
                    },
                    onToggleRecord = {
                        val recording = streamEngine.toggleRecording()
                        viewModel.setRecording(recording)
                        viewModel.showToast(if (recording) "Recording started" else "Recording stopped")
                    },
                    onToggleMute = {
                        val muted = viewModel.toggleMute()
                        streamEngine.setMuted(muted)
                        viewModel.showToast(if (muted) "Microphone muted" else "Microphone unmuted")
                    },
                    onFlipCamera = {
                        viewModel.toggleFrontCamera()
                        streamEngine.switchFrontBackCamera()
                    },
                    onPickMedia = { target ->
                        pendingPickTarget = target
                        val type = if (target == "videologo") {
                            ActivityResultContracts.PickVisualMedia.ImageAndVideo
                        } else {
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        }
                        photoPickerLauncher.launch(PickVisualMediaRequest(type))
                    },
                    onOpenSheet = { sheet -> viewModel.openSheet(sheet) },
                    onOpenCameraMode = {
                        if (streamEngine.isCurrentlyStreaming() || state.isStreamingOrConnecting) {
                            viewModel.showToast("Stop live stream first")
                        } else {
                            startActivity(Intent(this@MainActivity, CameraActivity::class.java))
                        }
                    },
                    onToggleEditOverlays = { viewModel.toggleEditOverlaysMode() },
                    onOverlayDragged = { overlay, dx, dy ->
                        viewModel.onOverlayDragged(overlay, dx, dy)
                    },
                    onSelectOverlay = { viewModel.selectOverlay(it) },
                    onSyncFirestore = { viewModel.syncFromFirestore(manual = true) },
                    onTriggerNamePlate = { item ->
                        viewModel.triggerNamePlate(item)
                        streamEngine.triggerNamePlate(item)
                    }
                )

                // Modals & Studio Drawers
                when (state.activeSheet) {
                    StudioSheet.MULTICAM -> {
                        MultiCamDialog(
                            activeCamera = state.activeCamera,
                            cam1Ip = state.settings.cam1Ip,
                            cam2Ip = state.settings.cam2Ip,
                            onSelectSource = { source ->
                                when (source) {
                                    CameraSourceType.LOCAL_PHONE -> {
                                        if (streamEngine.switchVideoSource(source, "")) {
                                            viewModel.setActiveCamera(source)
                                            viewModel.showToast("Switched to This Phone")
                                        }
                                        viewModel.closeSheet()
                                    }
                                    CameraSourceType.CAM_2 -> {
                                        val ip = state.settings.cam1Ip
                                        if (ip.isBlank()) {
                                            viewModel.openSheet(StudioSheet.CAM_IPS)
                                        } else {
                                            if (streamEngine.switchVideoSource(source, ip)) {
                                                viewModel.setActiveCamera(source)
                                                viewModel.showToast("Connected to Cam 2 ($ip)")
                                            }
                                            viewModel.closeSheet()
                                        }
                                    }
                                    CameraSourceType.CAM_3 -> {
                                        val ip = state.settings.cam2Ip
                                        if (ip.isBlank()) {
                                            viewModel.openSheet(StudioSheet.CAM_IPS)
                                        } else {
                                            if (streamEngine.switchVideoSource(source, ip)) {
                                                viewModel.setActiveCamera(source)
                                                viewModel.showToast("Connected to Cam 3 ($ip)")
                                            }
                                            viewModel.closeSheet()
                                        }
                                    }
                                }
                            },
                            onOpenIpSettings = { viewModel.openSheet(StudioSheet.CAM_IPS) },
                            onDismiss = { viewModel.closeSheet() }
                        )
                    }

                    StudioSheet.CAM_IPS -> {
                        CamIpDialog(
                            initialCam1Ip = state.settings.cam1Ip,
                            initialCam2Ip = state.settings.cam2Ip,
                            onSave = { cam1, cam2 -> viewModel.saveCameraIps(cam1, cam2) },
                            onDismiss = { viewModel.closeSheet() }
                        )
                    }

                    StudioSheet.SETTINGS -> {
                        SettingsDialogSheet(
                            settings = state.settings,
                            firestoreState = state.firestoreState,
                            liveBitrateKbps = state.liveBitrateKbps,
                            liveFps = state.liveFps,
                            abrTargetBitrateKbps = state.abrTargetBitrateKbps,
                            isStreaming = state.isStreamingOrConnecting,
                            onUpdate = { transform -> viewModel.updateSettings(transform) },
                            onApplyPreset = { preset -> viewModel.applyBroadcastPreset(preset) },
                            onRequestKeyframe = {
                                streamEngine.requestKeyframe()
                                viewModel.showToast("IDR keyframe requested")
                            },
                            onExportConfig = {
                                val json = viewModel.exportSafeConfigJson()
                                val cm = getSystemService(android.content.ClipboardManager::class.java)
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("MART Live Config", json))
                                viewModel.showToast("Backup JSON copied (Stream Key excluded)")
                            },
                            onExportBackupFile = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("mart_live_backup_$stamp.json")
                            },
                            onImportBackupFile = {
                                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onImportConfigJson = { rawJson ->
                                viewModel.importConfigJson(rawJson)
                            },
                            onSyncFirestore = { viewModel.syncFromFirestore(manual = true) },
                            onResetPositions = { viewModel.resetOverlayPositions() },
                            onDismiss = { viewModel.closeSheet() }
                        )
                    }

                    StudioSheet.BULLETIN -> {
                        BulletinDialogSheet(
                            settings = state.settings,
                            firestoreState = state.firestoreState,
                            otherLinks = state.otherLinks,
                            onSyncFirestore = { viewModel.syncFromFirestore(manual = true) },
                            onUpdate = { transform -> viewModel.updateSettings(transform) },
                            onUpdateLayer = { id, transform -> viewModel.updateChromaLayerById(id, transform) },
                            onPickLayerImage = { layerId ->
                                pendingPickTarget = "chroma$layerId"
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onDismiss = { viewModel.closeSheet() }
                        )
                    }

                    StudioSheet.TICKER -> {
                        TickerNamePlateDialogSheet(
                            settings = state.settings,
                            activeNamePlateId = state.activeNamePlateId,
                            onUpdate = { transform -> viewModel.updateSettings(transform) },
                            onAddNamePlate = { title, sub -> viewModel.addNamePlate(title, sub) },
                            onUpdateNamePlate = { id, title, sub -> viewModel.updateNamePlate(id, title, sub) },
                            onDeleteNamePlate = { id -> viewModel.deleteNamePlate(id) },
                            onTriggerNamePlate = { item ->
                                viewModel.triggerNamePlate(item)
                                streamEngine.triggerNamePlate(item)
                            },
                            onDismiss = { viewModel.closeSheet() }
                        )
                    }

                    StudioSheet.NONE -> Unit
                }
            }
        }
    }

    private fun hasCameraAndAudioPermission(): Boolean {
        val cam = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        val aud = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        return cam == PackageManager.PERMISSION_GRANTED && aud == PackageManager.PERMISSION_GRANTED
    }

    override fun onPause() {
        if (!streamEngine.isCurrentlyStreaming()) {
            streamEngine.setTickerPaused(true)
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        streamEngine.setTickerPaused(false)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN && ::streamEngine.isInitialized) {
            streamEngine.onTrimMemory()
        }
    }

    override fun onDestroy() {
        streamEngine.release()
        super.onDestroy()
    }
}
