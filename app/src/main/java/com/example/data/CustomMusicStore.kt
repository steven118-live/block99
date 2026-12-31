package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID

const val MAX_PLAYLIST_SIZE = 50
private const val MAX_CUSTOM_MP3_BYTES = 50L * 1024L * 1024L // 50 MB per file safety cap

val SUPPORTED_AUDIO_EXTENSIONS = setOf(
    "mp3", "aac", "m4a", "wav", "ogg", "flac", "opus", "wma", "3gp", "amr", "mka", "weba",
    "mp2", "m4b", "m4p", "aif", "aiff", "ape", "wv", "ac3", "dsf", "dff", "alac", "caf", "tta", "mpc",
)

val SUPPORTED_AUDIO_MIME_TYPES = arrayOf(
    "audio/mpeg",
    "audio/mp3",
    "audio/aac",
    "audio/aacp",
    "audio/mp4",
    "audio/x-m4a",
    "audio/m4a",
    "audio/wav",
    "audio/x-wav",
    "audio/ogg",
    "audio/flac",
    "audio/x-flac",
    "audio/opus",
    "audio/3gpp",
    "audio/*",
)

private val UNSUPPORTED_AUDIO_EXTENSIONS = setOf(
    "m3u", "m3u8", "pls", "asx", "wpl", "cue", "xspf", "ram", "smil",
    "mid", "midi", "kar", "rmi",
    "lrc", "nfo", "txt", "xml", "json", "jpg", "jpeg", "png", "webp", "bmp", "gif",
    "pdf", "zip", "rar", "7z", "apk", "exe", "bat", "sh", "db", "ini", "cfg", "url", "lnk",
)

private val UNSUPPORTED_AUDIO_MIME_SUBSTRINGS = listOf(
    "mpegurl", "scpls", "playlist", "m3u", "pls", "midi", "xspf", "asx", "wpl",
)

fun isSupportedAudioFile(displayName: String, mimeType: String): Boolean {
    val cleanName = displayName.trim()
    val ext = cleanName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (ext in UNSUPPORTED_AUDIO_EXTENSIONS) return false
    if (ext in SUPPORTED_AUDIO_EXTENSIONS) return true
    val mime = mimeType.trim().lowercase(Locale.ROOT)
    return mime.startsWith("audio/") && UNSUPPORTED_AUDIO_MIME_SUBSTRINGS.none { it in mime }
}

private fun resolveAudioExtension(displayName: String, mimeType: String): String {
    val ext = displayName.substringAfterLast('.', "").lowercase()
    if (ext in SUPPORTED_AUDIO_EXTENSIONS) return ext
    val mime = mimeType.lowercase()
    return when {
        "aac" in mime -> "aac"
        "mp4" in mime || "m4a" in mime -> "m4a"
        "wav" in mime -> "wav"
        "ogg" in mime -> "ogg"
        "flac" in mime -> "flac"
        "opus" in mime -> "opus"
        "3gp" in mime -> "3gp"
        "wma" in mime -> "wma"
        else -> "mp3"
    }
}

data class SelectedAudioEntry(
    val uri: Uri,
    val displayName: String = "",
)

data class PlaylistTrack(
    val id: String,
    val displayName: String,
    val fileName: String = "",
    val sourceUri: String = "",
)

data class AudioPlaybackSource(
    val key: String,
    val file: File? = null,
    val uri: Uri? = null,
)

sealed class PlaylistImportError {
    data class NonMp3(val fileName: String) : PlaylistImportError()
    data class Failed(val detail: String) : PlaylistImportError()
}

data class PlaylistImportResult(
    val tracks: List<PlaylistTrack>,
    val addedCount: Int,
    val skippedCount: Int,
    val duplicateCount: Int = 0,
    val reachedLimit: Boolean,
    val firstError: PlaylistImportError? = null,
)

/**
 * Manages a persistent ordered playlist of up to [MAX_PLAYLIST_SIZE] user-selected MP3 files
 * copied via Storage Access Framework (zero storage permissions required) into app-private storage.
 */
