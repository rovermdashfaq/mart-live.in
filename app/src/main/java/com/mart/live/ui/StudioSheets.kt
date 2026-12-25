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
import com.mart.live.model.BulletinLinkItem
import com.mart.live.model.FirestoreAssetState
import com.mart.live.model.FirestoreSyncStatus
import com.mart.live.model.NamePlateItem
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
import com.mart.live.ui.theme.StudioObsidian
import com.mart.live.ui.theme.StudioOutline
import com.mart.live.ui.theme.StudioPanel
import com.mart.live.ui.theme.StudioPanelElevated
import com.mart.live.ui.theme.StudioSlate
import com.mart.live.ui.theme.TallyGreen
import com.mart.live.ui.theme.TextIce
import com.mart.live.ui.theme.TextMuted
import com.mart.live.util.BulletinClockCycle
import java.util.Locale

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
    onUpdate: ((StudioSettings) -> StudioSettings) -> Unit,
    onSyncFirestore: () -> Unit = {},
    onResetPositions: () -> Unit,
    onDismiss: () -> Unit
) {
    var showKey by remember { mutableStateOf(false) }

    StudioModalPanel(
        title = "Settings",
        subtitle = "YouTube RTMP • Encoding • Overlay Sizes",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            StudioToggleRow(
                label = "Auto Reconnect",
                checked = settings.autoReconnect,
                onCheckedChange = { c -> onUpdate { it.copy(autoReconnect = c) } }
            )

            if (settings.autoReconnect) {
                StudioSliderRow(
                    label = "Reconnect Delay",
                    value = settings.reconnectDelaySec.toFloat(),
                    valueLabel = "${settings.reconnectDelaySec}s",
                    range = 2f..20f,
                    onValueChange = { v -> onUpdate { it.copy(reconnectDelaySec = v.toInt()) } }
                )
            }

            StudioSliderRow(
                label = "Video Bitrate (720p)",
                value = settings.videoBitrateKbps.toFloat(),
                valueLabel = "${settings.videoBitrateKbps} kbps",
                range = 1000f..6000f,
                onValueChange = { v -> onUpdate { it.copy(videoBitrateKbps = (v / 250f).toInt() * 250) } }
            )

            HorizontalDivider(color = StudioOutline)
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

            HorizontalDivider(color = StudioOutline)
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

            OutlinedButton(
                onClick = onResetPositions,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("reset_positions_btn")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = StudioAmber)
                Spacer(Modifier.size(8.dp))
                Text("Reset All Overlay Positions", color = TextIce)
            }
        }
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
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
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
            Text(
                text = "Each Name Plate gets its own trigger button in the studio dock (IN → 3.5s hold → OUT).",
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
                                    text = if (isPlaying) "ON AIR" else "Play 3.5s",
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
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .border(1.dp, StudioOutline, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, color = TextIce)
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("sheet_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextIce)
                    }
                }
                HorizontalDivider(color = StudioOutline)
                content()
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
        placeholder = { Text(placeholder, color = TextMuted.copy(alpha = 0.6f)) },
        singleLine = true,
        textStyle = if (mono) {
            MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, color = TextIce)
        } else {
            MaterialTheme.typography.bodyMedium.copy(color = TextIce)
        },
        colors = studioFieldColors(),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
private fun studioFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LiveCrimson,
    unfocusedBorderColor = StudioOutline,
    focusedLabelColor = LiveCrimson,
    unfocusedLabelColor = TextMuted,
    cursorColor = LiveCrimson,
    focusedContainerColor = StudioPanel,
    unfocusedContainerColor = StudioPanel
)

@Composable
private fun StudioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = TextIce)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = LiveCrimson)
        )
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
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelSmall,
                color = StudioAmber,
                fontFamily = JetBrainsMonoFamily
            )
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
            modifier = Modifier.height(28.dp)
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
        color = if (checked) TallyGreen.copy(alpha = 0.2f) else StudioPanel,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                1.dp,
                if (checked) TallyGreen else StudioOutline,
                RoundedCornerShape(10.dp)
            )
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (checked) TallyGreen else TextMuted,
                maxLines = 1
            )
        }
    }
}
