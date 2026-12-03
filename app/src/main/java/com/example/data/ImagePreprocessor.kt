package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.roundToInt

data class PreparedRgbImage(
    val previewBitmap: Bitmap,
    val rgbBytes: ByteArray,
    val width: Int,
    val height: Int
)

object ImagePreprocessor {

    private const val MAX_DIMENSION = 768

    fun createCameraPhotoUri(context: Context): Uri {
        val photosDir = File(context.cacheDir, "photos").apply { mkdirs() }
        val photoFile = File(photosDir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun prepareFromUri(context: Context, uri: Uri): PreparedRgbImage =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver

            // 1. Read image bounds without loading full pixels into memory
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri)
                ?: throw IOException("Could not open selected image.")
            boundsStream.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
                throw IOException("Selected file is not a valid image.")
            }

            // 2. Compute power-of-two subsampling factor for large camera photos
            val longestRaw = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (longestRaw / (sampleSize * 2) >= MAX_DIMENSION) {
                sampleSize *= 2
            }

            // 3. Decode software ARGB_8888 bitmap
            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: throw IOException("Failed to decode image.")

            // 4. Read EXIF orientation and transform upright
            val exifOrientation = try {
                resolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_NORMAL
            }

            val oriented = applyExifTransform(decoded, exifOrientation)
            if (oriented !== decoded) {
                decoded.recycle()
            }

            // 5. Scale down precisely if still larger than MAX_DIMENSION
            val scaled = scaleDownIfNeeded(oriented, MAX_DIMENSION)
            if (scaled !== oriented) {
                oriented.recycle()
            }

            // Ensure ARGB_8888 software bitmap for pixel extraction
            val argbBitmap = if (scaled.config != Bitmap.Config.ARGB_8888) {
                scaled.copy(Bitmap.Config.ARGB_8888, false).also { scaled.recycle() }
            } else {
                scaled
            }

            // 6. Pack tightly into 3-channel RGB byte array (SRGB: R, G, B per pixel)
            val width = argbBitmap.width
            val height = argbBitmap.height
            val pixels = IntArray(width * height)
            argbBitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            val rgbBytes = ByteArray(width * height * 3)
            var outIdx = 0
            for (pixel in pixels) {
                rgbBytes[outIdx++] = ((pixel shr 16) and 0xFF).toByte()
                rgbBytes[outIdx++] = ((pixel shr 8) and 0xFF).toByte()
                rgbBytes[outIdx++] = (pixel and 0xFF).toByte()
            }

            PreparedRgbImage(
                previewBitmap = argbBitmap,
                rgbBytes = rgbBytes,
                width = width,
                height = height
            )
        }

    private fun applyExifTransform(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxSide.toFloat()
        val targetW = max(1, (bitmap.width * scale).roundToInt())
        val targetH = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
