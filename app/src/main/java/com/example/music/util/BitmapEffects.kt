package com.example.music.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.music.model.Track
import com.example.music.model.WidgetBgType
import com.example.music.model.WidgetCatalog
import com.example.music.model.WidgetConfig
import java.io.File
import kotlin.math.max
import kotlin.math.min

object BitmapEffects {

    fun loadTrackCover(context: Context, track: Track?, maxSize: Int = 256): Bitmap {
        if (track != null) {
            track.albumArtUri?.let { artStr ->
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(artStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.let { return centerCropSquare(it, maxSize) }
                    }
                }
            }
            runCatching {
                val mmr = MediaMetadataRetriever()
                mmr.setDataSource(context, Uri.parse(track.contentUri))
                val bytes = mmr.embeddedPicture
                mmr.release()
                if (bytes != null && bytes.isNotEmpty()) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return centerCropSquare(it, maxSize) }
                }
            }
        }
        val fallback = BitmapFactory.decodeResource(context.resources, R.drawable.img_bg_user_custom)
        return if (fallback != null) centerCropSquare(fallback, maxSize)
        else createGradientBitmap(maxSize, maxSize, 0xFF3E0A1D.toInt(), 0xFF0A2454.toInt())
    }

    fun tryReadDeviceWallpaper(
        context: Context,
        targetW: Int = 480,
        targetH: Int = 480,
        lockScreen: Boolean = false,
    ): Bitmap? {
        return runCatching {
            val wm = WallpaperManager.getInstance(context)
            val drawable: Drawable? = if (lockScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)?.use { pfd ->
                        BitmapDrawable(context.resources, BitmapFactory.decodeFileDescriptor(pfd.fileDescriptor))
                    }
                }.getOrNull() ?: wm.drawable
            } else {
                wm.drawable
            }
            val safe = drawable ?: return@runCatching null
            val bmp = if (safe is BitmapDrawable && safe.bitmap != null) {
                safe.bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                val w = safe.intrinsicWidth.takeIf { it > 0 } ?: targetW
                val h = safe.intrinsicHeight.takeIf { it > 0 } ?: targetH
                val ratio = min(targetW.toFloat() / w, targetH.toFloat() / h).coerceAtMost(1f)
                val outW = (w * ratio).toInt().coerceAtLeast(64)
                val outH = (h * ratio).toInt().coerceAtLeast(64)
                Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888).also { created ->
                    val canvas = Canvas(created)
                    safe.setBounds(0, 0, outW, outH)
                    safe.draw(canvas)
                }
            }
            centerCrop(bmp, targetW, targetH)
        }.getOrNull()
    }

    fun renderWidgetBackground(
        context: Context,
        config: WidgetConfig,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float,
    ): Bitmap {
        val base: Bitmap = when (config.bgType) {
            WidgetBgType.CURRENT_WALLPAPER -> tryReadDeviceWallpaper(context, widthPx, heightPx, lockScreen = false)
                ?: loadPresetBitmap(context, config.presetId, widthPx, heightPx)
            WidgetBgType.LOCK_WALLPAPER -> tryReadDeviceWallpaper(context, widthPx, heightPx, lockScreen = true)
                ?: loadPresetBitmap(context, config.presetId, widthPx, heightPx)
            WidgetBgType.CUSTOM_IMAGE -> loadCustomImageBitmap(config.customImagePath, widthPx, heightPx)
                ?: loadPresetBitmap(context, config.presetId, widthPx, heightPx)
            WidgetBgType.PRESET -> loadPresetBitmap(context, config.presetId, widthPx, heightPx)
            WidgetBgType.GRADIENT -> {
                val g = WidgetCatalog.gradientById(config.gradientId)
                createGradientBitmap(widthPx, heightPx, g.startColor.toInt(), g.endColor.toInt())
            }
            WidgetBgType.SOLID_COLOR -> createSolidBitmap(widthPx, heightPx, config.solidColorHex.toInt())
        }

        val blurred = if (config.blurAmount > 0.04f && config.bgType != WidgetBgType.SOLID_COLOR) {
            fastBlur(base, radius = (config.blurAmount * 14f).toInt().coerceIn(1, 14))
        } else base

        val result = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)

        val alpha = (config.overlayOpacity.coerceIn(0.05f, 0.92f) * 255f).toInt()
        val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(alpha, 8, 10, 18) }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, overlayPaint)

        if (config.borderEnabled) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (config.neonEnabled) 4f else 2f
                when {
                    config.rainbowEnabled -> shader = LinearGradient(
                        0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                        intArrayOf(0xFFFF3B7F.toInt(), 0xFFFEE440.toInt(), 0xFF2CE59B.toInt(), 0xFF4C8DFF.toInt(), 0xFF9B5CFF.toInt()),
                        null, Shader.TileMode.CLAMP,
                    )
                    config.neonEnabled -> color = (config.buttonColorHex.toInt() and 0x00FFFFFF) or 0xCC000000.toInt()
                    else -> color = Color.argb(65, 255, 255, 255)
                }
            }
            val inset = if (config.neonEnabled) 2f else 1f
            canvas.drawRoundRect(
                RectF(inset, inset, widthPx - inset, heightPx - inset),
                cornerRadiusPx, cornerRadiusPx, borderPaint,
            )
        }
        return result
    }

    fun renderBlurredCoverBackground(
        cover: Bitmap,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float = 0f,
    ): Bitmap {
        val cropped = centerCrop(cover, widthPx, heightPx)
        val blurred = fastBlur(cropped, radius = 14)
        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(blurred, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, paint)
        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                Color.argb(170, 10, 8, 16),
                Color.argb(205, 6, 10, 22),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, scrim)
        return out
    }

    fun roundCorners(source: Bitmap, cornerRadiusPx: Float): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, source.width.toFloat(), source.height.toFloat()), cornerRadiusPx, cornerRadiusPx, paint)
        return out
    }

    private fun loadPresetBitmap(context: Context, presetId: String, w: Int, h: Int): Bitmap {
        val preset = WidgetCatalog.presetById(presetId)
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        val bmp = BitmapFactory.decodeResource(context.resources, preset.drawableRes, opts)
        return if (bmp != null) centerCrop(bmp, w, h)
        else createGradientBitmap(w, h, 0xFF3E0A1D.toInt(), 0xFF0A2454.toInt())
    }

    private fun loadCustomImageBitmap(path: String?, w: Int, h: Int): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
            centerCrop(bmp, w, h)
        }.getOrNull()
    }

    fun centerCropSquare(src: Bitmap, size: Int): Bitmap = centerCrop(src, size, size)

    fun centerCrop(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val w = src.width.coerceAtLeast(1)
        val h = src.height.coerceAtLeast(1)
        val scale = max(targetW.toFloat() / w, targetH.toFloat() / h)
        val scaledW = (w * scale).toInt().coerceAtLeast(targetW)
        val scaledH = (h * scale).toInt().coerceAtLeast(targetH)
        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val x = ((scaledW - targetW) / 2).coerceAtLeast(0)
        val y = ((scaledH - targetH) / 2).coerceAtLeast(0)
        return Bitmap.createBitmap(scaled, x, y, targetW, targetH)
    }

    private fun createGradientBitmap(w: Int, h: Int, start: Int, end: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), start, end, Shader.TileMode.CLAMP)
        }
        Canvas(out).drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return out
    }

    private fun createSolidBitmap(w: Int, h: Int, color: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(out).drawColor(color)
        return out
    }

    fun fastBlur(source: Bitmap, radius: Int): Bitmap {
        if (radius <= 0) return source
        val targetW = source.width.coerceAtLeast(1)
        val targetH = source.height.coerceAtLeast(1)
        val downScale = (radius / 3f).coerceIn(2f, 6f)
        val smallW = (targetW / downScale).toInt().coerceAtLeast(16)
        val smallH = (targetH / downScale).toInt().coerceAtLeast(16)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val pixels = IntArray(smallW * smallH)
        val temp = IntArray(smallW * smallH)
        small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val r = (radius / 3).coerceIn(1, 5)
        boxBlurHorizontal(pixels, temp, smallW, smallH, r)
        boxBlurVertical(temp, pixels, smallW, smallH, r)
        val blurredSmall = Bitmap.createBitmap(smallW, smallH, Bitmap.Config.ARGB_8888)
        blurredSmall.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        return Bitmap.createScaledBitmap(blurredSmall, targetW, targetH, true)
    }

    private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val span = radius * 2 + 1
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                var a = 0; var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val px = src[row + (x + k).coerceIn(0, w - 1)]
                    a += (px ushr 24) and 0xFF; r += (px ushr 16) and 0xFF; g += (px ushr 8) and 0xFF; b += px and 0xFF
                }
                dst[row + x] = ((a / span) shl 24) or ((r / span) shl 16) or ((g / span) shl 8) or (b / span)
            }
        }
    }

    private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int) {
        val span = radius * 2 + 1
        for (x in 0 until w) {
            for (y in 0 until h) {
                var a = 0; var r = 0; var g = 0; var b = 0
                for (k in -radius..radius) {
                    val px = src[(y + k).coerceIn(0, h - 1) * w + x]
                    a += (px ushr 24) and 0xFF; r += (px ushr 16) and 0xFF; g += (px ushr 8) and 0xFF; b += px and 0xFF
                }
                dst[y * w + x] = ((a / span) shl 24) or ((r / span) shl 16) or ((g / span) shl 8) or (b / span)
            }
        }
    }
}
