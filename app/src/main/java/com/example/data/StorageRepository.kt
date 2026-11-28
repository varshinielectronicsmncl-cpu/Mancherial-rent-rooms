package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class StorageRepository(private val context: Context) : PhotoStorageDataSource {

    override suspend fun uploadRoomPhotos(
        ownerId: String,
        roomId: String,
        imageUris: List<Uri>,
        onProgress: (Float) -> Unit
    ): Result<List<String>> {
        if (imageUris.isEmpty()) return Result.success(emptyList())
        return try {
            val storage = Firebase.storage
            val uploadedUrls = mutableListOf<String>()
            val total = imageUris.size.coerceAtMost(10)

            for (index in 0 until total) {
                val uri = imageUris[index]
                val bytes = compressImageUri(uri)
                    ?: throw IllegalStateException("Could not read selected image #${index + 1}")

                val fileName = "${index}_${UUID.randomUUID().toString().take(8)}.jpg"
                val ref = storage.reference
                    .child("rooms")
                    .child(ownerId)
                    .child(roomId)
                    .child(fileName)

                val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                    .setContentType("image/jpeg")
                    .build()
                val uploadTask = ref.putBytes(bytes, metadata)
                uploadTask.addOnProgressListener { taskSnapshot ->
                    val singleProgress = if (taskSnapshot.totalByteCount > 0) {
                        taskSnapshot.bytesTransferred.toFloat() / taskSnapshot.totalByteCount.toFloat()
                    } else 0.5f
                    onProgress(((index + singleProgress) / total.toFloat()).coerceIn(0f, 1f))
                }.await()

                val downloadUrl = ref.downloadUrl.await().toString()
                uploadedUrls.add(downloadUrl)
                onProgress(((index + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }

            Result.success(uploadedUrls)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("StorageRepository", "Photo upload failed", e)
            Result.failure(e)
        }
    }

    private suspend fun compressImageUri(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        val resolver = context.applicationContext.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        val maxDim = 1280
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        bitmap.recycle()
        out.toByteArray()
    }
}