class CustomMusicStore(context: Context) {
    private val appContext = context.applicationContext
    private val playlistDir = File(appContext.filesDir, "custom_music_playlist")
    private val indexFile = File(playlistDir, "playlist.json")
    private val indexTempFile = File(playlistDir, "playlist.json.tmp")
    private val legacyMusicFile = File(appContext.filesDir, "custom_bgm.mp3")
    private val lock = Any()

    val context: Context get() = appContext

    init {
        if (!playlistDir.exists()) {
            playlistDir.mkdirs()
        }
    }

    fun fileForTrack(track: PlaylistTrack): File = File(playlistDir, track.fileName)

    fun sourceForTrack(track: PlaylistTrack): AudioPlaybackSource? {
        if (track.fileName.isNotBlank()) {
            val f = File(playlistDir, track.fileName)
            if (f.exists() && f.length() > 0L) {
                return AudioPlaybackSource(key = f.absolutePath, file = f)
            }
        }
        if (track.sourceUri.isNotBlank()) {
            val parsed = runCatching { Uri.parse(track.sourceUri) }.getOrNull() ?: return null
            if (parsed.scheme.equals("file", ignoreCase = true)) {
                val path = parsed.path ?: return null
                val f = File(path)
                if (f.exists() && f.isFile && f.length() > 0L) {
                    return AudioPlaybackSource(key = f.absolutePath, file = f)
                }
                return null
            }
            if (parsed.scheme.equals("content", ignoreCase = true)) {
                return AudioPlaybackSource(key = track.sourceUri, uri = parsed)
            }
        }
        return null
    }

