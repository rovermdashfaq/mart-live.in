package com.mart.live.graphics

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import com.example.R
import com.mart.live.model.ChromaLayerConfig
import com.mart.live.model.VirtualCanvas
import com.mart.live.ui.theme.StudioFonts

class OverlayRenderer(private val context: Context) {

    // Bounded 16 MB cache prevents OOM on low/mid-range phones
    private val maxCacheKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(8192, 24576)
    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    // Reusable double-buffered ticker bitmaps (zero per-frame Bitmap allocations)
    private val tickerWidth = VirtualCanvas.WIDTH.toInt()
    private val tickerBarTopY = 632f
    private val tickerHeight = (VirtualCanvas.HEIGHT - tickerBarTopY).toInt()
    private val tickerBufferA: Bitmap by lazy { Bitmap.createBitmap(tickerWidth, tickerHeight, Bitmap.Config.ARGB_8888) }
    private val tickerBufferB: Bitmap by lazy { Bitmap.createBitmap(tickerWidth, tickerHeight, Bitmap.Config.ARGB_8888) }
    private val tickerCanvasA: Canvas by lazy { Canvas(tickerBufferA) }
    private val tickerCanvasB: Canvas by lazy { Canvas(tickerBufferB) }
    private var useBufferA = true

    // Separate tiny double-buffered bitmap for timer/date so it ALWAYS draws ON TOP of Layer 3 PNG
    private val timerBoxWidth = 220
    private val timerBufferA: Bitmap by lazy { Bitmap.createBitmap(timerBoxWidth, tickerHeight, Bitmap.Config.ARGB_8888) }
    private val timerBufferB: Bitmap by lazy { Bitmap.createBitmap(timerBoxWidth, tickerHeight, Bitmap.Config.ARGB_8888) }
    private val timerCanvasA: Canvas by lazy { Canvas(timerBufferA) }
    private val timerCanvasB: Canvas by lazy { Canvas(timerBufferB) }
    private var useTimerBufferA = true

