package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object MediaUtils {

    private const val MAX_IMAGE_DATA_CHARS = 350_000
    private const val CHUNK_RAW_BYTES = 420 * 1024 // ~560KB Base64 <= 750KB Firestore rule cap
    const val MAX_CHUNK_COUNT = 16 // ~6.7MB max direct Firestore clip upload

    fun isSafeMediaUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("data:image/", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true)
    }

    suspend fun compressUriToBase64DataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720
    ): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val scale = min(1f, maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat())
            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            var quality = 82
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                encoded = "data:image/jpeg;base64,$b64"
                quality -= 12
            } while (encoded.length > MAX_IMAGE_DATA_CHARS && quality >= 25)

            bitmap.recycle()
            if (encoded.length <= MAX_IMAGE_DATA_CHARS) encoded else null
        } catch (_: Exception) {
            null
        }
    }

    data class LocalVideoInspectResult(
        val durationSeconds: Long,
        val extractedThumbnailDataUri: String?,
        val byteSize: Long
    )

    suspend fun inspectLocalVideo(
        context: Context,
        uri: Uri
    ): LocalVideoInspectResult = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
            val thumb = frame?.let { bmp ->
                val scale = min(1f, 640f / max(bmp.width, bmp.height).toFloat())
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        bmp,
                        (bmp.width * scale).toInt().coerceAtLeast(1),
                        (bmp.height * scale).toInt().coerceAtLeast(1),
                        true
                    ).also { if (it !== bmp) bmp.recycle() }
                } else bmp
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                scaled.recycle()
                "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
            val size = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use {
                it.length
            } ?: 0L
            LocalVideoInspectResult(
                durationSeconds = (durationMs / 1000L).coerceAtLeast(1L),
                extractedThumbnailDataUri = thumb,
                byteSize = size
            )
        } catch (_: Exception) {
            LocalVideoInspectResult(durationSeconds = 0L, extractedThumbnailDataUri = null, byteSize = 0L)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun copyVideoToLocalCache(
        context: Context,
        sourceUri: Uri,
        videoId: String
    ): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "chillhub_media").apply { mkdirs() }
            val dest = File(dir, "$videoId.mp4")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest
        } catch (_: Exception) {
            null
        }
    }

    suspend fun readFileAsBase64Chunks(file: File): List<String> = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() == 0L) return@withContext emptyList()
        if (file.length() > CHUNK_RAW_BYTES.toLong() * MAX_CHUNK_COUNT) {
            return@withContext emptyList()
        }
        val chunks = mutableListOf<String>()
        val buffer = ByteArray(CHUNK_RAW_BYTES)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                val slice = if (read == buffer.size) buffer else buffer.copyOf(read)
                chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
            }
        }
        chunks
    }

    suspend fun writeBase64ChunksToCache(
        context: Context,
        videoId: String,
        chunks: List<String>
    ): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "chillhub_stream").apply { mkdirs() }
            val outFile = File(dir, "$videoId.mp4")
            outFile.outputStream().use { output ->
                for (chunk in chunks) {
                    val bytes = Base64.decode(chunk, Base64.DEFAULT)
                    output.write(bytes)
                }
            }
            outFile
        } catch (_: Exception) {
            null
        }
    }

    fun formatCount(count: Long): String {
        return when {
            count >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", count / 1_000_000_000.0)
            count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }

    fun formatDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hrs = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hrs > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    fun formatWatchTime(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m ${safe % 60L}s"
            else -> "${safe}s"
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        val diffSec = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Just now"
            diffSec < 3600L -> "${diffSec / 60L}m ago"
            diffSec < 86400L -> "${diffSec / 3600L}h ago"
            diffSec < 2_592_000L -> "${diffSec / 86400L}d ago"
            diffSec < 31_536_000L -> "${diffSec / 2_592_000L}mo ago"
            else -> "${diffSec / 31_536_000L}y ago"
        }
    }
}
