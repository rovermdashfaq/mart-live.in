package com.mart.live.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mart.live.data.FirestoreFetchResult
import com.mart.live.data.FirestoreLayersRepository
import com.mart.live.data.StudioPreferences
import com.mart.live.model.CameraSourceType
import com.mart.live.model.ChromaLayerConfig
import com.mart.live.model.FirestoreSyncStatus
import com.mart.live.model.NamePlateAnimTiming
import com.mart.live.model.NamePlateItem
import com.mart.live.model.OverlayType
import com.mart.live.model.StreamStatus
import com.mart.live.model.StudioSettings
import com.mart.live.model.StudioSheet
import com.mart.live.model.StudioUiState
import com.mart.live.model.VirtualCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = StudioPreferences(application)
    private val firestoreRepo = FirestoreLayersRepository(application)
    private val _uiState = MutableStateFlow(StudioUiState(settings = prefs.loadSettings()))
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    // Dedicated flow so timer/date updates only recompose the tiny timer box, never the whole screen
    private val _timerCycle = MutableStateFlow(com.mart.live.model.TimerCycleState())
    val timerCycle: StateFlow<com.mart.live.model.TimerCycleState> = _timerCycle.asStateFlow()

    private var timerJob: Job? = null
    private var badgeFlipJob: Job? = null
    private var clockCycleJob: Job? = null
    private var saveSettingsJob: Job? = null
    private var firestoreSyncJob: Job? = null
    private var namePlateAnimJob: Job? = null
    private val clockCycle = com.mart.live.util.BulletinClockCycle()

    init {
        startBadgeFlipTimer()
        startClockCycleLoop()
        // Hydrate any cached Firestore PNGs immediately, then refresh from live Firestore
        val cached = firestoreRepo.loadCachedState()
        if (cached.state.hasAnyAsset) {
            applyFirestoreResult(cached, forceOverwriteLocal = false, showSyncToast = false)
        }
        if (_uiState.value.settings.firestoreAutoLoad) {
            syncFromFirestore(manual = false)
        }
    }

    fun syncFromFirestore(manual: Boolean = false) {
        firestoreSyncJob?.cancel()
        val s = _uiState.value.settings
        _uiState.update {
            it.copy(
                firestoreState = it.firestoreState.copy(
                    status = FirestoreSyncStatus.LOADING,
                    message = "Syncing layers & logo from Firestore..."
                )
            )
        }
        firestoreSyncJob = viewModelScope.launch {
            val result = firestoreRepo.fetchBulletinAssets(
                projectId = s.firestoreProjectId,
                collection = s.firestoreCollection,
                documentId = s.firestoreDocumentId
            )
            applyFirestoreResult(result, forceOverwriteLocal = manual, showSyncToast = manual)
        }
    }

    private fun applyFirestoreResult(
        result: FirestoreFetchResult,
        forceOverwriteLocal: Boolean,
        showSyncToast: Boolean
    ) {
        val current = _uiState.value.settings
        val updatedLayers = current.chromaLayers.map { layer ->
            val remotePath = when (layer.id) {
                1 -> result.layer1Path
                2 -> result.layer2Path
                3 -> result.layer3Path
                else -> ""
            }
            val shouldApply = remotePath.isNotEmpty() && (
                forceOverwriteLocal ||
                    layer.imageUri.isBlank() ||
                    layer.imageUri.contains("firestore_assets")
                )
            if (shouldApply) {
                // Keep native PNG alpha intact (similarity = 0f) when loading from Firestore
                val resetSim = layer.imageUri.isBlank() || forceOverwriteLocal
                layer.copy(
                    imageUri = remotePath,
                    enabled = true,
                    similarity = if (resetSim) 0f else layer.similarity
                )
            } else {
                layer
            }
        }

        val shouldApplyLogo = result.logoPngPath.isNotEmpty() && (
            forceOverwriteLocal ||
                current.logoUri.isBlank() ||
                current.logoUri.contains("firestore_assets")
            )
        val newLogoUri = if (shouldApplyLogo) result.logoPngPath else current.logoUri
        val hasAnyLayerNow = updatedLayers.any { it.imageUri.isNotBlank() && it.enabled }

        val updatedSettings = current.copy(
            chromaLayers = updatedLayers,
            logoUri = newLogoUri,
            showLogo = if (shouldApplyLogo) true else current.showLogo,
            bulletinMode = if (hasAnyLayerNow && (result.state.hasAnyLayer || forceOverwriteLocal)) true else current.bulletinMode,
            firestoreLogoUrl = result.logoVideoUrl.ifBlank { current.firestoreLogoUrl }
        )

        _uiState.update { state ->
            state.copy(
                settings = updatedSettings,
                firestoreState = result.state,
                otherLinks = result.otherLinks.ifEmpty { state.otherLinks },
                firestoreAssetVersion = if (result.state.hasAnyAsset) state.firestoreAssetVersion + 1 else state.firestoreAssetVersion,
                toastMessage = if (showSyncToast) result.state.message else state.toastMessage
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.saveSettings(updatedSettings)
        }
    }

    private fun startClockCycleLoop() {
        clockCycleJob?.cancel()
        clockCycleJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            while (true) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.01f, 0.25f)
                lastTickNs = nowNs

                val next = clockCycle.step(dt, _uiState.value.settings)
                if (next != _timerCycle.value) {
                    _timerCycle.value = next
                }
                // Sleep longer during steady state (1s clock ticks), faster only during 0.5s slide transition
                val isSliding = next.alpha < 0.999f || kotlin.math.abs(next.translateXPx1080) > 0.5f
                delay(if (isSliding) 33L else 250L)
            }
        }
    }

    private fun startBadgeFlipTimer() {
        badgeFlipJob?.cancel()
        badgeFlipJob = viewModelScope.launch {
            while (true) {
                delay(8000L)
                _uiState.update { it.copy(badgeFlipFront = !it.badgeFlipFront) }
            }
        }
    }

    private fun startElapsedTimer() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { it.copy(elapsedSec = it.elapsedSec + 1L) }
            }
        }
    }

    private fun stopElapsedTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun setPermissionsGranted(granted: Boolean) {
        _uiState.update { it.copy(hasPermissions = granted) }
    }

    fun updateStreamStatus(status: StreamStatus, detail: String) {
        _uiState.update {
            it.copy(
                streamStatus = status,
                statusDetail = detail,
                elapsedSec = if (status == StreamStatus.IDLE) 0L else it.elapsedSec,
                liveBitrateKbps = if (status == StreamStatus.LIVE) it.liveBitrateKbps else 0,
                reconnectCountdownSec = if (status == StreamStatus.RECONNECTING) it.reconnectCountdownSec else 0
            )
        }
        if (status == StreamStatus.LIVE) startElapsedTimer() else if (status == StreamStatus.IDLE || status == StreamStatus.ERROR) stopElapsedTimer()
    }

    fun updateLiveBitrate(kbps: Int) {
        _uiState.update { it.copy(liveBitrateKbps = kbps) }
    }

    fun updateLiveFps(fps: Int) {
        _uiState.update { it.copy(liveFps = fps) }
    }

    fun updateAbrTarget(targetKbps: Int) {
        _uiState.update { it.copy(abrTargetBitrateKbps = targetKbps) }
    }

    fun applyBroadcastPreset(preset: com.mart.live.model.BroadcastPreset) {
        updateSettings {
            it.copy(
                videoWidth = preset.width,
                videoHeight = preset.height,
                videoBitrateKbps = preset.bitrateKbps,
                videoFps = preset.fps,
                audioBitrateKbps = preset.audioBitrateKbps
            )
        }
        showToast("Preset applied: ${preset.label}")
    }

    fun exportSafeConfigJson(): String = prefs.exportSafeConfigJson(_uiState.value.settings)

    fun importConfigJson(rawJson: String): Boolean {
        val result = prefs.importConfigJson(rawJson, _uiState.value.settings)
        return result.fold(
            onSuccess = { restored ->
                saveSettingsJob?.cancel()
                _uiState.update {
                    it.copy(
                        settings = restored,
                        activeNamePlateId = null,
                        activeNamePlateProgress = 0f,
                        toastMessage = "Settings backup imported (Stream Key kept)"
                    )
                }
                viewModelScope.launch(Dispatchers.IO) {
                    prefs.saveSettings(restored)
                }
                true
            },
            onFailure = { err ->
                showToast(err.message ?: "Invalid backup JSON")
                false
            }
        )
    }

    fun updateReconnectCountdown(attempt: Int, secondsLeft: Int) {
        _uiState.update {
            it.copy(
                streamStatus = StreamStatus.RECONNECTING,
                reconnectAttempt = attempt,
                reconnectCountdownSec = secondsLeft,
                statusDetail = "Reconnecting #$attempt (${secondsLeft}s)"
            )
        }
    }

    fun setRecording(recording: Boolean) {
        _uiState.update { it.copy(isRecording = recording) }
    }

    fun onRecordingSaved(path: String) {
        _uiState.update {
            it.copy(
                isRecording = false,
                lastRecordingPath = path,
                toastMessage = "Video saved: ${path.substringAfterLast('/')}"
            )
        }
    }

    fun toggleMute(): Boolean {
        val next = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = next) }
        return next
    }

    fun toggleFrontCamera() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun setActiveCamera(source: CameraSourceType) {
        _uiState.update { it.copy(activeCamera = source) }
    }

    fun openSheet(sheet: StudioSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = StudioSheet.NONE) }
    }

    fun toggleEditOverlaysMode() {
        _uiState.update {
            it.copy(
                editOverlaysMode = !it.editOverlaysMode,
                selectedOverlay = if (it.editOverlaysMode) null else it.selectedOverlay
            )
        }
    }

    fun selectOverlay(overlay: OverlayType?) {
        _uiState.update { it.copy(selectedOverlay = overlay) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun addNamePlate(title: String, subtitle: String) {
        val cleanTitle = title.trim()
        val cleanSubtitle = subtitle.trim()
        if (cleanTitle.isBlank() && cleanSubtitle.isBlank()) {
            showToast("Enter a name or subtitle")
            return
        }
        val newItem = NamePlateItem(
            id = "np_${System.currentTimeMillis()}",
            title = cleanTitle.ifBlank { "Presenter" },
            subtitle = cleanSubtitle
        )
        updateSettings { s ->
            s.copy(
                namePlates = s.namePlates + newItem,
                showNamePlate = true
            )
        }
        showToast("Name plate added")
    }

    fun updateNamePlate(id: String, title: String, subtitle: String) {
        updateSettings { s ->
            val updated = s.namePlates.map {
                if (it.id == id) it.copy(title = title, subtitle = subtitle) else it
            }
            val first = updated.firstOrNull()
            s.copy(
                namePlates = updated,
                nameTitle = first?.title ?: s.nameTitle,
                nameSubtitle = first?.subtitle ?: s.nameSubtitle
            )
        }
    }

    fun deleteNamePlate(id: String) {
        val isActive = _uiState.value.activeNamePlateId == id
        if (isActive) {
            namePlateAnimJob?.cancel()
            _uiState.update { it.copy(activeNamePlateId = null, activeNamePlateProgress = 0f) }
        }
        updateSettings { s ->
            s.copy(namePlates = s.namePlates.filterNot { it.id == id })
        }
    }

    fun triggerNamePlate(item: NamePlateItem) {
        if (!_uiState.value.settings.showNamePlate) {
            updateSettings { it.copy(showNamePlate = true) }
        }
        namePlateAnimJob?.cancel()
        val startMs = System.currentTimeMillis()
        val totalMs = (NamePlateAnimTiming.totalSec(_uiState.value.settings.namePlateHoldSec) * 1000f).toLong()
        _uiState.update { it.copy(activeNamePlateId = item.id, activeNamePlateProgress = 0f) }
        namePlateAnimJob = viewModelScope.launch {
            while (true) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed >= totalMs) {
                    _uiState.update { it.copy(activeNamePlateId = null, activeNamePlateProgress = 0f) }
                    break
                }
                val p = (elapsed.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                _uiState.update { it.copy(activeNamePlateProgress = p) }
                delay(50L)
            }
        }
    }

    fun updateSettings(transform: (StudioSettings) -> StudioSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        // Debounce SharedPreferences disk write onto IO thread so dragging/sliders never lag UI
        saveSettingsJob?.cancel()
        saveSettingsJob = viewModelScope.launch(Dispatchers.IO) {
            delay(300L)
            prefs.saveSettings(updated)
        }
    }

    fun onOverlayDragged(overlay: OverlayType, dxVirtual: Float, dyVirtual: Float) {
        updateSettings { s ->
            when (overlay) {
                OverlayType.LOGO -> s.copy(
                    logoX = (s.logoX + dxVirtual).coerceIn(0f, VirtualCanvas.WIDTH - 48f),
                    logoY = (s.logoY + dyVirtual).coerceIn(0f, VirtualCanvas.HEIGHT - 48f)
                )
                OverlayType.LOGO2 -> s.copy(
                    logo2X = (s.logo2X + dxVirtual).coerceIn(0f, VirtualCanvas.WIDTH - 48f),
                    logo2Y = (s.logo2Y + dyVirtual).coerceIn(0f, VirtualCanvas.HEIGHT - 48f)
                )
                OverlayType.BADGE -> s.copy(
                    badgeX = (s.badgeX + dxVirtual).coerceIn(0f, VirtualCanvas.WIDTH - 48f),
                    badgeY = (s.badgeY + dyVirtual).coerceIn(0f, VirtualCanvas.HEIGHT - 48f)
                )
                OverlayType.VIDEO_LOGO -> s.copy(
                    videoLogoX = (s.videoLogoX + dxVirtual).coerceIn(0f, VirtualCanvas.WIDTH - 48f),
                    videoLogoY = (s.videoLogoY + dyVirtual).coerceIn(0f, VirtualCanvas.HEIGHT - 48f)
                )
                OverlayType.NAMEPLATE -> s.copy(
                    nameX = (s.nameX + dxVirtual).coerceIn(0f, VirtualCanvas.WIDTH - 120f),
                    nameY = (s.nameY + dyVirtual).coerceIn(0f, VirtualCanvas.HEIGHT - 64f)
                )
            }
        }
    }

    fun setMediaUri(target: String, uri: String) {
        updateSettings { s ->
            when (target) {
                "logo" -> s.copy(logoUri = uri, showLogo = true)
                "logo2" -> s.copy(logo2Uri = uri, showLogo2 = true)
                "badge" -> s.copy(badgeUri = uri, showBadge = true)
                "videologo" -> s.copy(videoLogoUri = uri, showVideoLogo = true)
                "chroma1" -> s.copy(chromaLayers = updateChromaLayer(s.chromaLayers, 1) { it.copy(imageUri = uri, enabled = true) })
                "chroma2" -> s.copy(chromaLayers = updateChromaLayer(s.chromaLayers, 2) { it.copy(imageUri = uri, enabled = true) })
                "chroma3" -> s.copy(chromaLayers = updateChromaLayer(s.chromaLayers, 3) { it.copy(imageUri = uri, enabled = true) })
                else -> s
            }
        }
    }

    fun updateChromaLayerById(id: Int, transform: (ChromaLayerConfig) -> ChromaLayerConfig) {
        updateSettings { s ->
            s.copy(chromaLayers = updateChromaLayer(s.chromaLayers, id, transform))
        }
    }

    private fun updateChromaLayer(
        layers: List<ChromaLayerConfig>,
        id: Int,
        transform: (ChromaLayerConfig) -> ChromaLayerConfig
    ): List<ChromaLayerConfig> = layers.map { if (it.id == id) transform(it) else it }

    fun saveCameraIps(cam1Ip: String, cam2Ip: String) {
        prefs.saveCameraIps(cam1Ip, cam2Ip)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(cam1Ip = cam1Ip.trim(), cam2Ip = cam2Ip.trim()),
                activeSheet = StudioSheet.NONE,
                toastMessage = "Camera IPs saved"
            )
        }
    }

    fun resetOverlayPositions() {
        val d = StudioSettings()
        updateSettings { s ->
            s.copy(
                logoX = d.logoX,
                logoY = d.logoY,
                logo2X = d.logo2X,
                logo2Y = d.logo2Y,
                badgeX = d.badgeX,
                badgeY = d.badgeY,
                videoLogoX = d.videoLogoX,
                videoLogoY = d.videoLogoY,
                nameX = d.nameX,
                nameY = d.nameY,
                logoSize = d.logoSize,
                logo2Size = d.logo2Size,
                badgeSize = d.badgeSize,
                videoLogoSize = d.videoLogoSize
            )
        }
        showToast("All overlay positions reset")
    }

    override fun onCleared() {
        timerJob?.cancel()
        badgeFlipJob?.cancel()
        clockCycleJob?.cancel()
        saveSettingsJob?.cancel()
        firestoreSyncJob?.cancel()
        namePlateAnimJob?.cancel()
        prefs.saveSettings(_uiState.value.settings)
        super.onCleared()
    }
}
