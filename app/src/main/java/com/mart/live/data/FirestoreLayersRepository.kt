package com.mart.live.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.mart.live.model.BulletinLinkItem
import com.mart.live.model.FirestoreAssetState
import com.mart.live.model.FirestoreSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class FirestoreFetchResult(
    val layer1Path: String = "",
    val layer2Path: String = "",
    val layer3Path: String = "",
    val logoPngPath: String = "",
    val logoVideoUrl: String = "",
    val logoType: String = "",
    val otherLinks: List<BulletinLinkItem> = emptyList(),
    val state: FirestoreAssetState
)

/**
 * Reads the public Firestore document via Firestore REST API v1 — zero hardcoded API keys.
 * Default target matches the attached Rover Bulletin configuration:
 *   projectId: rover-bulletin-headlines
 *   collection: layers
 *   documentId: bulletinLayers
 *
 * Decodes data URIs (base64) and remote URLs into app cache files so both Compose UI
 * and OpenGL/RootEncoder filters render fast with zero lag and survive brief offline gaps.
 */
class FirestoreLayersRepository(private val context: Context) {

    private val cacheDir: File by lazy {
        File(context.cacheDir, "firestore_assets").apply { if (!exists()) mkdirs() }
    }

    fun cachedFile(name: String): File = File(cacheDir, name)

    fun loadCachedState(): FirestoreFetchResult {
        val l1 = cachedFile("layer1.png").takeIf { it.exists() && it.length() > 64 }?.absolutePath.orEmpty()
        val l2 = cachedFile("layer2.png").takeIf { it.exists() && it.length() > 64 }?.absolutePath.orEmpty()
        val l3 = cachedFile("layer3.png").takeIf { it.exists() && it.length() > 64 }?.absolutePath.orEmpty()
        val logoPng = cachedFile("logo.png").takeIf { it.exists() && it.length() > 64 }?.absolutePath.orEmpty()
        val any = l1.isNotEmpty() || l2.isNotEmpty() || l3.isNotEmpty() || logoPng.isNotEmpty()
        return FirestoreFetchResult(
            layer1Path = l1,
            layer2Path = l2,
            layer3Path = l3,
            logoPngPath = logoPng,
            logoType = if (logoPng.isNotEmpty()) "png" else "",
            state = FirestoreAssetState(
                status = if (any) FirestoreSyncStatus.LOADED else FirestoreSyncStatus.IDLE,
                layer1Loaded = l1.isNotEmpty(),
                layer2Loaded = l2.isNotEmpty(),
                layer3Loaded = l3.isNotEmpty(),
                logoLoaded = logoPng.isNotEmpty(),
                logoType = if (logoPng.isNotEmpty()) "png" else "",
                message = if (any) "Loaded cached Firestore assets" else "Waiting to sync Firestore"
            )
        )
    }