    fun isTrackAvailable(track: PlaylistTrack): Boolean {
        val source = sourceForTrack(track) ?: return false
        if (source.file != null) {
            return source.file.exists() && source.file.isFile && source.file.length() > 0L
        }
        val uri = source.uri ?: return false
        return try {
            appContext.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                pfd.statSize != 0L
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun findUnavailableTrackIds(tracks: List<PlaylistTrack>): Set<String> = withContext(Dispatchers.IO) {
        tracks.filterNot { isTrackAvailable(it) }.map { it.id }.toSet()
    }

    suspend fun loadPlaylist(legacyDisplayName: String = ""): List<PlaylistTrack> =
        withContext(Dispatchers.IO) {
            synchronized(lock) {
                migrateLegacyIfNeededLocked(legacyDisplayName)
                readIndexLocked()
            }
        }

    suspend fun addFromUris(uris: List<Uri>): PlaylistImportResult =
        addFromEntries(uris.map { SelectedAudioEntry(uri = it) })

    suspend fun addFromEntries(
        entries: List<SelectedAudioEntry>,
        onProgress: ((List<PlaylistTrack>) -> Unit)? = null,
    ): PlaylistImportResult = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) {
            val current = synchronized(lock) { readIndexLocked() }
            return@withContext PlaylistImportResult(
                tracks = current,
                addedCount = 0,
                skippedCount = 0,
                reachedLimit = current.size >= MAX_PLAYLIST_SIZE,
            )
        }

        val resolver = appContext.contentResolver
        var added = 0
        var skipped = 0
        var duplicates = 0
        var reachedLimit = false
        var firstError: PlaylistImportError? = null

        val updatedList = synchronized(lock) {
            if (!playlistDir.exists()) playlistDir.mkdirs()
            val list = readIndexLocked().toMutableList()
            val existingUris = list.mapNotNull { it.sourceUri.trim().lowercase().takeIf(String::isNotEmpty) }.toMutableSet()
            val existingNames = list.map { it.displayName.trim().lowercase() }.toMutableSet()

            for (entry in entries) {
                if (list.size >= MAX_PLAYLIST_SIZE) {
                    reachedLimit = true
                    skipped++
                    continue
                }

                val uri = entry.uri
                val uriKey = uri.toString().trim().lowercase()
                val displayName = entry.displayName.trim().takeIf { it.isNotBlank() }
                    ?: resolveDisplayName(uri)
                    ?: "track_${list.size + 1}.mp3"
                val nameKey = displayName.trim().lowercase()

                // Prevent duplicate tracks from consuming playlist slots
                if (uriKey in existingUris || nameKey in existingNames) {
                    duplicates++
                    skipped++
                    continue
                }
                val mimeType = if (uri.scheme.equals("file", ignoreCase = true)) {
                    ""
                } else {
                    resolver.getType(uri).orEmpty().lowercase()
                }
                val lowerName = displayName.lowercase()

                val isSupported = isSupportedAudioFile(lowerName, mimeType)

                if (!isSupported) {
                    skipped++
                    if (firstError == null) firstError = PlaylistImportError.NonMp3(displayName)
                    continue
                }

                val trackId = UUID.randomUUID().toString().replace("-", "").take(12)

                // Fast path: directly reference readable local file:// or MediaStore content:// URIs.
                // Avoids slow multi-MB flash copies and huge storage duplication on Android TV.
                val canReferenceDirectly = isDirectLocalAudioUri(uri)
                if (canReferenceDirectly) {
                    val localFileValid = if (uri.scheme.equals("file", ignoreCase = true)) {
                        val path = uri.path
                        path != null && File(path).let { it.exists() && it.isFile && it.length() > 0L }
                    } else {
                        true
                    }
                    if (localFileValid) {
                        list.add(
                            PlaylistTrack(
                                id = trackId,
                                displayName = displayName,
                                fileName = "",
                                sourceUri = uri.toString(),
                            ),
                        )
                        existingUris.add(uriKey)
                        existingNames.add(nameKey)
                        added++
                        continue
                    }
                }

                val ext = resolveAudioExtension(lowerName, mimeType)
                val targetName = "track_$trackId.$ext"
                val targetFile = File(playlistDir, targetName)
                val tempFile = File(playlistDir, "$targetName.tmp")

                try {
                    val input = resolver.openInputStream(uri)
                        ?: throw IllegalStateException(displayName)
                    var totalBytes = 0L
                    input.use { src ->
                        tempFile.outputStream().use { dst ->
                            val buf = ByteArray(256 * 1024)
                            while (true) {
                                val read = src.read(buf)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > MAX_CUSTOM_MP3_BYTES) {
                                    throw IllegalArgumentException("$displayName (>50 MB)")
                                }
                                dst.write(buf, 0, read)
                            }
                        }
                    }
                    if (totalBytes <= 0L) {
                        throw IllegalArgumentException("$displayName (0 B)")
                    }
                    if (targetFile.exists()) targetFile.delete()
                    if (!tempFile.renameTo(targetFile)) {
                        tempFile.copyTo(targetFile, overwrite = true)
                        tempFile.delete()
                    }
                    list.add(
                        PlaylistTrack(
                            id = trackId,
                            displayName = displayName,
                            fileName = targetName,
                        ),
                    )
                    existingUris.add(uriKey)
                    existingNames.add(nameKey)
                    added++
                    writeIndexLocked(list)
                    onProgress?.invoke(list.toList())
                } catch (t: Throwable) {
                    tempFile.delete()
                    targetFile.delete()
                    skipped++
                    if (firstError == null) {
                        firstError = PlaylistImportError.Failed(t.message ?: displayName)
                    }
                }
            }

            if (added > 0) {
                writeIndexLocked(list)
            }
            list.toList()
        }

