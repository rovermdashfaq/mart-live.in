package com.mart.live.rtsp

import android.content.Context
import android.graphics.SurfaceTexture
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import com.pedro.encoder.input.sources.video.VideoSource

@OptIn(UnstableApi::class)
class RtspSource(
    private val context: Context,
    private val url: String
) : VideoSource() {

    private val main = Handler(Looper.getMainLooper())
    private var player: ExoPlayer? = null
    private var surface: Surface? = null
    private var running = false

    override fun create(width: Int, height: Int, fps: Int, rotation: Int): Boolean = true

    override fun start(surfaceTexture: SurfaceTexture) {
        running = true
        surfaceTexture.setDefaultBufferSize(width, height)
        main.post {
            if (!running) return@post
            val out = Surface(surfaceTexture)
            surface = out
            val load = DefaultLoadControl.Builder()
                .setBufferDurationsMs(500, 1000, 250, 500)
                .build()
            player = ExoPlayer.Builder(context)
                .setLoadControl(load)
                .build()
                .also { p ->
                    p.setVideoSurface(out)
                    p.volume = 0f
                    p.addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            main.postDelayed({
                                if (running) {
                                    p.seekToDefaultPosition()
                                    p.prepare()
                                }
                            }, 2000)
                        }
                    })
                    val mediaSource = RtspMediaSource.Factory()
                        .setForceUseRtpTcp(true)
                        .createMediaSource(MediaItem.fromUri(url))
                    p.setMediaSource(mediaSource)
                    p.playWhenReady = true
                    p.prepare()
                }
        }
    }

    override fun stop() {
        running = false
        main.post {
            player?.release()
            player = null
            surface?.release()
            surface = null
        }
    }

    override fun release() {
        stop()
    }

    override fun isRunning(): Boolean = running
}