    suspend fun fetchBulletinAssets(
        projectId: String,
        collection: String,
        documentId: String
    ): FirestoreFetchResult = withContext(Dispatchers.IO) {
        val cleanProject = projectId.trim().ifBlank { "rover-bulletin-headlines" }
        val cleanCollection = collection.trim().ifBlank { "layers" }
        val cleanDoc = documentId.trim().ifBlank { "bulletinLayers" }

        val endpoint =
            "https://firestore.googleapis.com/v1/projects/$cleanProject/databases/(default)/documents/$cleanCollection/$cleanDoc"

        try {
            val jsonBody = httpGetText(endpoint)
            val root = JSONObject(jsonBody)
            val fields = root.optJSONObject("fields")
                ?: return@withContext FirestoreFetchResult(
                    state = FirestoreAssetState(
                        status = FirestoreSyncStatus.EMPTY,
                        message = "Document $cleanCollection/$cleanDoc has no fields"
                    )
                )

            val rawL1 = fields.optJSONObject("layer1")?.optString("stringValue").orEmpty()
            val rawL2 = fields.optJSONObject("layer2")?.optString("stringValue").orEmpty()
            val rawL3 = fields.optJSONObject("layer3")?.optString("stringValue").orEmpty()

            val l1Path = saveImageFieldToCache(rawL1, "layer1.png", maxDim = 1280)
            val l2Path = saveImageFieldToCache(rawL2, "layer2.png", maxDim = 1280)
            val l3Path = saveImageFieldToCache(rawL3, "layer3.png", maxDim = 1280)

            var logoPngPath = ""
            var logoVideoUrl = ""
            var logoType = ""
            val logoMap = fields.optJSONObject("logo")?.optJSONObject("mapValue")?.optJSONObject("fields")
            if (logoMap != null) {
                val type = logoMap.optJSONObject("type")?.optString("stringValue").orEmpty().lowercase()
                val data = logoMap.optJSONObject("data")?.optString("stringValue").orEmpty()
                val url = logoMap.optJSONObject("url")?.optString("stringValue").orEmpty()

                when {
                    type == "png" && data.isNotBlank() -> {
                        logoPngPath = saveImageFieldToCache(data, "logo.png", maxDim = 512)
                        logoType = if (logoPngPath.isNotEmpty()) "png" else ""
                    }
                    type == "video" && url.isNotBlank() -> {
                        logoVideoUrl = url
                        logoType = "video"
                        // Try fetching a static preview frame for YouTube video logos if available
                        val ytId = extractYouTubeId(url)
                        if (ytId != null) {
                            logoPngPath = saveImageFieldToCache(
                                "https://img.youtube.com/vi/$ytId/hqdefault.jpg",
                                "logo_video_thumb.png",
                                maxDim = 512
                            )
                        }
                    }
                    data.isNotBlank() -> {
                        logoPngPath = saveImageFieldToCache(data, "logo.png", maxDim = 512)
                        logoType = if (logoPngPath.isNotEmpty()) "png" else ""
                    }
                    url.isNotBlank() -> {
                        if (url.contains(".png", ignoreCase = true) ||
                            url.contains(".jpg", ignoreCase = true) ||
                            url.contains(".webp", ignoreCase = true)
                        ) {
                            logoPngPath = saveImageFieldToCache(url, "logo.png", maxDim = 512)
                            logoType = if (logoPngPath.isNotEmpty()) "png" else ""
                        } else {
                            logoVideoUrl = url
                            logoType = "video"
                        }
                    }
                }
            }

            // Parse optional otherLinks array
            val links = mutableListOf<BulletinLinkItem>()
            val linksArray = fields.optJSONObject("otherLinks")
                ?.optJSONObject("arrayValue")
                ?.optJSONArray("values")
            if (linksArray != null) {
                for (i in 0 until linksArray.length()) {
                    val itemFields = linksArray.optJSONObject(i)
                        ?.optJSONObject("mapValue")
                        ?.optJSONObject("fields") ?: continue
                    val title = itemFields.optJSONObject("title")?.optString("stringValue").orEmpty()
                    val url = itemFields.optJSONObject("url")?.optString("stringValue").orEmpty()
                    val thumb = itemFields.optJSONObject("thumbnail")?.optString("stringValue").orEmpty()
                    if (title.isNotBlank() || url.isNotBlank()) {
                        links.add(BulletinLinkItem(title = title.ifBlank { "Link" }, url = url, thumbnail = thumb))
                    }
                }
            }

            val hasLayers = l1Path.isNotEmpty() || l2Path.isNotEmpty() || l3Path.isNotEmpty()
            val hasLogo = logoPngPath.isNotEmpty() || logoVideoUrl.isNotEmpty()
            val status = when {
                hasLayers || hasLogo -> FirestoreSyncStatus.LOADED
                else -> FirestoreSyncStatus.EMPTY
            }
            val summary = buildString {
                if (hasLayers || hasLogo) {
                    val parts = mutableListOf<String>()
                    if (l1Path.isNotEmpty()) parts.add("L1")
                    if (l2Path.isNotEmpty()) parts.add("L2")
                    if (l3Path.isNotEmpty()) parts.add("L3")
                    if (hasLogo) parts.add("Logo")
                    append("Synced: ${parts.joinToString(", ")}")
                } else {
                    append("No layers or logo found in Firestore")
                }
            }

            FirestoreFetchResult(
                layer1Path = l1Path,
                layer2Path = l2Path,
                layer3Path = l3Path,
                logoPngPath = logoPngPath,
                logoVideoUrl = logoVideoUrl,
                logoType = logoType,
                otherLinks = links,
                state = FirestoreAssetState(
                    status = status,
                    layer1Loaded = l1Path.isNotEmpty(),
                    layer2Loaded = l2Path.isNotEmpty(),
                    layer3Loaded = l3Path.isNotEmpty(),
                    logoLoaded = hasLogo,
                    logoType = logoType,
                    logoVideoUrl = logoVideoUrl,
                    otherLinksCount = links.size,
                    message = summary,
                    lastSyncedAtMs = System.currentTimeMillis()
                )
            )
        } catch (t: Throwable) {
            val cached = loadCachedState()
            val errMsg = t.message?.take(80) ?: "Network error"
            cached.copy(
                state = cached.state.copy(
                    status = if (cached.state.hasAnyAsset) FirestoreSyncStatus.LOADED else FirestoreSyncStatus.ERROR,
                    message = if (cached.state.hasAnyAsset) {
                        "Offline — using cached layers ($errMsg)"
                    } else {
                        "Firestore error: $errMsg"
                    }
                )
            )
        }
    }

    private fun saveImageFieldToCache(rawValue: String, fileName: String, maxDim: Int): String {
        val value = rawValue.trim()
        if (value.isBlank()) return ""
        val bytes = try {
            when {
                value.startsWith("data:image", ignoreCase = true) -> {
                    val commaIdx = value.indexOf(',')
                    if (commaIdx <= 0) return ""
                    val b64 = value.substring(commaIdx + 1).replace("\\s+".toRegex(), "")
                    Base64.decode(b64, Base64.DEFAULT)
                }
                value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true) -> {
                    httpGetBytes(value)
                }
                value.length > 100 -> {
                    // Fallback: raw base64 string without data URI prefix
                    Base64.decode(value.replace("\\s+".toRegex(), ""), Base64.DEFAULT)
                }
                else -> return ""
            }
        } catch (_: Throwable) {
            return ""
        }

        if (bytes.isEmpty()) return ""

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return ""

            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return ""

            val outFile = cachedFile(fileName)
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            if (!decoded.isRecycled) decoded.recycle()
            outFile.absolutePath
        } catch (_: Throwable) {
            ""
        }
    }

    private fun httpGetText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    private fun httpGetBytes(urlString: String): ByteArray {
        var current = urlString
        repeat(4) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return ByteArray(0)
                    current = loc
                } else if (code in 200..299) {
                    return conn.inputStream.use { input ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }
                } else {
                    return ByteArray(0)
                }
            } finally {
                conn.disconnect()
            }
        }
        return ByteArray(0)
    }

    private fun extractYouTubeId(url: String): String? {
        val regexes = listOf(
            Regex("""youtube\.com/watch\?v=([\w-]+)"""),
            Regex("""youtu\.be/([\w-]+)"""),
            Regex("""youtube\.com/embed/([\w-]+)""")
        )
        for (r in regexes) {
            val m = r.find(url)
            if (m != null) return m.groupValues[1]
        }
        return null
    }
}
