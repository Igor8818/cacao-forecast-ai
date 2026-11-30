package com.cacaoforecast.ai.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import kotlin.math.max

object BitmapExifLoader {

    private val cacheLock = Any()
    private var cachedKey: String? = null
    private var cachedBitmap: Bitmap? = null

    /**
     * Carrega e orienta um bitmap compartilhado com cache de 1 entrada e lock único por foto,
     * evitando decodificação duplicada quando tela de revisão e motor de IA solicitam o mesmo URI.
     */
    fun loadSharedOrientedBitmap(
        context: Context,
        uri: Uri,
        maxDim: Int = DetectionConfig.IMAGE_MAX_DECODE_DIM
    ): Bitmap? {
        val key = "${uri}|${maxDim}"
        synchronized(cacheLock) {
            val existing = cachedBitmap
            if (cachedKey == key && existing != null && !existing.isRecycled) {
                return existing
            }
            val loaded = loadOrientedBitmap(context, uri, maxDim) ?: return null
            cachedKey = key
            cachedBitmap = loaded
            return loaded
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            cachedKey = null
            cachedBitmap = null
        }
    }

    fun loadOrientedBitmap(context: Context, uri: Uri, maxDim: Int = DetectionConfig.IMAGE_MAX_DECODE_DIM): Bitmap? {
        return runCatching {
            val bytes = openStream(context, uri)?.use { it.readBytes() } ?: return null
            val orientation = runCatching {
                ByteArrayInputStream(bytes).use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            var sampleSize = 1
            val maxOrig = max(bounds.outWidth, bounds.outHeight)
            if (maxOrig > maxDim) {
                while ((maxOrig / sampleSize) > maxDim * 2) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return raw
            }

            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated !== raw) raw.recycle()
            rotated
        }.getOrNull()
    }

    private fun openStream(context: Context, uri: Uri): InputStream? {
        return if (uri.scheme == "file" && uri.path != null) {
            File(uri.path!!).inputStream()
        } else {
            context.contentResolver.openInputStream(uri)
        }
    }
}