    // Double-buffered reusable 720x152 bitmaps for smooth zero-allocation nameplate IN/OUT animation
    private val npWidth = 720
    private val npHeight = 152
    private val npBufferA: Bitmap by lazy { Bitmap.createBitmap(npWidth, npHeight, Bitmap.Config.ARGB_8888) }
    private val npBufferB: Bitmap by lazy { Bitmap.createBitmap(npWidth, npHeight, Bitmap.Config.ARGB_8888) }
    private val npCanvasA: Canvas by lazy { Canvas(npBufferA) }
    private val npCanvasB: Canvas by lazy { Canvas(npBufferB) }
    private var useNpBufferA = true
    private val npWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val npRedBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DF4252") }
    private val npStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D92534") }
    private val npShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(55, 0, 0, 0) }
    private val npSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val npTitlePaint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = Color.parseColor("#111111")
            typeface = this@OverlayRenderer.typeface
            isFakeBoldText = true
            textSize = 42f
        }
    }
    private val npSubPaint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = Color.WHITE
            typeface = this@OverlayRenderer.typeface
            textSize = 31f
        }
    }

    // Reusable ticker Paints & Path (zero allocations per frame)
    private val scale720 = VirtualCanvas.WIDTH / 1920f
    private val whiteBgPaint = Paint().apply { color = Color.WHITE }
    private val blackBgPaint = Paint().apply { color = Color.BLACK }
    private val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D32F2F") }
    private val baseTitle1Size = 50f * scale720
    private val baseTitle2Size = 40f * scale720
    private val title1Paint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = Color.BLACK
            typeface = this@OverlayRenderer.typeface
            isFakeBoldText = true
            textSize = baseTitle1Size
        }
    }
    private val title2Paint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).apply {
            color = Color.WHITE
            typeface = this@OverlayRenderer.typeface
            textSize = baseTitle2Size
        }
    }
    private val labelPaint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = this@OverlayRenderer.typeface
            isFakeBoldText = true
            textSize = 30f
        }
    }
    private val timerPaint by lazy {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = this@OverlayRenderer.typeface
            isFakeBoldText = true
        }
    }
    private val leftBadgePath = Path().apply {
        moveTo(0f, 0f)
        lineTo(156f, 0f)
        lineTo(142f, tickerHeight.toFloat())
        lineTo(0f, tickerHeight.toFloat())
        close()
    }

    // Cached headline widths to avoid repeated measureText calls
    private var lastMeasuredTitle1 = ""
    private var lastMeasuredScale1 = 1f
    private var lastMeasuredWidth1 = 300f
    private var lastMeasuredTitle2 = ""
    private var lastMeasuredScale2 = 1f
    private var lastMeasuredWidth2 = 300f

    // Reusable pixel array for fast chroma-keying
    private var chromaPixelBuffer: IntArray? = null

    private val typeface get() = StudioFonts.kalpurushTypeface(context)

    @Synchronized
    fun clearCacheFor(uri: String) {
        val snapshot = bitmapCache.snapshot().keys.filter { it.startsWith(uri) }
        snapshot.forEach { bitmapCache.remove(it) }
    }

    @Synchronized
    fun clearAllCache() {
        bitmapCache.evictAll()
        chromaPixelBuffer = null
    }

    fun loadBitmapFromUri(uriString: String, maxSize: Int = 600): Bitmap? {
        if (uriString.isBlank()) return null
        val cacheKey = "$uriString#$maxSize"
        bitmapCache[cacheKey]?.let { if (!it.isRecycled) return it }
        return try {
            val decoded = when {
                uriString.startsWith("data:image", ignoreCase = true) -> {
                    val commaIdx = uriString.indexOf(',')
                    if (commaIdx <= 0) return null
                    val raw = android.util.Base64.decode(
                        uriString.substring(commaIdx + 1).replace("\\s+".toRegex(), ""),
                        android.util.Base64.DEFAULT
                    )
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                }
                uriString.startsWith("/") || uriString.startsWith("file://", ignoreCase = true) -> {
                    val path = if (uriString.startsWith("file://", ignoreCase = true)) {
                        Uri.parse(uriString).path ?: uriString.removePrefix("file://")
                    } else {
                        uriString
                    }
                    val file = java.io.File(path)
                    if (!file.exists()) return null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    var sample = 1
                    while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                }
                else -> {
                    val uri = Uri.parse(uriString)
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    var sample = 1
                    while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
                        sample *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                }
            }
            if (decoded != null) {
                synchronized(this) { bitmapCache.put(cacheKey, decoded) }
            }
            decoded
        } catch (_: Throwable) {
            null
        }
    }

    fun loadDrawableBitmap(resId: Int, width: Int, height: Int): Bitmap? {
        return try {
            val key = "res:$resId:$width:$height"
            bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
            val raw = BitmapFactory.decodeResource(context.resources, resId) ?: return null
            val scaled = Bitmap.createScaledBitmap(raw, width, height, true)
            if (scaled != raw && !raw.isRecycled) raw.recycle()
            synchronized(this) { bitmapCache.put(key, scaled) }
            scaled
        } catch (_: Throwable) {
            null
        }
    }

    fun drawLogoBitmap(uriString: String, label: String = "MART", sizePx: Int = 400): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val src = loadBitmapFromUri(uriString, sizePx)
        if (src != null) {
            val dst = fitCenterRect(src.width, src.height, sizePx.toFloat(), sizePx.toFloat())
            canvas.drawBitmap(src, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val pad = sizePx * 0.08f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    Color.parseColor("#E52D27"),
                    Color.parseColor("#9C1814"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(
                RectF(pad, pad, sizePx - pad, sizePx - pad),
                sizePx * 0.22f, sizePx * 0.22f, bgPaint
            )
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.03f
                color = Color.WHITE
                alpha = 210
            }
            canvas.drawRoundRect(
                RectF(pad, pad, sizePx - pad, sizePx - pad),
                sizePx * 0.22f, sizePx * 0.22f, stroke
            )
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = this@OverlayRenderer.typeface
                textSize = sizePx * 0.26f
            }
            val cy = sizePx / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(label, sizePx / 2f, cy, textPaint)
        }
        return out
    }

    fun drawBadgeBitmap(uriString: String, front: Boolean, sizePx: Int = 360): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (front) {
            val src = loadBitmapFromUri(uriString, sizePx)
                ?: loadDrawableBitmap(R.drawable.img_mart_badge, sizePx, sizePx)
            if (src != null) {
                val clipPath = Path().apply {
                    addCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.46f, Path.Direction.CW)
                }
                canvas.save()
                canvas.clipPath(clipPath)
                val dst = fitCenterRect(src.width, src.height, sizePx.toFloat(), sizePx.toFloat())
                canvas.drawBitmap(src, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
            }
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.035f
                color = Color.parseColor("#FFB300")
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.46f, ring)
        } else {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E52D27")
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.46f, bg)
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.04f
                color = Color.WHITE
            }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx * 0.46f, ring)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                typeface = this@OverlayRenderer.typeface
                textSize = sizePx * 0.27f
            }
            val cy = sizePx / 2f - (txt.descent() + txt.ascent()) / 2f
            canvas.drawText("LIVE", sizePx / 2f, cy, txt)
        }
        return out
    }

    fun drawNamePlateBitmap(title: String, subtitle: String): Bitmap {
        return drawAnimatedNamePlateBitmap(
            title = title,
            subtitle = subtitle,
            animElapsedSec = com.mart.live.model.NamePlateAnimTiming.IN_SEC + 0.5f
        )
    }

    /**
     * Broadcast-grade animated lower-third matching the attached two-tier reference design.
     * Uses zero-allocation double-buffered 720x152 bitmaps for silky smooth 30 FPS rendering.
     *
     * Timeline:
     *   0.00..0.55s (IN):  Red stripe shoots vertically -> white card & bold title wipe/slide ->
     *                      coral-crimson bar & subtitle wipe/settle -> subtle diagonal sheen sweep
     *   0.55..4.05s (HOLD): Crisp 3.5-second on-air hold
     *   4.05..4.55s (OUT): Bottom coral bar retracts -> white card retracts -> stripe shrinks out
     */
    fun drawAnimatedNamePlateBitmap(
        title: String,
        subtitle: String,
        animElapsedSec: Float,
        holdSec: Float = com.mart.live.model.NamePlateAnimTiming.HOLD_SEC
    ): Bitmap {
        val out: Bitmap
        val canvas: Canvas
        if (useNpBufferA) {
            out = npBufferA
            canvas = npCanvasA
        } else {
            out = npBufferB
            canvas = npCanvasB
        }
        useNpBufferA = !useNpBufferA
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val tInEnd = com.mart.live.model.NamePlateAnimTiming.IN_SEC
        val clampedHold = holdSec.coerceIn(1.5f, 10.0f)
        val tOutStart = tInEnd + clampedHold
        val tTotal = tOutStart + com.mart.live.model.NamePlateAnimTiming.OUT_SEC
        val t = animElapsedSec.coerceIn(0f, tTotal)
        if (t >= tTotal) return out

        val safeTitle = title.ifBlank { "Presenter" }
        val safeSubtitle = subtitle.ifBlank { "MART Live News" }

        val w = npWidth.toFloat()
        val stripeW = 14f
        val topH = 74f
        val botTop = topH - 2f
        val botH = 66f
        val topY = 8f
        val botY = topY + botTop

        // Auto-fit font size cleanly for long Bangla/English strings
        npTitlePaint.textSize = 42f
        val maxTitleW = w - stripeW - 96f
        while (npTitlePaint.measureText(safeTitle) > maxTitleW && npTitlePaint.textSize > 24f) {
            npTitlePaint.textSize -= 2f
        }
        npSubPaint.textSize = 31f
        val maxSubW = w - 84f
        while (npSubPaint.measureText(safeSubtitle) > maxSubW && npSubPaint.textSize > 20f) {
            npSubPaint.textSize -= 2f
        }

        val titleTextW = npTitlePaint.measureText(safeTitle)
        val subTextW = npSubPaint.measureText(safeSubtitle)
        val whiteRight = (stripeW + 32f + titleTextW + 52f).coerceIn(280f, w - 36f)
        val redRight = maxOf(whiteRight + 32f, 44f + subTextW + 54f).coerceIn(330f, w - 8f)

        // Compute normalized animation factors (0 = hidden, 1 = fully visible)
        val stripeP: Float
        val whiteP: Float
        val redP: Float
        val titleAlphaP: Float
        val subAlphaP: Float
        val titleShiftX: Float
        val subShiftX: Float
        val sheenP: Float // -1 = inactive, 0..1 = sweep across

        if (t < tInEnd) {
            stripeP = easeOutCubic((t / 0.18f).coerceIn(0f, 1f))
            whiteP = easeOutQuart(((t - 0.08f) / 0.34f).coerceIn(0f, 1f))
            redP = easeOutQuart(((t - 0.20f) / 0.35f).coerceIn(0f, 1f))
            titleAlphaP = easeOutCubic(((t - 0.16f) / 0.26f).coerceIn(0f, 1f))
            subAlphaP = easeOutCubic(((t - 0.28f) / 0.26f).coerceIn(0f, 1f))
            titleShiftX = (1f - whiteP) * -28f
            subShiftX = (1f - redP) * -32f
            sheenP = -1f
        } else if (t < tOutStart) {
            stripeP = 1f
            whiteP = 1f
            redP = 1f
            titleAlphaP = 1f
            subAlphaP = 1f
            titleShiftX = 0f
            subShiftX = 0f
            // Subtle glossy sheen glides across once right after settling in (0.55..0.95s)
            sheenP = if (t < tInEnd + 0.42f) (t - tInEnd) / 0.42f else -1f
        } else {
            val o = t - tOutStart
            redP = 1f - easeInCubic((o / 0.24f).coerceIn(0f, 1f))
            whiteP = 1f - easeInCubic(((o - 0.10f) / 0.26f).coerceIn(0f, 1f))
            stripeP = 1f - easeInCubic(((o - 0.28f) / 0.22f).coerceIn(0f, 1f))
            titleAlphaP = whiteP
            subAlphaP = redP
            titleShiftX = (1f - whiteP) * -24f
            subShiftX = (1f - redP) * -28f
            sheenP = -1f
        }

        // 1. Bottom coral-crimson bar (wipe left -> right + subtle vertical settle)
        if (redP > 0.01f) {
            val curRedRight = (redRight * redP).coerceAtLeast(16f)
            val settleY = if (t < tInEnd) (1f - redP) * 10f else 0f
            canvas.save()
            canvas.clipRect(0f, botY - 2f, curRedRight + 4f, botY + botH + 8f)
            npShadowPaint.alpha = (55 * redP).toInt()
            canvas.drawRoundRect(
                RectF(2f, botY + settleY + 3f, redRight + 2f, botY + settleY + botH + 3f),
                16f, 16f, npShadowPaint
            )
            npRedBarPaint.alpha = (255 * redP.coerceAtLeast(0.3f).coerceAtMost(1f)).toInt()
            canvas.drawRoundRect(
                RectF(0f, botY + settleY, redRight, botY + settleY + botH),
                16f, 16f, npRedBarPaint
            )
            npSubPaint.alpha = (255 * subAlphaP).toInt()
            val subBase = botY + settleY + (botH / 2f) - (npSubPaint.descent() + npSubPaint.ascent()) / 2f
            canvas.drawText(safeSubtitle, stripeW + 30f + subShiftX, subBase, npSubPaint)
            canvas.restore()
        }

        // 2. Top white card (flat left edge, rounded right corners, wipe reveal)
        if (whiteP > 0.01f) {
            val curWhiteRight = (whiteRight * whiteP).coerceAtLeast(stripeW)
            canvas.save()
            canvas.clipRect(0f, topY - 2f, curWhiteRight + 2f, topY + topH + 2f)
            val whitePath = Path().apply {
                val radii = floatArrayOf(0f, 0f, 18f, 18f, 18f, 18f, 0f, 0f)
                addRoundRect(RectF(0f, topY, whiteRight, topY + topH), radii, Path.Direction.CW)
            }
            npWhitePaint.alpha = 255
            canvas.drawPath(whitePath, npWhitePaint)
            npTitlePaint.alpha = (255 * titleAlphaP).toInt()
            val titleBase = topY + (topH / 2f) - (npTitlePaint.descent() + npTitlePaint.ascent()) / 2f
            canvas.drawText(safeTitle, stripeW + 30f + titleShiftX, titleBase, npTitlePaint)
            canvas.restore()
        }

        // 3. Glossy light sheen sweep once settled IN
        if (sheenP in 0f..1f) {
            val sheenX = -100f + (redRight + 200f) * sheenP
            npSheenPaint.shader = LinearGradient(
                sheenX - 65f, topY,
                sheenX + 65f, botY + botH,
                intArrayOf(Color.TRANSPARENT, Color.argb(95, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.save()
            canvas.clipRect(stripeW, topY, whiteRight, topY + topH)
            canvas.drawRect(stripeW, topY, whiteRight, topY + topH, npSheenPaint)
            canvas.restore()
            canvas.save()
            canvas.clipRect(0f, botY, redRight, botY + botH)
            canvas.drawRect(0f, botY, redRight, botY + botH, npSheenPaint)
            canvas.restore()
        }

        // 4. Vertical red accent stripe shoots from center -> full height (and shrinks out last)
        if (stripeP > 0.01f) {
            val centerY = topY + topH / 2f
            val halfH = (topH / 2f) * stripeP
            npStripePaint.alpha = (255 * stripeP.coerceAtLeast(0.4f).coerceAtMost(1f)).toInt()
            canvas.drawRect(0f, centerY - halfH, stripeW, centerY + halfH, npStripePaint)
        }

        return out
    }

    private fun easeOutCubic(x: Float): Float = 1f - (1f - x) * (1f - x) * (1f - x)
    private fun easeOutQuart(x: Float): Float {
        val inv = 1f - x
        return 1f - inv * inv * inv * inv
    }
    private fun easeInCubic(x: Float): Float = x * x * x

    /**
     * Exact replica of the attached Rover Bulletin HTML bottom bar (1920x1080 scaled to 1280x720):
     * - Top row (white strip, center y = 985/1080*720 = 656.7): black bold Kalpurush 50px -> 33.3px
     * - Bottom row (black strip, center y = 1055/1080*720 = 703.3): white normal Kalpurush 40px -> 26.7px
     * - Right timer/date box (#D32F2F, center x = 1797/1920*1280 = 1198, y = 983/1080*720 = 655.3):
     *   timer bold 35px -> 23.3px | date bold 38px -> 25.3px, white with rgba(0,0,0,0.8) shadow
     *
     * Bitmap covers virtual y = 632..720 (height = 88px).
     */
    fun drawBulletinTickerBar(
        title1: String,
        title2: String,
        textX1: Float,
        textX2: Float,
        timerCycle: com.mart.live.model.TimerCycleState,
        bulletinLabel: String = "BULLETIN",
        drawBoxes: Boolean = true,
        drawTimer: Boolean = true,
        headline1Scale: Float = 1f,
        headline2Scale: Float = 1f
    ): Bitmap {
        val out: Bitmap
        val canvas: Canvas
        if (useBufferA) {
            out = tickerBufferA
            canvas = tickerCanvasA
        } else {
            out = tickerBufferB
            canvas = tickerCanvasB
        }
        useBufferA = !useBufferA

        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val w = tickerWidth.toFloat()
        val h = tickerHeight.toFloat()
        val whiteStripBottom = (1026f * scale720) - tickerBarTopY
        val topCenterY = (985f * scale720) - tickerBarTopY
        val botCenterY = (1055f * scale720) - tickerBarTopY

        if (drawBoxes) {
            canvas.drawRect(0f, 0f, w, whiteStripBottom, whiteBgPaint)
            canvas.drawRect(0f, whiteStripBottom, w, h, blackBgPaint)
            canvas.drawRect(0f, 0f, w, 3f, redPaint)
        }

        val leftBoxRight = if (drawBoxes) 142f else 0f
        val rightBoxLeft = if (drawBoxes) 1114f else w

        title1Paint.textSize = baseTitle1Size * headline1Scale.coerceIn(0.7f, 1.4f)
        title2Paint.textSize = baseTitle2Size * headline2Scale.coerceIn(0.7f, 1.4f)

        canvas.save()
        canvas.clipRect(leftBoxRight, 0f, rightBoxLeft, h)

        val safe1 = title1.ifBlank { "Latest news update live on MART Live..." }
        val safe2 = title2.ifBlank { "Stay tuned for more updates in our next bulletin..." }
        val topBase = topCenterY - (title1Paint.descent() + title1Paint.ascent()) / 2f
        val botBase = botCenterY - (title2Paint.descent() + title2Paint.ascent()) / 2f

        canvas.drawText(safe1, textX1, topBase, title1Paint)
        canvas.drawText(safe2, textX2, botBase, title2Paint)
        canvas.restore()

        if (drawBoxes) {
            canvas.drawPath(leftBadgePath, redPaint)
            val labelBase = (h / 2f) - (labelPaint.descent() + labelPaint.ascent()) / 2f
            canvas.drawText(bulletinLabel.ifBlank { "BULLETIN" }, (leftBoxRight - 2f) / 2f, labelBase, labelPaint)
            canvas.drawRect(rightBoxLeft, 0f, w, h, redPaint)
        }

        if (drawTimer) {
            canvas.save()
            canvas.clipRect(if (drawBoxes) rightBoxLeft else 0f, 0f, w, h)
            val timerX = (1797f * scale720) + (timerCycle.translateXPx1080 * scale720)
            val timerY = (983f * scale720) - tickerBarTopY
            val a = timerCycle.alpha.coerceIn(0f, 1f)
            timerPaint.textSize = (if (timerCycle.isTimerPhase) 35f else 38f) * scale720
            timerPaint.alpha = (a * 255).toInt()
            timerPaint.setShadowLayer(
                10f * scale720,
                2f * scale720,
                2f * scale720,
                Color.argb((204 * a).toInt(), 0, 0, 0)
            )
            val timerBase = timerY - (timerPaint.descent() + timerPaint.ascent()) / 2f
            canvas.drawText(timerCycle.displayText, timerX, timerBase, timerPaint)
            canvas.restore()
        }

        return out
    }

    /**
     * Draws ONLY the timer/date text in a compact right-side bitmap so it can be layered
     * directly ON TOP of Firestore Layer 3 PNG (exact Rover Bulletin HTML z-order).
     */
    fun drawTimerOverlayOnly(timerCycle: com.mart.live.model.TimerCycleState): Bitmap {
        val out: Bitmap
        val canvas: Canvas
        if (useTimerBufferA) {
            out = timerBufferA
            canvas = timerCanvasA
        } else {
            out = timerBufferB
            canvas = timerCanvasB
        }
        useTimerBufferA = !useTimerBufferA
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val localCenterX = (timerBoxWidth / 2f) + (timerCycle.translateXPx1080 * scale720)
        val localCenterY = (983f * scale720) - tickerBarTopY
        val a = timerCycle.alpha.coerceIn(0f, 1f)
        timerPaint.textSize = (if (timerCycle.isTimerPhase) 35f else 38f) * scale720
        timerPaint.alpha = (a * 255).toInt()
        timerPaint.setShadowLayer(
            10f * scale720,
            2f * scale720,
            2f * scale720,
            Color.argb((204 * a).toInt(), 0, 0, 0)
        )
        val timerBase = localCenterY - (timerPaint.descent() + timerPaint.ascent()) / 2f
        canvas.drawText(timerCycle.displayText, localCenterX, timerBase, timerPaint)
        return out
    }

    fun measureHeadlineWidth(text: String, isTopRow: Boolean, fontScale: Float = 1f): Float {
        val clamped = fontScale.coerceIn(0.7f, 1.4f)
        if (isTopRow) {
            if (text == lastMeasuredTitle1 && clamped == lastMeasuredScale1) return lastMeasuredWidth1
            lastMeasuredTitle1 = text
            lastMeasuredScale1 = clamped
            title1Paint.textSize = baseTitle1Size * clamped
            lastMeasuredWidth1 = title1Paint.measureText(text).coerceAtLeast(300f)
            return lastMeasuredWidth1
        }
        if (text == lastMeasuredTitle2 && clamped == lastMeasuredScale2) return lastMeasuredWidth2
        lastMeasuredTitle2 = text
        lastMeasuredScale2 = clamped
        title2Paint.textSize = baseTitle2Size * clamped
        lastMeasuredWidth2 = title2Paint.measureText(text).coerceAtLeast(300f)
        return lastMeasuredWidth2
    }

    fun drawTickerBitmap(text: String, offsetPx: Float): Bitmap {
        return drawBulletinTickerBar(
            title1 = text,
            title2 = "",
            textX1 = 160f - offsetPx,
            textX2 = 160f - offsetPx,
            timerCycle = com.mart.live.model.TimerCycleState()
        )
    }

    fun drawBulletinLayerBitmap(
        layer: ChromaLayerConfig,
        headline: String
    ): Bitmap? {
        if (!layer.enabled) return null
        val w = VirtualCanvas.WIDTH.toInt()
        val h = VirtualCanvas.HEIGHT.toInt()

        val raw: Bitmap = when {
            layer.imageUri.isNotBlank() -> loadBitmapFromUri(layer.imageUri, 1280)
            layer.id == 1 -> loadDrawableBitmap(R.drawable.img_studio_bg, w, h)
            layer.id == 3 -> loadDrawableBitmap(R.drawable.img_bulletin_frame, w, h)
            else -> null
        } ?: return null

        val scaled = if (raw.width == w && raw.height == h) {
            raw.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            Bitmap.createScaledBitmap(raw, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        }

        if (layer.similarity > 0.01f) {
            applyChromaKeyInPlace(scaled, layer.keyColorHex, layer.similarity, layer.smoothness)
        }

        if (layer.id == 3 && headline.isNotBlank()) {
            val canvas = Canvas(scaled)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E52D27")
            }
            val bounds = Rect()
            val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = this@OverlayRenderer.typeface
                textSize = 36f
            }
            txtPaint.getTextBounds(headline, 0, headline.length, bounds)
            val pillW = bounds.width() + 72f
            canvas.drawRoundRect(RectF(40f, 34f, 40f + pillW, 96f), 12f, 12f, paint)
            canvas.drawText(headline, 76f, 77f, txtPaint)
        }
        return scaled
    }

    fun applyChromaKeyInPlace(
        bitmap: Bitmap,
        keyHex: String,
        similarity: Float,
        smoothness: Float
    ) {
        val keyColor = try {
            Color.parseColor(keyHex)
        } catch (_: Throwable) {
            Color.GREEN
        }
        val kr = Color.red(keyColor)
        val kg = Color.green(keyColor)
        val kb = Color.blue(keyColor)
        val maxDist = 441.67f
        val threshold = similarity.coerceIn(0f, 1f) * maxDist
        val smooth = smoothness.coerceIn(0.01f, 0.5f) * maxDist
        val thresholdSq = (threshold * threshold).toInt()
        val outer = threshold + smooth
        val outerSq = (outer * outer).toInt()
        val invRangeSq = if (outerSq > thresholdSq) 1f / (outerSq - thresholdSq).toFloat() else 1f

        val width = bitmap.width
        val height = bitmap.height
        val size = width * height
        val pixels = chromaPixelBuffer?.takeIf { it.size >= size }
            ?: IntArray(size).also { chromaPixelBuffer = it }
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Integer squared-distance loop — avoids ~921k sqrt() calls per frame
        for (i in 0 until size) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a == 0) continue
            val dr = ((c ushr 16) and 0xFF) - kr
            val dg = ((c ushr 8) and 0xFF) - kg
            val db = (c and 0xFF) - kb
            val distSq = dr * dr + dg * dg + db * db
            if (distSq <= thresholdSq) {
                pixels[i] = c and 0x00FFFFFF
            } else if (distSq < outerSq) {
                val factor = (distSq - thresholdSq) * invRangeSq
                val newA = (a * factor).toInt().coerceIn(0, 255)
                pixels[i] = (newA shl 24) or (c and 0x00FFFFFF)
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }

    private fun fitCenterRect(srcW: Int, srcH: Int, dstW: Float, dstH: Float): RectF {
        if (srcW <= 0 || srcH <= 0) return RectF(0f, 0f, dstW, dstH)
        val scale = minOf(dstW / srcW, dstH / srcH)
        val w = srcW * scale
        val h = srcH * scale
        val left = (dstW - w) / 2f
        val top = (dstH - h) / 2f
        return RectF(left, top, left + w, top + h)
    }
}
