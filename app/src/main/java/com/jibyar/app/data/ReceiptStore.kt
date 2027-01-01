package com.jibyar.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * ذخیره‌سازی محلی عکس رسید (نسخه‌ی 1.4.0):
 * عکس انتخاب‌شده از گالری با GetContent/PickVisualMedia خوانده می‌شود (بدون هیچ
 * مجوز ذخیره‌سازی)، کوچک و JPEG فشرده می‌شود و داخل پوشه‌ی خصوصی برنامه
 * (`filesDir/receipts/`) کپی می‌شود. مسیر ذخیره‌شده در دیتابیس نسبی است
 * (مثل «receipts/receipt_xxx.jpg»).
 */
object ReceiptStore {

    const val DIR_NAME = "receipts"
    private const val MAX_DIMENSION = 1600
    private const val JPEG_QUALITY = 82

    private fun receiptsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun fileFor(context: Context, path: String): File = File(context.filesDir, path)

    fun exists(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            fileFor(context, path).exists()
        } catch (e: Exception) {
            false
        }
    }

    /** کپی و فشرده‌سازی عکس انتخابی در پوشه‌ی خصوصی برنامه؛ مسیر نسبی یا null برمی‌گرداند. */
    fun saveFromUri(context: Context, uri: Uri): String? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            if (maxSide <= 0) return null
            var sample = 1
            while (maxSide / sample > MAX_DIMENSION) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val bitmap = if (max(decoded.width, decoded.height) > MAX_DIMENSION) {
                val scale = MAX_DIMENSION.toFloat() / max(decoded.width, decoded.height)
                val w = (decoded.width * scale).toInt().coerceAtLeast(1)
                val h = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else decoded

            val relPath = "$DIR_NAME/receipt_${UUID.randomUUID()}.jpg"
            val target = File(context.filesDir, relPath)
            target.parentFile?.let { if (!it.exists()) it.mkdirs() }
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            relPath
        } catch (e: Exception) {
            null
        }
    }

    /** حذف امن فایل عکس رسید */
    fun delete(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        try {
            fileFor(context, path).delete()
        } catch (e: Exception) {
            // نادیده گرفتن
        }
    }

    /** پاک‌کردن همه‌ی فایل‌های بی‌استفاده (اختیاری؛ در پشتیبان‌گیری/بازیابی) */
    fun cleanupOrphans(context: Context, usedPaths: Set<String>) {
        try {
            receiptsDir(context).listFiles()?.forEach { file ->
                val rel = "$DIR_NAME/${file.name}"
                if (rel !in usedPaths) file.delete()
            }
        } catch (e: Exception) {
            // نادیده گرفتن
        }
    }
}
