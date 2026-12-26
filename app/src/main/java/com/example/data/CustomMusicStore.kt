package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_CUSTOM_MP3_BYTES = 50L * 1024L * 1024L // 50 MB safety cap

data class CustomMusicInfo(
    val file: File,
    val displayName: String,
)

/**
 * Copies a user-selected MP3 file (via Storage Access Framework, zero storage permissions required)
 * into app-private internal storage so playback works reliably offline across restarts.
 */
class CustomMusicStore(context: Context) {
    private val appContext = context.applicationContext
    private val musicFile = File(appContext.filesDir, "custom_bgm.mp3")
    private val tempFile = File(appContext.filesDir, "custom_bgm.mp3.tmp")
    private val lock = Any()

    fun getFileIfExists(): File? = synchronized(lock) {
        musicFile.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun importFromUri(uri: Uri): Result<CustomMusicInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val displayName = resolveDisplayName(uri) ?: "自訂音樂.mp3"
            val mimeType = resolver.getType(uri).orEmpty().lowercase()
            val lowerName = displayName.lowercase()

            val looksLikeMp3 = lowerName.endsWith(".mp3") ||
                mimeType == "audio/mpeg" ||
                mimeType == "audio/mp3" ||
                mimeType == "audio/x-mpeg" ||
                mimeType == "audio/mpeg3"

            if (!looksLikeMp3) {
                throw IllegalArgumentException("請選擇 .mp3 格式的音樂檔案")
            }

            synchronized(lock) {
                try {
                    val input = resolver.openInputStream(uri)
                        ?: throw IllegalStateException("無法讀取選取的檔案")
                    var totalBytes = 0L
                    input.use { src ->
                        tempFile.outputStream().use { dst ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = src.read(buf)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > MAX_CUSTOM_MP3_BYTES) {
                                    throw IllegalArgumentException("檔案超過 50 MB 上限，請選擇較小的 MP3 檔案")
                                }
                                dst.write(buf, 0, read)
                            }
                        }
                    }
                    if (totalBytes <= 0L) {
                        throw IllegalArgumentException("選取的檔案是空的")
                    }
                    if (musicFile.exists()) musicFile.delete()
                    if (!tempFile.renameTo(musicFile)) {
                        tempFile.copyTo(musicFile, overwrite = true)
                        tempFile.delete()
                    }
                } catch (t: Throwable) {
                    tempFile.delete()
                    throw t
                }
            }

            CustomMusicInfo(
                file = musicFile,
                displayName = displayName,
            )
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        synchronized(lock) {
            musicFile.delete()
            tempFile.delete()
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else {
                    null
                }
            }
        } catch (_: Throwable) {
            null
        }
    }
}
