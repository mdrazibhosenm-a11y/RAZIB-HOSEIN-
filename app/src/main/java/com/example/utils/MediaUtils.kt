package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class PickedVideoInfo(
    val previewBase64: String,
    val durationSec: Long,
    val isValidDuration: Boolean
)

object MediaUtils {

    suspend fun compressImageUriToDataUrl(context: Context, uri: Uri, maxDim: Int = 640): String? =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val original = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
                val out = ByteArrayOutputStream()
                var quality = 78
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 210_000 && quality > 30) {
                    out.reset()
                    quality -= 12
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                "data:image/jpeg;base64,$b64"
            } catch (_: Exception) {
                null
            }
        }

    suspend fun extractShortVideoInfo(context: Context, uri: Uri): PickedVideoInfo? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 6000L
                val durationSec = (durationMs / 1000L).coerceAtLeast(1L)
                val isValid = durationSec in 5L..10L
                val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                val dataUrl = if (frame != null) {
                    val scale = minOf(560f / frame.width, 560f / frame.height, 1f)
                    val scaled = Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * scale).toInt().coerceAtLeast(1),
                        (frame.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                } else {
                    ""
                }
                PickedVideoInfo(
                    previewBase64 = dataUrl,
                    durationSec = durationSec.coerceIn(5L, 10L),
                    isValidDuration = isValid
                )
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    fun decodeDataUrlToBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        return try {
            val raw = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
