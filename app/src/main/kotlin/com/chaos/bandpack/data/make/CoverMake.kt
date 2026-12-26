package com.chaos.bandpack.data.make

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.chaos.bandpack.data.pack.PreviewFactory
import kotlin.math.roundToInt

/**
 * 表盘封面：用户自选图片 -> 336x480 的预览块。
 *
 * 手环表盘列表里的封面就是容器内的预览块，和默认的标题卡片走同一套格式：
 * 居中裁切铺满、贴屏圆角外透明、256 色量化 + 小米 RLE。这里只负责读图和命名，
 * 编码与自校验在 [PreviewFactory.customCover]。
 */
object CoverMake {
    /** 解码时把最长边压到 1440 像素以内，省内存，也够 336x480 封面用 */
    private const val MAX_SIDE = 1440

    class Result(val blob: ByteArray, val thumb: ImageBitmap, val name: String)

    fun load(ctx: Context, uri: Uri): Result {
        val name = queryName(ctx, uri)
        val bmp = try {
            decode(ctx, uri)
        } catch (e: Exception) {
            throw IllegalArgumentException("这张图片用不了：${e.message ?: "格式不支持"}")
        }
        try {
            val cover = PreviewFactory.customCover(bmp)
            return Result(cover.blob, cover.preview.asImageBitmap(), name)
        } finally {
            bmp.recycle()
        }
    }

    private fun queryName(ctx: Context, uri: Uri): String =
        runCatching {
            ctx.contentResolver.query(
                uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null,
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "自定义封面"

    private fun decode(ctx: Context, uri: Uri): Bitmap {
        val cr = ctx.contentResolver
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder 会按 EXIF 摆正相机照片，透明 PNG 也保留 alpha
            val src = ImageDecoder.createSource(cr, uri)
            return ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                if (w <= 0 || h <= 0) throw IllegalArgumentException("不是图片")
                val longest = maxOf(w, h)
                if (longest > MAX_SIDE) {
                    val s = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize(maxOf(1, (w * s).roundToInt()), maxOf(1, (h * s).roundToInt()))
                }
            }
        }
        // Android 8.x 没有 ImageDecoder，按最长边采样后交给 BitmapFactory
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalArgumentException("不是图片")
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > MAX_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IllegalArgumentException("读不到图片内容")
    }
}
