package com.mart.live.data

import android.content.Context
import android.content.SharedPreferences
import com.mart.live.model.ChromaLayerConfig
import com.mart.live.model.NamePlateItem
import com.mart.live.model.StudioSettings
import org.json.JSONArray
import org.json.JSONObject

class StudioPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("mart_live_prefs", Context.MODE_PRIVATE)

    fun get(key: String, default: String = ""): String =
        prefs.getString(key, default) ?: default

    fun loadSettings(): StudioSettings {
        val defaults = StudioSettings()
        val layers = defaults.chromaLayers.map { def ->
            ChromaLayerConfig(
                id = def.id,
                labelBn = def.labelBn,
                enabled = prefs.getBoolean("chroma_${def.id}_enabled", def.enabled),
                imageUri = get("chroma_${def.id}_uri", ""),
                keyColorHex = get("chroma_${def.id}_color", def.keyColorHex),
                similarity = prefs.getFloat("chroma_${def.id}_sim", def.similarity),
                smoothness = prefs.getFloat("chroma_${def.id}_smooth", def.smoothness)
            )
        }

        return StudioSettings(
            channelName = get("channelName", defaults.channelName),
            rtmpUrl = get("rtmpUrl", defaults.rtmpUrl),
            streamKey = get("streamKey", defaults.streamKey),
            videoWidth = prefs.getInt("videoWidth", defaults.videoWidth),
            videoHeight = prefs.getInt("videoHeight", defaults.videoHeight),
            videoFps = prefs.getInt("videoFps", defaults.videoFps),
            iFrameIntervalSec = prefs.getInt("iFrameIntervalSec", defaults.iFrameIntervalSec),
            videoBitrateKbps = prefs.getInt("videoBitrateKbps", defaults.videoBitrateKbps),
            audioBitrateKbps = prefs.getInt("audioBitrateKbps", defaults.audioBitrateKbps),
            audioSampleRate = prefs.getInt("audioSampleRate", defaults.audioSampleRate),
            audioStereo = prefs.getBoolean("audioStereo", defaults.audioStereo),
            echoCanceler = prefs.getBoolean("echoCanceler", defaults.echoCanceler),
            noiseSuppressor = prefs.getBoolean("noiseSuppressor", defaults.noiseSuppressor),
            micGain = prefs.getFloat("micGain", defaults.micGain),
            adaptiveBitrate = prefs.getBoolean("adaptiveBitrate", defaults.adaptiveBitrate),
            forceBt709Color = prefs.getBoolean("forceBt709Color", defaults.forceBt709Color),
            forceFpsLimit = prefs.getBoolean("forceFpsLimit", defaults.forceFpsLimit),
            autoReconnect = prefs.getBoolean("autoReconnect", defaults.autoReconnect),
            reconnectDelaySec = prefs.getInt("reconnectDelaySec", defaults.reconnectDelaySec),
            maxReconnectAttempts = prefs.getInt("maxReconnectAttempts", defaults.maxReconnectAttempts),
            exponentialBackoff = prefs.getBoolean("exponentialBackoff", defaults.exponentialBackoff),
            tickerFps = prefs.getInt("tickerFps", defaults.tickerFps),
            headline1Scale = prefs.getFloat("headline1Scale", defaults.headline1Scale),
            headline2Scale = prefs.getFloat("headline2Scale", defaults.headline2Scale),
            namePlateHoldSec = prefs.getFloat("namePlateHoldSec", defaults.namePlateHoldSec),
            logoSize = prefs.getString("logosize", "160")?.toFloatOrNull() ?: defaults.logoSize,
            logo2Size = prefs.getString("logo2size", "160")?.toFloatOrNull() ?: defaults.logo2Size,
            badgeSize = prefs.getFloat("badgeSize", defaults.badgeSize),
            videoLogoSize = prefs.getFloat("videoLogoSize", defaults.videoLogoSize),
            logoX = prefs.getFloat("logoX", defaults.logoX),
            logoY = prefs.getFloat("logoY", defaults.logoY),
            logo2X = prefs.getFloat("logo2X", defaults.logo2X),
            logo2Y = prefs.getFloat("logo2Y", defaults.logo2Y),
            badgeX = prefs.getFloat("badgeX", defaults.badgeX),
            badgeY = prefs.getFloat("badgeY", defaults.badgeY),
            videoLogoX = prefs.getFloat("videoLogoX", defaults.videoLogoX),
            videoLogoY = prefs.getFloat("videoLogoY", defaults.videoLogoY),
            nameX = prefs.getFloat("nameX", defaults.nameX),
            nameY = prefs.getFloat("nameY", defaults.nameY),
            logoUri = get("logo", ""),
            logo2Uri = get("logo2", ""),
            badgeUri = get("badge", ""),
            videoLogoUri = get("videologo", ""),
            showLogo = prefs.getBoolean("showLogo", defaults.showLogo),
            showLogo2 = prefs.getBoolean("showLogo2", defaults.showLogo2),
            showBadge = prefs.getBoolean("showBadge", defaults.showBadge),
            showVideoLogo = prefs.getBoolean("showVideoLogo", defaults.showVideoLogo),
            showNamePlate = prefs.getBoolean("showNamePlate", defaults.showNamePlate),
            showTicker = prefs.getBoolean("showTicker", defaults.showTicker),
            nameTitle = get("nameTitle", defaults.nameTitle),
            nameSubtitle = get("nameSubtitle", defaults.nameSubtitle),
            namePlates = loadNamePlates(
                legacyTitle = get("nameTitle", defaults.nameTitle),
                legacySubtitle = get("nameSubtitle", defaults.nameSubtitle)
            ),
            tickerText = get("tickerText", defaults.tickerText),
            title2Text = get("title2Text", defaults.title2Text),
            scrollSpeedFactor = prefs.getFloat("scrollSpeedFactor", defaults.scrollSpeedFactor),
            startTimeText = get("startTimeText", defaults.startTimeText),
            startTimeIsPm = prefs.getBoolean("startTimeIsPm", defaults.startTimeIsPm),
            useLiveClock = prefs.getBoolean("useLiveClock", defaults.useLiveClock),
            customDateText = get("customDateText", defaults.customDateText),
            tickerSpeed = prefs.getFloat("tickerSpeed", defaults.tickerSpeed),
            bulletinMode = prefs.getBoolean("bulletinMode", defaults.bulletinMode),
            bulletinHeadline = get("bulletinHeadline", defaults.bulletinHeadline),
            chromaLayers = layers,
            cam1Ip = get("cam1", ""),
            cam2Ip = get("cam2", ""),
            firestoreProjectId = get("firestoreProjectId", defaults.firestoreProjectId),
            firestoreCollection = get("firestoreCollection", defaults.firestoreCollection),
            firestoreDocumentId = get("firestoreDocumentId", defaults.firestoreDocumentId),
            firestoreAutoLoad = prefs.getBoolean("firestoreAutoLoad", defaults.firestoreAutoLoad),
            firestoreLogoUrl = get("firestoreLogoUrl", "")
        )
    }

    fun saveSettings(s: StudioSettings) {
        prefs.edit().apply {
            putString("channelName", s.channelName)
            putString("rtmpUrl", s.rtmpUrl)
            putString("streamKey", s.streamKey)
            putInt("videoWidth", s.videoWidth)
            putInt("videoHeight", s.videoHeight)
            putInt("videoFps", s.videoFps)
            putInt("iFrameIntervalSec", s.iFrameIntervalSec)
            putInt("videoBitrateKbps", s.videoBitrateKbps)
            putInt("audioBitrateKbps", s.audioBitrateKbps)
            putInt("audioSampleRate", s.audioSampleRate)
            putBoolean("audioStereo", s.audioStereo)
            putBoolean("echoCanceler", s.echoCanceler)
            putBoolean("noiseSuppressor", s.noiseSuppressor)
            putFloat("micGain", s.micGain)
            putBoolean("adaptiveBitrate", s.adaptiveBitrate)
            putBoolean("forceBt709Color", s.forceBt709Color)
            putBoolean("forceFpsLimit", s.forceFpsLimit)
            putBoolean("autoReconnect", s.autoReconnect)
            putInt("reconnectDelaySec", s.reconnectDelaySec)
            putInt("maxReconnectAttempts", s.maxReconnectAttempts)
            putBoolean("exponentialBackoff", s.exponentialBackoff)
            putInt("tickerFps", s.tickerFps)
            putFloat("headline1Scale", s.headline1Scale)
            putFloat("headline2Scale", s.headline2Scale)
            putFloat("namePlateHoldSec", s.namePlateHoldSec)
            putString("logosize", s.logoSize.toInt().toString())
            putString("logo2size", s.logo2Size.toInt().toString())
            putFloat("badgeSize", s.badgeSize)
            putFloat("videoLogoSize", s.videoLogoSize)
            putFloat("logoX", s.logoX)
            putFloat("logoY", s.logoY)
            putFloat("logo2X", s.logo2X)
            putFloat("logo2Y", s.logo2Y)
            putFloat("badgeX", s.badgeX)
            putFloat("badgeY", s.badgeY)
            putFloat("videoLogoX", s.videoLogoX)
            putFloat("videoLogoY", s.videoLogoY)
            putFloat("nameX", s.nameX)
            putFloat("nameY", s.nameY)
            putString("logo", s.logoUri)
            putString("logo2", s.logo2Uri)
            putString("badge", s.badgeUri)
            putString("videologo", s.videoLogoUri)
            putBoolean("showLogo", s.showLogo)
            putBoolean("showLogo2", s.showLogo2)
            putBoolean("showBadge", s.showBadge)
            putBoolean("showVideoLogo", s.showVideoLogo)
            putBoolean("showNamePlate", s.showNamePlate)
            putBoolean("showTicker", s.showTicker)
            putString("nameTitle", s.nameTitle)
            putString("nameSubtitle", s.nameSubtitle)
            putString("namePlatesJson", encodeNamePlates(s.namePlates))
            putString("tickerText", s.tickerText)
            putString("title2Text", s.title2Text)
            putFloat("scrollSpeedFactor", s.scrollSpeedFactor)
            putString("startTimeText", s.startTimeText)
            putBoolean("startTimeIsPm", s.startTimeIsPm)
            putBoolean("useLiveClock", s.useLiveClock)
            putString("customDateText", s.customDateText)
            putFloat("tickerSpeed", s.tickerSpeed)
            putBoolean("bulletinMode", s.bulletinMode)
            putString("bulletinHeadline", s.bulletinHeadline)
            s.chromaLayers.forEach { l ->
                putBoolean("chroma_${l.id}_enabled", l.enabled)
                putString("chroma_${l.id}_uri", l.imageUri)
                putString("chroma_${l.id}_color", l.keyColorHex)
                putFloat("chroma_${l.id}_sim", l.similarity)
                putFloat("chroma_${l.id}_smooth", l.smoothness)
            }
            putString("cam1", s.cam1Ip)
            putString("cam2", s.cam2Ip)
            putString("firestoreProjectId", s.firestoreProjectId)
            putString("firestoreCollection", s.firestoreCollection)
            putString("firestoreDocumentId", s.firestoreDocumentId)
            putBoolean("firestoreAutoLoad", s.firestoreAutoLoad)
            putString("firestoreLogoUrl", s.firestoreLogoUrl)
            apply()
        }
    }

    fun saveCameraIps(cam1Ip: String, cam2Ip: String) {
        prefs.edit()
            .putString("cam1", cam1Ip.trim())
            .putString("cam2", cam2Ip.trim())
            .apply()
    }

    private fun loadNamePlates(legacyTitle: String, legacySubtitle: String): List<NamePlateItem> {
        val raw = get("namePlatesJson", "")
        if (raw.isNotBlank()) {
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<NamePlateItem>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { "np_${i + 1}" }
                    val title = obj.optString("title")
                    val subtitle = obj.optString("subtitle")
                    if (title.isNotBlank() || subtitle.isNotBlank()) {
                        list.add(NamePlateItem(id = id, title = title, subtitle = subtitle))
                    }
                }
                if (list.isNotEmpty()) return list
            } catch (_: Throwable) {
            }
        }
        return listOf(
            NamePlateItem(
                id = "np_1",
                title = legacyTitle.ifBlank { "Presenter" },
                subtitle = legacySubtitle.ifBlank { "MART Live News" }
            )
        )
    }

    private fun encodeNamePlates(items: List<NamePlateItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("subtitle", item.subtitle)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    /**
     * Exports non-sensitive studio profile JSON (streamKey is intentionally excluded for security).
     */
    fun exportSafeConfigJson(s: StudioSettings): String {
        val obj = JSONObject().apply {
            put("app", "MART Live")
            put("schemaVersion", 2)
            put("exportedAtMs", System.currentTimeMillis())
            put("channelName", s.channelName)
            put("rtmpUrl", s.rtmpUrl)
            put("videoWidth", s.videoWidth)
            put("videoHeight", s.videoHeight)
            put("videoFps", s.videoFps)
            put("iFrameIntervalSec", s.iFrameIntervalSec)
            put("videoBitrateKbps", s.videoBitrateKbps)
            put("audioBitrateKbps", s.audioBitrateKbps)
            put("audioSampleRate", s.audioSampleRate)
            put("audioStereo", s.audioStereo)
            put("echoCanceler", s.echoCanceler)
            put("noiseSuppressor", s.noiseSuppressor)
            put("micGain", s.micGain.toDouble())
            put("adaptiveBitrate", s.adaptiveBitrate)
            put("forceBt709Color", s.forceBt709Color)
            put("forceFpsLimit", s.forceFpsLimit)
            put("autoReconnect", s.autoReconnect)
            put("reconnectDelaySec", s.reconnectDelaySec)
            put("maxReconnectAttempts", s.maxReconnectAttempts)
            put("exponentialBackoff", s.exponentialBackoff)
            put("tickerFps", s.tickerFps)
            put("headline1Scale", s.headline1Scale.toDouble())
            put("headline2Scale", s.headline2Scale.toDouble())
            put("namePlateHoldSec", s.namePlateHoldSec.toDouble())
            put("logoSize", s.logoSize.toDouble())
            put("logo2Size", s.logo2Size.toDouble())
            put("badgeSize", s.badgeSize.toDouble())
            put("videoLogoSize", s.videoLogoSize.toDouble())
            put("logoX", s.logoX.toDouble())
            put("logoY", s.logoY.toDouble())
            put("logo2X", s.logo2X.toDouble())
            put("logo2Y", s.logo2Y.toDouble())
            put("badgeX", s.badgeX.toDouble())
            put("badgeY", s.badgeY.toDouble())
            put("videoLogoX", s.videoLogoX.toDouble())
            put("videoLogoY", s.videoLogoY.toDouble())
            put("nameX", s.nameX.toDouble())
            put("nameY", s.nameY.toDouble())
            put("showLogo", s.showLogo)
            put("showLogo2", s.showLogo2)
            put("showBadge", s.showBadge)
            put("showVideoLogo", s.showVideoLogo)
            put("showNamePlate", s.showNamePlate)
            put("showTicker", s.showTicker)
            put("nameTitle", s.nameTitle)
            put("nameSubtitle", s.nameSubtitle)
            put("tickerText", s.tickerText)
            put("title2Text", s.title2Text)
            put("scrollSpeedFactor", s.scrollSpeedFactor.toDouble())
            put("startTimeText", s.startTimeText)
            put("startTimeIsPm", s.startTimeIsPm)
            put("useLiveClock", s.useLiveClock)
            put("customDateText", s.customDateText)
            put("tickerSpeed", s.tickerSpeed.toDouble())
            put("bulletinMode", s.bulletinMode)
            put("bulletinHeadline", s.bulletinHeadline)
            put("cam1Ip", s.cam1Ip)
            put("cam2Ip", s.cam2Ip)
            put("firestoreProjectId", s.firestoreProjectId)
            put("firestoreCollection", s.firestoreCollection)
            put("firestoreDocumentId", s.firestoreDocumentId)
            put("firestoreAutoLoad", s.firestoreAutoLoad)
            put("namePlates", JSONArray(encodeNamePlates(s.namePlates)))
            val chromaArr = JSONArray()
            s.chromaLayers.forEach { l ->
                chromaArr.put(
                    JSONObject().apply {
                        put("id", l.id)
                        put("enabled", l.enabled)
                        put("keyColorHex", l.keyColorHex)
                        put("similarity", l.similarity.toDouble())
                        put("smoothness", l.smoothness.toDouble())
                    }
                )
            }
            put("chromaLayers", chromaArr)
        }
        return obj.toString(2)
    }

    /**
     * Parses and validates a backup JSON string into [StudioSettings].
     * Always preserves the existing `streamKey` and local image URIs when omitted.
     */
    fun importConfigJson(rawJson: String, current: StudioSettings): Result<StudioSettings> {
        return try {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("Backup JSON is empty"))
            }
            if (trimmed.length > 512_000) {
                return Result.failure(IllegalArgumentException("Backup file is too large"))
            }
            val obj = JSONObject(trimmed)

            fun optFloatBounded(key: String, fallback: Float, min: Float, max: Float): Float {
                if (!obj.has(key) || obj.isNull(key)) return fallback
                val v = obj.optDouble(key, fallback.toDouble())
                return if (v.isFinite()) v.toFloat().coerceIn(min, max) else fallback
            }

            fun optIntBounded(key: String, fallback: Int, min: Int, max: Int): Int {
                if (!obj.has(key) || obj.isNull(key)) return fallback
                return obj.optInt(key, fallback).coerceIn(min, max)
            }

            fun optSafeString(key: String, fallback: String): String {
                if (!obj.has(key) || obj.isNull(key)) return fallback
                return obj.optString(key, fallback)
            }

            val parsedPlates = if (obj.has("namePlates") && !obj.isNull("namePlates")) {
                val arr = obj.optJSONArray("namePlates")
                val list = mutableListOf<NamePlateItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val id = item.optString("id").ifBlank { "np_${i + 1}" }
                        val title = item.optString("title")
                        val subtitle = item.optString("subtitle")
                        if (title.isNotBlank() || subtitle.isNotBlank()) {
                            list.add(NamePlateItem(id = id, title = title, subtitle = subtitle))
                        }
                    }
                }
                if (list.isNotEmpty()) list else current.namePlates
            } else {
                current.namePlates
            }

            val parsedChroma = if (obj.has("chromaLayers") && !obj.isNull("chromaLayers")) {
                val arr = obj.optJSONArray("chromaLayers")
                if (arr != null) {
                    val map = mutableMapOf<Int, JSONObject>()
                    for (i in 0 until arr.length()) {
                        val layerObj = arr.optJSONObject(i) ?: continue
                        val id = layerObj.optInt("id", -1)
                        if (id in 1..3) map[id] = layerObj
                    }
                    current.chromaLayers.map { existing ->
                        val remote = map[existing.id] ?: return@map existing
                        val sim = remote.optDouble("similarity", existing.similarity.toDouble())
                            .takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 0.8f) ?: existing.similarity
                        val smooth = remote.optDouble("smoothness", existing.smoothness.toDouble())
                            .takeIf { it.isFinite() }?.toFloat()?.coerceIn(0f, 0.5f) ?: existing.smoothness
                        existing.copy(
                            enabled = remote.optBoolean("enabled", existing.enabled),
                            keyColorHex = remote.optString("keyColorHex", existing.keyColorHex)
                                .ifBlank { existing.keyColorHex },
                            similarity = sim,
                            smoothness = smooth
                        )
                    }
                } else {
                    current.chromaLayers
                }
            } else {
                current.chromaLayers
            }

            val restored = current.copy(
                channelName = optSafeString("channelName", current.channelName),
                rtmpUrl = optSafeString("rtmpUrl", current.rtmpUrl).ifBlank { current.rtmpUrl },
                // Keep existing streamKey strictly intact
                streamKey = current.streamKey,
                videoWidth = optIntBounded("videoWidth", current.videoWidth, 640, 1920),
                videoHeight = optIntBounded("videoHeight", current.videoHeight, 360, 1080),
                videoFps = optIntBounded("videoFps", current.videoFps, 15, 60),
                iFrameIntervalSec = optIntBounded("iFrameIntervalSec", current.iFrameIntervalSec, 1, 5),
                videoBitrateKbps = optIntBounded("videoBitrateKbps", current.videoBitrateKbps, 600, 10000),
                audioBitrateKbps = optIntBounded("audioBitrateKbps", current.audioBitrateKbps, 48, 256),
                audioSampleRate = optIntBounded("audioSampleRate", current.audioSampleRate, 16000, 48000),
                audioStereo = obj.optBoolean("audioStereo", current.audioStereo),
                echoCanceler = obj.optBoolean("echoCanceler", current.echoCanceler),
                noiseSuppressor = obj.optBoolean("noiseSuppressor", current.noiseSuppressor),
                micGain = optFloatBounded("micGain", current.micGain, 0f, 2.5f),
                adaptiveBitrate = obj.optBoolean("adaptiveBitrate", current.adaptiveBitrate),
                forceBt709Color = obj.optBoolean("forceBt709Color", current.forceBt709Color),
                forceFpsLimit = obj.optBoolean("forceFpsLimit", current.forceFpsLimit),
                autoReconnect = obj.optBoolean("autoReconnect", current.autoReconnect),
                reconnectDelaySec = optIntBounded("reconnectDelaySec", current.reconnectDelaySec, 1, 30),
                maxReconnectAttempts = optIntBounded("maxReconnectAttempts", current.maxReconnectAttempts, 1, 20),
                exponentialBackoff = obj.optBoolean("exponentialBackoff", current.exponentialBackoff),
                tickerFps = optIntBounded("tickerFps", current.tickerFps, 10, 60),
                headline1Scale = optFloatBounded("headline1Scale", current.headline1Scale, 0.7f, 1.5f),
                headline2Scale = optFloatBounded("headline2Scale", current.headline2Scale, 0.7f, 1.5f),
                namePlateHoldSec = optFloatBounded("namePlateHoldSec", current.namePlateHoldSec, 1.0f, 10.0f),
                logoSize = optFloatBounded("logoSize", current.logoSize, 40f, 500f),
                logo2Size = optFloatBounded("logo2Size", current.logo2Size, 40f, 500f),
                badgeSize = optFloatBounded("badgeSize", current.badgeSize, 40f, 500f),
                videoLogoSize = optFloatBounded("videoLogoSize", current.videoLogoSize, 40f, 500f),
                logoX = optFloatBounded("logoX", current.logoX, 0f, 1872f),
                logoY = optFloatBounded("logoY", current.logoY, 0f, 1032f),
                logo2X = optFloatBounded("logo2X", current.logo2X, 0f, 1872f),
                logo2Y = optFloatBounded("logo2Y", current.logo2Y, 0f, 1032f),
                badgeX = optFloatBounded("badgeX", current.badgeX, 0f, 1872f),
                badgeY = optFloatBounded("badgeY", current.badgeY, 0f, 1032f),
                videoLogoX = optFloatBounded("videoLogoX", current.videoLogoX, 0f, 1872f),
                videoLogoY = optFloatBounded("videoLogoY", current.videoLogoY, 0f, 1032f),
                nameX = optFloatBounded("nameX", current.nameX, 0f, 1800f),
                nameY = optFloatBounded("nameY", current.nameY, 0f, 1016f),
                showLogo = obj.optBoolean("showLogo", current.showLogo),
                showLogo2 = obj.optBoolean("showLogo2", current.showLogo2),
                showBadge = obj.optBoolean("showBadge", current.showBadge),
                showVideoLogo = obj.optBoolean("showVideoLogo", current.showVideoLogo),
                showNamePlate = obj.optBoolean("showNamePlate", current.showNamePlate),
                showTicker = obj.optBoolean("showTicker", current.showTicker),
                nameTitle = optSafeString("nameTitle", parsedPlates.firstOrNull()?.title ?: current.nameTitle),
                nameSubtitle = optSafeString("nameSubtitle", parsedPlates.firstOrNull()?.subtitle ?: current.nameSubtitle),
                namePlates = parsedPlates,
                tickerText = optSafeString("tickerText", current.tickerText),
                title2Text = optSafeString("title2Text", current.title2Text),
                scrollSpeedFactor = optFloatBounded("scrollSpeedFactor", current.scrollSpeedFactor, 0.3f, 3.0f),
                startTimeText = optSafeString("startTimeText", current.startTimeText),
                startTimeIsPm = obj.optBoolean("startTimeIsPm", current.startTimeIsPm),
                useLiveClock = obj.optBoolean("useLiveClock", current.useLiveClock),
                customDateText = optSafeString("customDateText", current.customDateText),
                tickerSpeed = optFloatBounded("tickerSpeed", current.tickerSpeed, 20f, 400f),
                bulletinMode = obj.optBoolean("bulletinMode", current.bulletinMode),
                bulletinHeadline = optSafeString("bulletinHeadline", current.bulletinHeadline),
                chromaLayers = parsedChroma,
                cam1Ip = optSafeString("cam1Ip", current.cam1Ip),
                cam2Ip = optSafeString("cam2Ip", current.cam2Ip),
                firestoreProjectId = optSafeString("firestoreProjectId", current.firestoreProjectId)
                    .ifBlank { current.firestoreProjectId },
                firestoreCollection = optSafeString("firestoreCollection", current.firestoreCollection)
                    .ifBlank { current.firestoreCollection },
                firestoreDocumentId = optSafeString("firestoreDocumentId", current.firestoreDocumentId)
                    .ifBlank { current.firestoreDocumentId },
                firestoreAutoLoad = obj.optBoolean("firestoreAutoLoad", current.firestoreAutoLoad)
            )
            Result.success(restored)
        } catch (t: Throwable) {
            Result.failure(IllegalArgumentException("Invalid backup format: ${t.message ?: "Parse error"}"))
        }
    }
}

