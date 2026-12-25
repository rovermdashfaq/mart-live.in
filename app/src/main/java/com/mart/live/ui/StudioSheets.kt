package com.mart.live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Speed
import androidx.compose.ui.platform.LocalContext
import com.mart.live.model.BroadcastPreset
import com.mart.live.model.BulletinLinkItem
import com.mart.live.model.FirestoreAssetState
import com.mart.live.model.FirestoreSyncStatus
import com.mart.live.model.NamePlateItem
import com.mart.live.ui.theme.KalpurushFamily
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mart.live.model.CameraSourceType
import com.mart.live.model.ChromaLayerConfig
import com.mart.live.model.StudioSettings
import com.mart.live.ui.theme.JetBrainsMonoFamily
import com.mart.live.ui.theme.LiveCrimson
import com.mart.live.ui.theme.StudioAmber
import com.mart.live.ui.theme.StudioCyan
import com.mart.live.ui.theme.StudioObsidian
import com.mart.live.ui.theme.StudioOutline
import com.mart.live.ui.theme.StudioPanel
import com.mart.live.ui.theme.StudioPanelElevated
import com.mart.live.ui.theme.StudioSlate
import com.mart.live.ui.theme.TallyGreen
import com.mart.live.ui.theme.TextIce
import com.mart.live.ui.theme.TextMuted
import com.mart.live.ui.theme.TextSubtle
import com.mart.live.util.BulletinClockCycle
import java.util.Locale

private enum class SettingsTab(val label: String) {
    STREAM("Stream"),
    VIDEO("Video"),
    AUDIO("Audio"),
    OVERLAYS("Overlays"),
    CLOUD("Cloud")
}

@Composable
fun MultiCamDialog(
    activeCamera: CameraSourceType,
    cam1Ip: String,
    cam2Ip: String,
    onSelectSource: (CameraSourceType) -> Unit,
    onOpenIpSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSlate,
        titleContentColor = TextIce,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, tint = LiveCrimson)
                Text("Multi-Cam Source", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MultiCamOptionRow(
                    title = "This Phone",
                    subtitle = "Local Camera (Camera2)",
                    selected = activeCamera == CameraSourceType.LOCAL_PHONE,
                    tag = "multicam_local",
                    onClick = { onSelectSource(CameraSourceType.LOCAL_PHONE) }
                )
                MultiCamOptionRow(
                    title = "Cam 2",
                    subtitle = if (cam1Ip.isBlank()) "IP not configured" else "rtsp://$cam1Ip:8554/",
                    selected = activeCamera == CameraSourceType.CAM_2,
                    tag = "multicam_cam2",
                    onClick = { onSelectSource(CameraSourceType.CAM_2) }
                )
                MultiCamOptionRow(
                    title = "Cam 3",
                    subtitle = if (cam2Ip.isBlank()) "IP not configured" else "rtsp://$cam2Ip:8554/",
                    selected = activeCamera == CameraSourceType.CAM_3,
                    tag = "multicam_cam3",
                    onClick = { onSelectSource(CameraSourceType.CAM_3) }
                )
                HorizontalDivider(color = StudioOutline, modifier = Modifier.padding(vertical = 4.dp))
                OutlinedButton(
                    onClick = onOpenIpSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("multicam_ip_settings_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.SettingsEthernet, contentDescription = null, tint = StudioAmber)
                    Spacer(Modifier.size(8.dp))
                    Text("Set Cam 2 & Cam 3 IPs", color = TextIce)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextMuted)
            }
        }
    )
}

@Composable
private fun MultiCamOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) LiveCrimson.copy(alpha = 0.18f) else StudioPanel,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (selected) LiveCrimson else StudioOutline,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextIce)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) TallyGreen else TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(if (selected) TallyGreen else StudioOutline)
            )
        }
    }
}