        PlaylistImportResult(
            tracks = updatedList,
            addedCount = added,
            skippedCount = skipped,
            duplicateCount = duplicates,
            reachedLimit = reachedLimit || updatedList.size >= MAX_PLAYLIST_SIZE,
            firstError = firstError,
        )
    }

    suspend fun removeTrack(trackId: String): List<PlaylistTrack> =
        removeTracks(setOf(trackId))

    suspend fun removeTracks(trackIds: Set<String>): List<PlaylistTrack> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = readIndexLocked()
            current.forEach { track ->
                if (track.id in trackIds && track.fileName.isNotBlank()) {
                    fileForTrack(track).delete()
                }
            }
            val updated = current.filterNot { it.id in trackIds }
            writeIndexLocked(updated)
            updated
        }
    }

    suspend fun moveTrack(trackId: String, offset: Int): List<PlaylistTrack> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val list = readIndexLocked().toMutableList()
            val fromIndex = list.indexOfFirst { it.id == trackId }
            if (fromIndex < 0) return@synchronized list.toList()
            val toIndex = (fromIndex + offset).coerceIn(0, list.lastIndex)
            if (fromIndex != toIndex) {
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
                writeIndexLocked(list)
            }
            list.toList()
        }
    }

    suspend fun clearPlaylist(): List<PlaylistTrack> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val current = readIndexLocked()
            current.forEach { if (it.fileName.isNotBlank()) fileForTrack(it).delete() }
            // Remove any stray .mp3/.tmp files in playlistDir
            playlistDir.listFiles()?.forEach { f ->
                val ext = f.name.substringAfterLast('.', "").lowercase()
                if (ext in SUPPORTED_AUDIO_EXTENSIONS || ext == "tmp") {
                    f.delete()
                }
            }
            writeIndexLocked(emptyList())
            emptyList()
        }
    }

    private fun migrateLegacyIfNeededLocked(legacyDisplayName: String) {
        if (indexFile.exists() || !legacyMusicFile.exists() || legacyMusicFile.length() <= 0L) return
        if (!playlistDir.exists()) playlistDir.mkdirs()
        val trackId = UUID.randomUUID().toString().replace("-", "").take(12)
        val targetName = "track_$trackId.mp3"
        val targetFile = File(playlistDir, targetName)
        try {
            legacyMusicFile.copyTo(targetFile, overwrite = true)
            legacyMusicFile.delete()
            val label = legacyDisplayName.takeIf { it.isNotBlank() } ?: "custom_bgm.mp3"
            writeIndexLocked(listOf(PlaylistTrack(trackId, label, targetName)))
        } catch (_: Throwable) {
            targetFile.delete()
        }
    }

    private fun readIndexLocked(): List<PlaylistTrack> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
            val result = mutableListOf<PlaylistTrack>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("displayName").takeIf { it.isNotBlank() } ?: "custom_bgm.mp3"
                val fileName = obj.optString("fileName")
                val sourceUri = obj.optString("sourceUri")
                if (fileName.isBlank() && sourceUri.isBlank()) continue
                val track = PlaylistTrack(id, name, fileName, sourceUri)
                // Keep entry even if temporarily unavailable (e.g. USB unplugged) so user sees warning & can clean up.
                result.add(track)
            }
            result.take(MAX_PLAYLIST_SIZE)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun writeIndexLocked(tracks: List<PlaylistTrack>) {
        if (!playlistDir.exists()) playlistDir.mkdirs()
        val arr = JSONArray()
        tracks.take(MAX_PLAYLIST_SIZE).forEach { track ->
            val obj = JSONObject()
            obj.put("id", track.id)
            obj.put("displayName", track.displayName)
            obj.put("fileName", track.fileName)
            if (track.sourceUri.isNotBlank()) {
                obj.put("sourceUri", track.sourceUri)
            }
            arr.put(obj)
        }
        try {
            indexTempFile.writeText(arr.toString(), Charsets.UTF_8)
            if (indexFile.exists()) indexFile.delete()
            if (!indexTempFile.renameTo(indexFile)) {
                indexFile.writeText(arr.toString(), Charsets.UTF_8)
                indexTempFile.delete()
            }
        } catch (_: Throwable) {
            indexTempFile.delete()
        }
    }

    private fun isDirectLocalAudioUri(uri: Uri): Boolean =
        uri.scheme.equals("file", ignoreCase = true) ||
            (uri.scheme.equals("content", ignoreCase = true) && uri.authority == MediaStore.AUTHORITY)

    private fun resolveDisplayName(uri: Uri): String? {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val fromFile = uri.path?.let { File(it).name }?.takeIf { it.isNotBlank() }
            if (fromFile != null) return fromFile
        }
        val fromContent = try {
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
        if (fromContent != null) return fromContent
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() && it.contains('.') }
    }
}
