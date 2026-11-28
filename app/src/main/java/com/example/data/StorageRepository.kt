package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses selected room photos into compact JPEG `data:image/jpeg;base64,...` strings stored
 * directly inside the Firestore room document so photo uploads work on the free Firebase Spark
 * plan without requiring Firebase Storage or Blaze billing.
 */
class StorageRepository(private val context: Context) : PhotoStorageDataSource {

    companion object {
        const val MAX_TOTAL_FIRESTORE_IMAGE_CHARS = 800_000
    }

    override suspend fun uploadRoomPhotos(
        ownerId: String,
        roomId: String,
        imageUris: List<Uri>,
        onProgress: (Float) -> Unit
    ): Result<List<String>> {
        if (imageUris.isEmpty()) return Result.success(emptyList())
        return try {
            val encodedImages = mutableListOf<String>()
            val total = imageUris.size.coerceAtMost(10)

            // Keep total document size comfortably below Firestore's 1 MiB limit even with 10 photos.
            val (maxDimension, targetJpegBytes) = when {
                total <= 3 -> 760 to 110_000
                total <= 6 -> 640 to 72_000
                else -> 520 to 50_000
            }

            for (index in 0 until total) {
                onProgress(((index + 0.15f) / total.toFloat()).coerceIn(0f, 1f))
                val uri = imageUris[index]
                val jpegBytes = compressImageUri(uri, maxDimension, targetJpegBytes)
                    ?: throw IllegalStateException("Could not read selected image #${index + 1}")

                val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
                encodedImages.add("data:image/jpeg;base64,$base64")
                onProgress(((index + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }

            Result.success(encodedImages)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StorageRepository", "Photo compression failed", e)
            Result.failure(e)
        }
    }

    private suspend fun compressImageUri(
        uri: Uri,
        maxDimension: Int,
        targetMaxBytes: Int
    ): ByteArray? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDimension * 2 ||
            boundsOpts.outHeight / sampleSize > maxDimension * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val oriented = applyExifRotationIfNeeded(uri, decoded)
        val scaled = scaleDownIfNeeded(oriented, maxDimension)

        val out = ByteArrayOutputStream()
        try {
            val qualities = intArrayOf(78, 66, 54, 42, 32)
            for (quality in qualities) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (out.size() <= targetMaxBytes) break
            }
            out.toByteArray()
        } finally {
            if (scaled !== oriented && !scaled.isRecycled) scaled.recycle()
            if (oriented !== decoded && !oriented.isRecycled) oriented.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private fun applyExifRotationIfNeeded(uri: Uri, source: Bitmap): Bitmap {
        val orientation = try {
            context.applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return source

        return try {
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } catch (_: Exception) {
            source
        }
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxDimension: Int): Bitmap {
        val largestSide = max(source.width, source.height)
        if (largestSide <= maxDimension || largestSide <= 0) return source
        val ratio = maxDimension.toFloat() / largestSide.toFloat()
        val targetW = (source.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } catch (_: Exception) {
            source
        }
    }
}