@Composable
fun CamIpDialog(
    initialCam1Ip: String,
    initialCam2Ip: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var cam1 by remember { mutableStateOf(initialCam1Ip) }
    var cam2 by remember { mutableStateOf(initialCam2Ip) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSlate,
        titleContentColor = TextIce,
        title = { Text("Cam 2 & Cam 3 IP Settings", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StudioTextField(
                    value = cam1,
                    onValueChange = { cam1 = it },
                    label = "Cam 2 IP Address",
                    placeholder = "192.168.1.102",
                    mono = true,
                    tag = "cam2_ip_input"
                )
                StudioTextField(
                    value = cam2,
                    onValueChange = { cam2 = it },
                    label = "Cam 3 IP Address",
                    placeholder = "192.168.1.103",
                    mono = true,
                    tag = "cam3_ip_input"
                )
                Text(
                    "Open Camera Mode on your other phones over the same Wi-Fi and enter the shown IP here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(cam1, cam2) },
                colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                modifier = Modifier.testTag("save_cam_ips_btn")
            ) {
                Text("Save")
            }
        }
    )
}

@Composable
fun SettingsDialogSheet(
    settings: StudioSettings,
    firestoreState: FirestoreAssetState = FirestoreAssetState(),
    liveBitrateKbps: Int = 0,
    liveFps: Int = 0,
    abrTargetBitrateKbps: Int = 0,
    isStreaming: Boolean = false,
    onUpdate: ((StudioSettings) -> StudioSettings) -> Unit,
    onApplyPreset: (BroadcastPreset) -> Unit = {},
    onRequestKeyframe: () -> Unit = {},
    onExportConfig: () -> Unit = {},
    onExportBackupFile: () -> Unit = {},
    onImportBackupFile: () -> Unit = {},
    onImportConfigJson: (String) -> Boolean = { false },
    onSyncFirestore: () -> Unit = {},
    onResetPositions: () -> Unit,
    onDismiss: () -> Unit
) {
    var showKey by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(SettingsTab.STREAM) }
    val context = LocalContext.current

    StudioModalPanel(
        title = "Studio Settings",
        subtitle = "Encoder • Audio DSP • Adaptive Bitrate • Overlays • Backup",
        onDismiss = onDismiss
    ) {
        // Sleek Segmented Category Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(StudioObsidian)
                .border(1.dp, StudioOutline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SettingsTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Surface(
                    onClick = { activeTab = tab },
                    color = if (selected) StudioPanelElevated else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) LiveCrimson.copy(alpha = 0.65f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .testTag("settings_tab_${tab.name.lowercase(Locale.US)}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (selected) TextIce else TextMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 270.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                SettingsTab.STREAM -> {
            StudioTextField(
                value = settings.channelName,
                onValueChange = { v -> onUpdate { it.copy(channelName = v) } },
                label = "Channel Name",
                placeholder = "Leave empty to flip badge • Set to show LIVE only",
                mono = false,
                tag = "channel_name_input"
            )
            if (settings.channelName.isNotBlank()) {
                Text(
                    text = "Channel name set — showing LIVE indicator only.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TallyGreen
                )
            }

            StudioTextField(
                value = settings.rtmpUrl,
                onValueChange = { v -> onUpdate { it.copy(rtmpUrl = v) } },
                label = "RTMP URL (YouTube Live)",
                placeholder = "rtmp://a.rtmp.youtube.com/live2/",
                mono = true,
                tag = "rtmp_url_input"
            )

            OutlinedTextField(
                value = settings.streamKey,
                onValueChange = { v -> onUpdate { it.copy(streamKey = v) } },
                label = { Text("Stream Key (Keep Private)") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Show or hide stream key",
                            tint = TextMuted
                        )
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    color = TextIce
                ),
                colors = studioFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stream_key_input")
            )

            if (isStreaming) {
                Surface(
                    color = StudioPanel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TallyGreen.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = TallyGreen, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "$liveBitrateKbps kbps • $liveFps FPS",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TallyGreen,
                                    fontFamily = JetBrainsMonoFamily
                                )
                            }
                            if (abrTargetBitrateKbps > 0) {
                                Text(
                                    text = "ABR Target: $abrTargetBitrateKbps kbps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onRequestKeyframe,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("request_keyframe_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Keyframe", color = TextIce, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // One-tap Pro Broadcast Presets
            Text("Broadcast Presets", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BroadcastPreset.entries.forEach { preset ->
                    val selected = settings.videoWidth == preset.width &&
                        settings.videoHeight == preset.height &&
                        settings.videoBitrateKbps == preset.bitrateKbps
                    ProChoiceChip(
                        label = preset.label,
                        selected = selected,
                        modifier = Modifier.weight(1f)
                    ) { onApplyPreset(preset) }
                }
            }

            HorizontalDivider(color = StudioOutline.copy(alpha = 0.6f))
            Text("Fail-Safe Auto Reconnect", style = MaterialTheme.typography.titleSmall, color = StudioAmber)

            StudioToggleRow(
                label = "Auto Reconnect",
                checked = settings.autoReconnect,
                onCheckedChange = { c -> onUpdate { it.copy(autoReconnect = c) } }
            )

            if (settings.autoReconnect) {
                StudioSliderRow(
                    label = "Initial Reconnect Delay",
                    value = settings.reconnectDelaySec.toFloat(),
                    valueLabel = "${settings.reconnectDelaySec}s",
                    range = 2f..20f,
                    onValueChange = { v -> onUpdate { it.copy(reconnectDelaySec = v.toInt()) } }
                )
                StudioToggleRow(
                    label = "Smart Exponential Backoff",
                    checked = settings.exponentialBackoff,
                    onCheckedChange = { c -> onUpdate { it.copy(exponentialBackoff = c) } }
                )
                Text("Max Reconnect Attempts", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "∞", 3 to "3", 5 to "5", 10 to "10").forEach { (limit, lbl) ->
                        ProChoiceChip(
                            label = lbl,
                            selected = settings.maxReconnectAttempts == limit,
                            modifier = Modifier.weight(1f)
                        ) { onUpdate { it.copy(maxReconnectAttempts = limit) } }
                    }
                }
            }
                } // end SettingsTab.STREAM

                SettingsTab.VIDEO -> {
            Text("Video Encoder & Smoothness", style = MaterialTheme.typography.titleSmall, color = StudioAmber)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(854, 480, "480p"),
                    Triple(1280, 720, "720p"),
                    Triple(1920, 1080, "1080p")
                ).forEach { (w, h, lbl) ->
                    ProChoiceChip(
                        label = lbl,
                        selected = settings.videoWidth == w && settings.videoHeight == h,
                        modifier = Modifier.weight(1f)
                    ) { onUpdate { it.copy(videoWidth = w, videoHeight = h) } }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(24, 30, 60).forEach { fps ->
                    ProChoiceChip(
                        label = "$fps FPS",
                        selected = settings.videoFps == fps,
                        modifier = Modifier.weight(1f)
                    ) { onUpdate { it.copy(videoFps = fps) } }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "GOP:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                listOf(1, 2, 3).forEach { gop ->
                    ProChoiceChip(
                        label = "${gop}s",
                        selected = settings.iFrameIntervalSec == gop,
                        modifier = Modifier.weight(1f)
                    ) { onUpdate { it.copy(iFrameIntervalSec = gop) } }
                }
            }

            StudioSliderRow(
                label = "Video Bitrate (live adjustable)",
                value = settings.videoBitrateKbps.toFloat(),
                valueLabel = "${settings.videoBitrateKbps} kbps",
                range = 800f..8000f,
                onValueChange = { v -> onUpdate { it.copy(videoBitrateKbps = (v / 200f).toInt() * 200) } }
            )

            StudioToggleRow(
                label = "Adaptive Bitrate (Auto Network Adjust)",
                checked = settings.adaptiveBitrate,
                onCheckedChange = { c -> onUpdate { it.copy(adaptiveBitrate = c) } }
            )
            StudioToggleRow(
                label = "Strict FPS Limiter (Prevents Drops)",
                checked = settings.forceFpsLimit,
                onCheckedChange = { c -> onUpdate { it.copy(forceFpsLimit = c) } }
            )
            StudioToggleRow(
                label = "Rec.709 Broadcast Color",
                checked = settings.forceBt709Color,
                onCheckedChange = { c -> onUpdate { it.copy(forceBt709Color = c) } }
            )

            Text("Headline Ticker Refresh Rate", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15 to "15 FPS", 30 to "30 FPS", 60 to "60 FPS").forEach { (fps, lbl) ->
                    ProChoiceChip(
                        label = lbl,
                        selected = settings.tickerFps == fps,
                        modifier = Modifier.weight(1f)
                    ) { onUpdate { it.copy(tickerFps = fps) } }
                }
            }

                } // end SettingsTab.VIDEO

                SettingsTab.AUDIO -> {
            Text("Audio DSP & Microphone", style = MaterialTheme.typography.titleSmall, color = StudioAmber)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(64, 96, 128, 192).forEach { kbps ->
                    ProChoiceChip(
                        label = "${kbps}k",
                        selected = settings.audioBitrateKbps == kbps,
                        modifier = Modifier.weight(1f)
                    ) { onUpdate { it.copy(audioBitrateKbps = kbps) } }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProChoiceChip("44.1 kHz", settings.audioSampleRate == 44100, Modifier.weight(1f)) {
                    onUpdate { it.copy(audioSampleRate = 44100) }
                }
                ProChoiceChip("48 kHz", settings.audioSampleRate == 48000, Modifier.weight(1f)) {
                    onUpdate { it.copy(audioSampleRate = 48000) }
                }
                ProChoiceChip("Stereo", settings.audioStereo, Modifier.weight(1f)) {
                    onUpdate { it.copy(audioStereo = true) }
                }
                ProChoiceChip("Mono", !settings.audioStereo, Modifier.weight(1f)) {
                    onUpdate { it.copy(audioStereo = false) }
                }
            }
            StudioSliderRow(
                label = "Microphone Gain (live adjustable)",
                value = settings.micGain,
                valueLabel = "${(settings.micGain * 100).toInt()}%",
                range = 0f..2.0f,
                onValueChange = { v -> onUpdate { it.copy(micGain = v) } }
            )
            StudioToggleRow(
                label = "Hardware Echo Canceler (AEC)",
                checked = settings.echoCanceler,
                onCheckedChange = { c -> onUpdate { it.copy(echoCanceler = c) } }
            )
            StudioToggleRow(
                label = "Background Noise Suppressor (NS)",
                checked = settings.noiseSuppressor,
                onCheckedChange = { c -> onUpdate { it.copy(noiseSuppressor = c) } }
            )

                } // end SettingsTab.AUDIO

                SettingsTab.OVERLAYS -> {
            Text("Overlay Size & Visibility", style = MaterialTheme.typography.titleSmall, color = StudioAmber)

            StudioSliderRow(
                label = "Logo 1 Size",
                value = settings.logoSize,
                valueLabel = "${settings.logoSize.toInt()} px",
                range = 60f..340f,
                onValueChange = { v -> onUpdate { it.copy(logoSize = v) } }
            )
            StudioSliderRow(
                label = "Logo 2 Size",
                value = settings.logo2Size,
                valueLabel = "${settings.logo2Size.toInt()} px",
                range = 60f..340f,
                onValueChange = { v -> onUpdate { it.copy(logo2Size = v) } }
            )
            StudioSliderRow(
                label = "Badge Size",
                value = settings.badgeSize,
                valueLabel = "${settings.badgeSize.toInt()} px",
                range = 60f..280f,
                onValueChange = { v -> onUpdate { it.copy(badgeSize = v) } }
            )
            StudioSliderRow(
                label = "Video Logo Size",
                value = settings.videoLogoSize,
                valueLabel = "${settings.videoLogoSize.toInt()} px",
                range = 80f..360f,
                onValueChange = { v -> onUpdate { it.copy(videoLogoSize = v) } }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayToggleChip("Logo 1", settings.showLogo, Modifier.weight(1f)) { c ->
                    onUpdate { it.copy(showLogo = c) }
                }
                OverlayToggleChip("Logo 2", settings.showLogo2, Modifier.weight(1f)) { c ->
                    onUpdate { it.copy(showLogo2 = c) }
                }
                OverlayToggleChip("Badge", settings.showBadge, Modifier.weight(1f)) { c ->
                    onUpdate { it.copy(showBadge = c) }
                }
                OverlayToggleChip("Video", settings.showVideoLogo, Modifier.weight(1f)) { c ->
                    onUpdate { it.copy(showVideoLogo = c) }
                }
            }

            OutlinedButton(
                onClick = onResetPositions,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reset_positions_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = StudioAmber)
                Spacer(Modifier.size(8.dp))
                Text("Reset All Overlay Positions", color = TextIce)
            }
                } // end SettingsTab.OVERLAYS

                SettingsTab.CLOUD -> {
            Text("Firestore Layers & Logo Source", style = MaterialTheme.typography.titleSmall, color = StudioAmber)

            StudioToggleRow(
                label = "Auto-load from Firestore on launch",
                checked = settings.firestoreAutoLoad,
                onCheckedChange = { c -> onUpdate { it.copy(firestoreAutoLoad = c) } }
            )
            StudioTextField(
                value = settings.firestoreProjectId,
                onValueChange = { v -> onUpdate { it.copy(firestoreProjectId = v) } },
                label = "Firestore Project ID",
                placeholder = "rover-bulletin-headlines",
                mono = true,
                tag = "firestore_project_input"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    StudioTextField(
                        value = settings.firestoreCollection,
                        onValueChange = { v -> onUpdate { it.copy(firestoreCollection = v) } },
                        label = "Collection",
                        placeholder = "layers",
                        mono = true,
                        tag = "firestore_collection_input"
                    )
                }
                Box(Modifier.weight(1f)) {
                    StudioTextField(
                        value = settings.firestoreDocumentId,
                        onValueChange = { v -> onUpdate { it.copy(firestoreDocumentId = v) } },
                        label = "Document ID",
                        placeholder = "bulletinLayers",
                        mono = true,
                        tag = "firestore_doc_input"
                    )
                }
            }
            Button(
                onClick = onSyncFirestore,
                colors = ButtonDefaults.buttonColors(containerColor = TallyGreen.copy(alpha = 0.22f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .border(1.dp, TallyGreen, RoundedCornerShape(12.dp))
                    .testTag("settings_sync_firestore_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = TallyGreen)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (firestoreState.status == FirestoreSyncStatus.LOADING) "Syncing..." else "Sync Layers & Logo Now",
                    color = TextIce
                )
            }

            HorizontalDivider(color = StudioOutline)
            Text("Settings Backup & Restore", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
            Text(
                text = "Exports all studio, audio, encoder, layer & nameplate settings as JSON. Stream Key is never exported and is always preserved on import.",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportBackupFile,
                    colors = ButtonDefaults.buttonColors(containerColor = TallyGreen.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, TallyGreen, RoundedCornerShape(12.dp))
                        .testTag("export_backup_file_btn")
                ) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, tint = TallyGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export File", color = TextIce, maxLines = 1)
                }
                Button(
                    onClick = onImportBackupFile,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .border(1.dp, StudioAmber, RoundedCornerShape(12.dp))
                        .testTag("import_backup_file_btn")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Import File", color = TextIce, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportConfig,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("export_config_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = TallyGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Copy JSON", color = TextIce, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        pasteText = if (clip.trimStart().startsWith("{")) clip else ""
                        showPasteDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("import_config_paste_btn")
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Paste JSON", color = TextIce, maxLines = 1)
                }
            }

                } // end SettingsTab.CLOUD
            }
        }
    }

    if (showPasteDialog) {
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = StudioSlate,
            titleContentColor = TextIce,
            title = { Text("Import Settings Backup", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste your exported MART Live JSON backup below. Your current Stream Key will stay unchanged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        placeholder = { Text("{\"app\": \"MART Live\", ...}", color = TextMuted) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 200.dp)
                            .testTag("import_json_text_input"),
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = TextIce,
                            fontFamily = JetBrainsMonoFamily
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioAmber,
                            unfocusedBorderColor = StudioOutline,
                            focusedContainerColor = StudioPanel,
                            unfocusedContainerColor = StudioPanel
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onImportConfigJson(pasteText)) {
                            showPasteDialog = false
                            pasteText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TallyGreen),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_import_json_btn")
                ) {
                    Text("Restore", color = StudioObsidian, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
fun BulletinDialogSheet(
    settings: StudioSettings,
    firestoreState: FirestoreAssetState = FirestoreAssetState(),
    otherLinks: List<BulletinLinkItem> = emptyList(),
    onSyncFirestore: () -> Unit = {},
    onUpdate: ((StudioSettings) -> StudioSettings) -> Unit,
    onUpdateLayer: (Int, (ChromaLayerConfig) -> ChromaLayerConfig) -> Unit,
    onPickLayerImage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val fsColor = when (firestoreState.status) {
        FirestoreSyncStatus.LOADED -> TallyGreen
        FirestoreSyncStatus.LOADING -> StudioAmber
        FirestoreSyncStatus.ERROR -> LiveCrimson
        else -> TextMuted
    }
    StudioModalPanel(
        title = "Layers & Bulletin Control",
        subtitle = "Turn any layer ON/OFF • Auto-synced from Firestore (${settings.firestoreCollection}/${settings.firestoreDocumentId})",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 310.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Firestore sync status card
            Surface(
                color = StudioPanel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, fsColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when (firestoreState.status) {
                                    FirestoreSyncStatus.LOADED -> Icons.Default.CloudDone
                                    FirestoreSyncStatus.LOADING -> Icons.Default.CloudSync
                                    else -> Icons.Default.CloudOff
                                },
                                contentDescription = null,
                                tint = fsColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = firestoreState.message,
                                style = MaterialTheme.typography.labelLarge,
                                color = fsColor
                            )
                        }
                        OutlinedButton(
                            onClick = onSyncFirestore,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bulletin_refresh_firestore_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh from Firestore", tint = TextIce, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Refresh", color = TextIce, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FsStatusDot("Layer 1", firestoreState.layer1Loaded, Modifier.weight(1f))
                        FsStatusDot("Layer 2", firestoreState.layer2Loaded, Modifier.weight(1f))
                        FsStatusDot("Layer 3", firestoreState.layer3Loaded, Modifier.weight(1f))
                        FsStatusDot(
                            if (firestoreState.logoType == "video") "Video Logo" else "Logo",
                            firestoreState.logoLoaded,
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            StudioToggleRow(
                label = "Enable Bulletin Mode (Master)",
                checked = settings.bulletinMode,
                onCheckedChange = { c -> onUpdate { it.copy(bulletinMode = c) } }
            )

            // One-tap ON/OFF switches for EVERY overlay layer
            Text("Quick Layer On/Off", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayToggleChip(
                    label = "Ticker",
                    checked = settings.showTicker,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showTicker = c) } }
                OverlayToggleChip(
                    label = "Name Plate",
                    checked = settings.showNamePlate,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showNamePlate = c) } }
                OverlayToggleChip(
                    label = "Badge",
                    checked = settings.showBadge,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showBadge = c) } }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverlayToggleChip(
                    label = "Logo 1",
                    checked = settings.showLogo,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showLogo = c) } }
                OverlayToggleChip(
                    label = "Logo 2",
                    checked = settings.showLogo2,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showLogo2 = c) } }
                OverlayToggleChip(
                    label = "Video Logo",
                    checked = settings.showVideoLogo,
                    modifier = Modifier.weight(1f)
                ) { c -> onUpdate { it.copy(showVideoLogo = c) } }
            }
            HorizontalDivider(color = StudioOutline)

            StudioTextField(
                value = settings.bulletinHeadline,
                onValueChange = { v -> onUpdate { it.copy(bulletinHeadline = v) } },
                label = "Bulletin Label",
                placeholder = "BULLETIN",
                mono = false,
                tag = "bulletin_headline_input"
            )

            settings.chromaLayers.forEach { layer ->
                Surface(
                    color = StudioPanel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = if (layer.enabled) TallyGreen else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    layer.labelBn,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIce
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onPickLayerImage(layer.id) },
                                    modifier = Modifier.testTag("pick_chroma_layer_${layer.id}")
                                ) {
                                    Icon(
                                        Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Choose layer image",
                                        tint = StudioAmber
                                    )
                                }
                                Switch(
                                    checked = layer.enabled,
                                    onCheckedChange = { c -> onUpdateLayer(layer.id) { it.copy(enabled = c) } },
                                    colors = SwitchDefaults.colors(checkedTrackColor = TallyGreen)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Key Color:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            listOf(
                                "#00FF00" to "Green",
                                "#0000FF" to "Blue",
                                "#000000" to "Black",
                                "#E52D27" to "Red"
                            ).forEach { (hex, label) ->
                                val selected = layer.keyColorHex.equals(hex, ignoreCase = true)
                                Surface(
                                    onClick = { onUpdateLayer(layer.id) { it.copy(keyColorHex = hex) } },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) StudioPanelElevated else StudioObsidian,
                                    modifier = Modifier.border(
                                        1.dp,
                                        if (selected) StudioAmber else StudioOutline,
                                        RoundedCornerShape(50)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(android.graphics.Color.parseColor(hex)))
                                        )
                                        Text(label, style = MaterialTheme.typography.labelMedium, color = TextIce)
                                    }
                                }
                            }
                        }

                        StudioSliderRow(
                            label = "Chroma Similarity",
                            value = layer.similarity,
                            valueLabel = "${(layer.similarity * 100).toInt()}%",
                            range = 0f..0.75f,
                            onValueChange = { v -> onUpdateLayer(layer.id) { it.copy(similarity = v) } }
                        )
                        StudioSliderRow(
                            label = "Chroma Edge Smoothness",
                            value = layer.smoothness,
                            valueLabel = "${(layer.smoothness * 100).toInt()}%",
                            range = 0f..0.40f,
                            onValueChange = { v -> onUpdateLayer(layer.id) { it.copy(smoothness = v) } }
                        )
                    }
                }
            }
            if (otherLinks.isNotEmpty()) {
                HorizontalDivider(color = StudioOutline)
                Text(
                    "Other Links (${otherLinks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioAmber
                )
                otherLinks.forEach { link ->
                    Surface(
                        onClick = {
                            if (link.url.isNotBlank()) {
                                try {
                                    uriHandler.openUri(link.url)
                                } catch (_: Throwable) {
                                }
                            }
                        },
                        color = StudioPanel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.labelLarge, color = TextIce)
                                if (link.url.isNotBlank()) {
                                    Text(
                                        link.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                            Icon(Icons.Default.OpenInNew, contentDescription = "Open link", tint = StudioAmber, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FsStatusDot(label: String, loaded: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (loaded) TallyGreen else LiveCrimson.copy(alpha = 0.7f))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (loaded) TextIce else TextMuted,
            maxLines = 1
        )
    }
}

@Composable
fun TickerNamePlateDialogSheet(
    settings: StudioSettings,
    activeNamePlateId: String? = null,
    onUpdate: ((StudioSettings) -> StudioSettings) -> Unit,
    onAddNamePlate: (String, String) -> Unit = { _, _ -> },
    onUpdateNamePlate: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteNamePlate: (String) -> Unit = {},
    onTriggerNamePlate: (NamePlateItem) -> Unit = {},
    onDismiss: () -> Unit
) {
    val nextThu = remember { BulletinClockCycle.getNextThursdayDateString() }
    var newTitle by remember { mutableStateOf("") }
    var newSubtitle by remember { mutableStateOf("") }

    StudioModalPanel(
        title = "Headlines, Timer & Name Plates",
        subtitle = "20s Timer / 10s Date • Animated Name Plates (IN → 3.5s → OUT)",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioToggleRow(
                label = "Show News Live Bar & Timer",
                checked = settings.showTicker,
                onCheckedChange = { c -> onUpdate { it.copy(showTicker = c) } }
            )

            Surface(
                color = Color(0xFFD32F2F),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Upper Headline (White Background)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    OutlinedTextField(
                        value = settings.tickerText,
                        onValueChange = { v -> onUpdate { it.copy(tickerText = v) } },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.Black,
                            fontFamily = KalpurushFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color.Black,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = Color(0xFFD32F2F)
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("title1_input")
                    )
                }
            }

            Surface(
                color = Color(0xFFD32F2F),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Lower Headline (Black Background)",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    OutlinedTextField(
                        value = settings.title2Text,
                        onValueChange = { v -> onUpdate { it.copy(title2Text = v) } },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            fontFamily = KalpurushFamily
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = Color.White
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("title2_input")
                    )
                }
            }

            StudioSliderRow(
                label = "Headline Scroll Speed (higher = faster)",
                value = settings.scrollSpeedFactor,
                valueLabel = String.format(Locale.US, "%.1f", settings.scrollSpeedFactor),
                range = 0.5f..6.0f,
                onValueChange = { v -> onUpdate { it.copy(scrollSpeedFactor = v) } }
            )

            StudioSliderRow(
                label = "Upper Headline Size (Kalpurush)",
                value = settings.headline1Scale,
                valueLabel = String.format(Locale.US, "%.2fx", settings.headline1Scale),
                range = 0.75f..1.35f,
                onValueChange = { v -> onUpdate { it.copy(headline1Scale = v) } }
            )

            StudioSliderRow(
                label = "Lower Headline Size (Kalpurush)",
                value = settings.headline2Scale,
                valueLabel = String.format(Locale.US, "%.2fx", settings.headline2Scale),
                range = 0.75f..1.35f,
                onValueChange = { v -> onUpdate { it.copy(headline2Scale = v) } }
            )

            HorizontalDivider(color = StudioOutline)

            StudioToggleRow(
                label = "Use Live System Clock",
                checked = settings.useLiveClock,
                onCheckedChange = { c -> onUpdate { it.copy(useLiveClock = c) } }
            )

            if (!settings.useLiveClock) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(2f)) {
                        StudioTextField(
                            value = settings.startTimeText,
                            onValueChange = { v -> onUpdate { it.copy(startTimeText = v) } },
                            label = "Start Time (12-Hour)",
                            placeholder = "07:00:00",
                            mono = true,
                            tag = "start_time_input"
                        )
                    }
                    Surface(
                        onClick = { onUpdate { it.copy(startTimeIsPm = false) } },
                        color = if (!settings.startTimeIsPm) LiveCrimson else StudioPanel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text("AM", style = MaterialTheme.typography.labelLarge, color = TextIce)
                        }
                    }
                    Surface(
                        onClick = { onUpdate { it.copy(startTimeIsPm = true) } },
                        color = if (settings.startTimeIsPm) LiveCrimson else StudioPanel,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text("PM", style = MaterialTheme.typography.labelLarge, color = TextIce)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(2f)) {
                    StudioTextField(
                        value = settings.customDateText,
                        onValueChange = { v -> onUpdate { it.copy(customDateText = v) } },
                        label = "Date (DD-MM-YYYY)",
                        placeholder = nextThu,
                        mono = true,
                        tag = "custom_date_input"
                    )
                }
                Button(
                    onClick = { onUpdate { it.copy(customDateText = nextThu) } },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Next Thu", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = "Next Thursday: $nextThu (Timer shows 20s, Date shows 10s)",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            HorizontalDivider(color = StudioOutline)

            StudioToggleRow(
                label = "Enable Animated Name Plates",
                checked = settings.showNamePlate,
                onCheckedChange = { c -> onUpdate { it.copy(showNamePlate = c) } }
            )
            StudioSliderRow(
                label = "Name Plate Hold Duration",
                value = settings.namePlateHoldSec,
                valueLabel = String.format(Locale.US, "%.1fs", settings.namePlateHoldSec),
                range = 1.5f..8.0f,
                onValueChange = { v -> onUpdate { it.copy(namePlateHoldSec = v) } }
            )
            Text(
                text = "Each Name Plate gets its own trigger button in the studio dock (IN → ${String.format(Locale.US, "%.1fs", settings.namePlateHoldSec)} hold → OUT).",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )

            settings.namePlates.forEachIndexed { idx, plate ->
                val isPlaying = activeNamePlateId == plate.id
                Surface(
                    color = StudioPanel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (isPlaying) LiveCrimson else StudioOutline,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Name Plate #${idx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPlaying) LiveCrimson else StudioAmber,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onTriggerNamePlate(plate) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPlaying) LiveCrimson else TallyGreen.copy(alpha = 0.25f)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .border(
                                        1.dp,
                                        if (isPlaying) LiveCrimson else TallyGreen,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .testTag("sheet_play_nameplate_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Animate ${plate.title}",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = if (isPlaying) "ON AIR" else "Play ${String.format(Locale.US, "%.1fs", settings.namePlateHoldSec)}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            IconButton(
                                onClick = { onDeleteNamePlate(plate.id) },
                                modifier = Modifier.testTag("sheet_delete_nameplate_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete name plate",
                                    tint = LiveCrimson.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.weight(1f)) {
                                StudioTextField(
                                    value = plate.title,
                                    onValueChange = { v -> onUpdateNamePlate(plate.id, v, plate.subtitle) },
                                    label = "Name / Title",
                                    placeholder = "Presenter",
                                    mono = false,
                                    tag = "nameplate_title_$idx"
                                )
                            }
                            Box(Modifier.weight(1f)) {
                                StudioTextField(
                                    value = plate.subtitle,
                                    onValueChange = { v -> onUpdateNamePlate(plate.id, plate.title, v) },
                                    label = "Subtitle / Role",
                                    placeholder = "MART Live News",
                                    mono = false,
                                    tag = "nameplate_subtitle_$idx"
                                )
                            }
                        }
                    }
                }
            }

            // Add New Name Plate section
            Surface(
                color = StudioPanelElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, StudioAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "+ Add New Name Plate",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioAmber
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            StudioTextField(
                                value = newTitle,
                                onValueChange = { newTitle = it },
                                label = "Name / Title",
                                placeholder = "e.g. Guest Name",
                                mono = false,
                                tag = "new_nameplate_title_input"
                            )
                        }
                        Box(Modifier.weight(1f)) {
                            StudioTextField(
                                value = newSubtitle,
                                onValueChange = { newSubtitle = it },
                                label = "Subtitle / Role",
                                placeholder = "e.g. Designation",
                                mono = false,
                                tag = "new_nameplate_subtitle_input"
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onAddNamePlate(newTitle, newSubtitle)
                            newTitle = ""
                            newSubtitle = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_nameplate_confirm_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.size(6.dp))
                        Text("Add Name Plate Button", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioModalPanel(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = StudioSlate,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(1.dp, StudioOutline.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                listOf(LiveCrimson, StudioAmber.copy(alpha = 0.65f), StudioCyan.copy(alpha = 0.35f))
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextIce
                            )
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSubtle,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(StudioObsidian)
                                .border(1.dp, StudioOutline.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .testTag("sheet_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextIce, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = StudioOutline.copy(alpha = 0.55f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun StudioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    mono: Boolean,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextSubtle.copy(alpha = 0.7f)) },
        singleLine = true,
        textStyle = if (mono) {
            MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, color = TextIce)
        } else {
            MaterialTheme.typography.bodyMedium.copy(color = TextIce)
        },
        colors = studioFieldColors(),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
private fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LiveCrimson,
    unfocusedBorderColor = StudioOutline.copy(alpha = 0.85f),
    focusedLabelColor = LiveCrimson,
    unfocusedLabelColor = TextMuted,
    cursorColor = LiveCrimson,
    focusedContainerColor = StudioObsidian,
    unfocusedContainerColor = StudioObsidian
)

@Composable
private fun StudioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        color = StudioPanel,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, StudioOutline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = TextIce,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = LiveCrimson,
                    uncheckedTrackColor = StudioObsidian,
                    uncheckedBorderColor = StudioOutline
                )
            )
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(StudioPanel)
            .border(1.dp, StudioOutline.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Surface(
                color = StudioObsidian,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.border(1.dp, StudioOutline.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            ) {
                Text(
                    valueLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioAmber,
                    fontFamily = JetBrainsMonoFamily,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LiveCrimson,
                activeTrackColor = LiveCrimson,
                inactiveTrackColor = StudioOutline
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun OverlayToggleChip(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        onClick = { onToggle(!checked) },
        color = if (checked) TallyGreen.copy(alpha = 0.16f) else StudioObsidian,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                1.dp,
                if (checked) TallyGreen.copy(alpha = 0.85f) else StudioOutline.copy(alpha = 0.75f),
                RoundedCornerShape(8.dp)
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (checked) TallyGreen else TextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProChoiceChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) LiveCrimson.copy(alpha = 0.18f) else StudioObsidian,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                1.dp,
                if (selected) LiveCrimson.copy(alpha = 0.85f) else StudioOutline.copy(alpha = 0.75f),
                RoundedCornerShape(8.dp)
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) Color.White else TextMuted,
                maxLines = 1
            )
        }
    }
}
