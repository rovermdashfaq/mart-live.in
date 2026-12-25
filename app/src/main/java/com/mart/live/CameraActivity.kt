package com.mart.live

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.mart.live.ui.theme.JetBrainsMonoFamily
import com.mart.live.ui.theme.LiveCrimson
import com.mart.live.ui.theme.MartLiveTheme
import com.mart.live.ui.theme.StudioObsidian
import com.mart.live.ui.theme.StudioOutline
import com.mart.live.ui.theme.StudioSlate
import com.mart.live.ui.theme.TallyGreen
import com.mart.live.ui.theme.TextIce
import com.mart.live.ui.theme.TextMuted
import com.mart.live.util.NetworkUtils
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.video.Camera2Source
import com.pedro.rtspserver.RtspServerStream

class CameraActivity : ComponentActivity(), ConnectChecker, SurfaceHolder.Callback {

    private var server: RtspServerStream? = null
    private var hasPermissions by mutableStateOf(false)
    private var serverStatus by mutableStateOf("Starting RTSP server...")
    private var isServing by mutableStateOf(false)
    private var localIp by mutableStateOf("No Wi-Fi")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        localIp = NetworkUtils.getLocalWifiIp()
        hasPermissions = checkCameraPermissions()

        setContent {
            MartLiveTheme {
                val permLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) { results ->
                    hasPermissions = results.values.all { it }
                    if (!hasPermissions) {
                        serverStatus = "Camera and Microphone permissions required"
                    }
                }

                LaunchedEffect(Unit) {
                    if (!hasPermissions) {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    }
                }

                CameraModeScreen(
                    ip = localIp,
                    isServing = isServing,
                    statusText = serverStatus,
                    hasPermissions = hasPermissions,
                    onRequestPermissions = {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.RECORD_AUDIO
                            )
                        )
                    },
                    onSurfaceCallback = this,
                    onCopyUrl = { copyRtspUrl() },
                    onSwitchCamera = {
                        try {
                            val vs = server?.videoSource
                            if (vs is Camera2Source) vs.switchCamera()
                        } catch (_: Throwable) {
                        }
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun checkCameraPermissions(): Boolean {
        val cam = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        val aud = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        return cam == PackageManager.PERMISSION_GRANTED && aud == PackageManager.PERMISSION_GRANTED
    }

    private fun copyRtspUrl() {
        val url = "rtsp://$localIp:8554/"
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("RTSP URL", url))
        Toast.makeText(this, "Copied: $url", Toast.LENGTH_SHORT).show()
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        if (!hasPermissions) return
        val surface = h.surface
        if (surface == null || !surface.isValid) return
        try {
            val s = server ?: RtspServerStream(this, 8554, this).also {
                val videoOk = it.prepareVideo(1280, 720, 2_500_000)
                val audioOk = it.prepareAudio(44100, true, 128_000)
                if (!videoOk || !audioOk) {
                    serverStatus = "Failed to initialize RTSP encoder"
                    return
                }
                server = it
            }
            s.startPreview(surface, 1280, 720)
            if (!s.isStreaming) {
                s.startStream("")
            }
            isServing = true
            localIp = NetworkUtils.getLocalWifiIp()
            serverStatus = "RTSP Active (Port 8554)"
        } catch (t: Throwable) {
            isServing = false
            serverStatus = "Server error: ${t.message ?: ""}"
        }
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, ht: Int) {
        if (w <= 0 || ht <= 0) return
        try {
            val s = server ?: return
            if (s.isOnPreview) {
                s.getGlInterface().setPreviewResolution(w, ht)
            }
        } catch (_: Throwable) {
        }
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        try {
            server?.let { if (it.isOnPreview) it.stopPreview() }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        try {
            server?.release()
        } catch (_: Throwable) {
        }
        server = null
        super.onDestroy()
    }

    override fun onConnectionStarted(url: String) {
        runOnUiThread { serverStatus = "Client connecting..." }
    }

    override fun onConnectionSuccess() {
        runOnUiThread {
            isServing = true
            serverStatus = "Connected to Director phone"
        }
    }

    override fun onConnectionFailed(reason: String) {
        runOnUiThread {
            serverStatus = "Connection failed: $reason"
        }
    }

    override fun onDisconnect() {
        runOnUiThread {
            serverStatus = "RTSP Active (Standby)"
        }
    }

    override fun onAuthError() {}
    override fun onAuthSuccess() {}
}

@Composable
private fun CameraModeScreen(
    ip: String,
    isServing: Boolean,
    statusText: String,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onSurfaceCallback: SurfaceHolder.Callback,
    onCopyUrl: () -> Unit,
    onSwitchCamera: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioObsidian)
    ) {
        if (hasPermissions) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        holder.addCallback(onSurfaceCallback)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = "Camera",
                    tint = LiveCrimson,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Allow permissions to start Camera Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextIce
                )
                Button(
                    onClick = onRequestPermissions,
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    modifier = Modifier.testTag("camera_grant_permission_btn")
                ) {
                    Text("Grant Permissions")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xDD0B0E14), Color.Transparent)
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x99141923))
                            .testTag("camera_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextIce
                        )
                    }

                    Surface(
                        color = Color(0xCC141923),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isServing) TallyGreen else LiveCrimson)
                            )
                            Text(
                                text = "Camera Mode, IP: $ip",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextIce
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xCC141923),
                        shape = RoundedCornerShape(12.dp),
                        onClick = onCopyUrl,
                        modifier = Modifier
                            .border(1.dp, StudioOutline, RoundedCornerShape(12.dp))
                            .testTag("copy_rtsp_url_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "rtsp://$ip:8554/",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyGreen
                            )
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy RTSP URL",
                                tint = TextIce,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSwitchCamera,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xCC141923))
                            .border(1.dp, StudioOutline, CircleShape)
                            .testTag("camera_switch_lens_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch camera lens",
                            tint = TextIce
                        )
                    }
                }
            }
        }

        Surface(
            color = StudioSlate.copy(alpha = 0.88f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 14.dp)
                .border(1.dp, StudioOutline, RoundedCornerShape(50))
        ) {
            Text(
                text = "$statusText • 720p • Connect from Director phone on the same Wi-Fi",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }
    }
}
