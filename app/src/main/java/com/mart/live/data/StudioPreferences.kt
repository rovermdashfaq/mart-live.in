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
            rtmpUrl = get("rtmpUrl", defaults.rtmpUrl),
            streamKey = get("streamKey", defaults.streamKey),
            videoBitrateKbps = prefs.getInt("videoBitrateKbps", defaults.videoBitrateKbps),
            audioBitrateKbps = prefs.getInt("audioBitrateKbps", defaults.audioBitrateKbps),
            autoReconnect = prefs.getBoolean("autoReconnect", defaults.autoReconnect),
            reconnectDelaySec = prefs.getInt("reconnectDelaySec", defaults.reconnectDelaySec),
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
            putString("rtmpUrl", s.rtmpUrl)
            putString("streamKey", s.streamKey)
            putInt("videoBitrateKbps", s.videoBitrateKbps)
            putInt("audioBitrateKbps", s.audioBitrateKbps)
            putBoolean("autoReconnect", s.autoReconnect)
            putInt("reconnectDelaySec", s.reconnectDelaySec)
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
}
