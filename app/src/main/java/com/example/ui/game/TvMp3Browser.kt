package com.example.ui.game

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.MAX_PLAYLIST_SIZE
import com.example.data.SUPPORTED_AUDIO_EXTENSIONS
import com.example.data.SelectedAudioEntry
import com.example.data.isSupportedAudioFile
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.GoldRank
import com.example.ui.theme.HudBorderBright
import com.example.ui.theme.HudBorderCyan
import com.example.ui.theme.HudNavyFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PauseBlue
import com.example.ui.theme.PauseCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextCyanLabel
import com.example.ui.theme.TextMutedBlue
import com.example.ui.theme.TextWhiteDigit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class LocalMp3Item(
    val uri: Uri,
    val displayName: String,
    val folderName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val absolutePath: String = "",
)

private data class StorageRoot(
    val file: File,
    val label: String,
    val isRemovable: Boolean,
)

private enum class BrowserTab { ALL_AUDIO, FOLDERS }
private enum class SourceFilter { ALL, LOCAL, USB }

private fun isUsbAudioItem(item: LocalMp3Item): Boolean =
    item.folderName.startsWith("USB", ignoreCase = true) ||
        (item.absolutePath.startsWith("/storage/") && !item.absolutePath.contains("/emulated/")) ||
        item.absolutePath.startsWith("/mnt/media_rw") ||
        item.absolutePath.startsWith("/mnt/usb")

private fun audioReadPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun safeCanonicalPath(file: File): String =
    runCatching { file.canonicalPath }.getOrElse { file.absolutePath }.trimEnd('/')

private val SKIPPED_SCAN_DIR_NAMES = setOf(
    "android",
    ".thumbnails",
    ".trash",
    "lost.dir",
    "\$recycle.bin",
    "system volume information",
)

private val IGNORED_STORAGE_ENTRIES = setOf(
    "self",
    "emulated",
    "knox-emulated",
    "enc_emulated",
)

private fun discoverStorageRoots(
    context: Context,
    indexedAudio: List<LocalMp3Item> = emptyList(),
): List<StorageRoot> {
    val roots = linkedMapOf<String, StorageRoot>()

    fun addRoot(file: File?, label: String? = null, isRemovable: Boolean = false) {
        if (file == null) return
        val key = safeCanonicalPath(file)
        if (key.isBlank() || key == "/") return
        if (!file.exists() || !file.isDirectory) return
        val existing = roots[key]
        val finalLabel = label?.takeIf { it.isNotBlank() }
            ?: existing?.label
            ?: file.name.ifBlank { file.absolutePath }
        val finalRemovable = isRemovable || (existing?.isRemovable == true)
        roots[key] = StorageRoot(file = file, label = finalLabel, isRemovable = finalRemovable)
    }

    // 1. Official StorageManager.storageVolumes (best way to discover USB / SD volumes on TV & phone)
    try {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        sm?.storageVolumes?.forEach { vol ->
            val desc = runCatching { vol.getDescription(context) }.getOrNull()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                addRoot(vol.directory, label = desc, isRemovable = vol.isRemovable)
            } else if (vol.isPrimary) {
                @Suppress("DEPRECATION")
                addRoot(Environment.getExternalStorageDirectory(), label = desc, isRemovable = false)
            }
        }
    } catch (_: Throwable) {
    }

    // 2. Fallback primary external storage & getExternalFilesDirs(null) volume roots
    try {
        @Suppress("DEPRECATION")
        addRoot(Environment.getExternalStorageDirectory(), label = null, isRemovable = false)
    } catch (_: Throwable) {
    }
    try {
        context.getExternalFilesDirs(null).forEach { dir ->
            val path = dir?.absolutePath ?: return@forEach
            val androidIdx = path.indexOf("/Android/data")
            if (androidIdx > 0) {
                val volRoot = File(path.substring(0, androidIdx))
                val isPrimary = volRoot.absolutePath.contains("/emulated/")
                addRoot(volRoot, label = if (isPrimary) null else volRoot.name, isRemovable = !isPrimary)
            }
        }
    } catch (_: Throwable) {
    }

    // 3. Direct check of common Android TV / phone USB mount parents
    val mountParents = listOf("/storage", "/mnt/media_rw", "/mnt/usb", "/mnt/usb_storage")
    for (parentPath in mountParents) {
        try {
            val parent = File(parentPath)
            if (parent.exists() && parent.isDirectory) {
                parent.listFiles()?.forEach { child ->
                    if (child.isDirectory &&
                        child.name.lowercase(Locale.ROOT) !in IGNORED_STORAGE_ENTRIES &&
                        !child.name.startsWith(".")
                    ) {
                        addRoot(child, label = child.name, isRemovable = true)
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    // 4. Derive any volume root revealed by MediaStore paths (e.g. /storage/XXXX-XXXX/...)
    for (item in indexedAudio) {
        val path = item.absolutePath
        if (path.startsWith("/storage/")) {
            val parts = path.removePrefix("/storage/").split('/')
            val first = parts.firstOrNull() ?: continue
            if (first.equals("emulated", ignoreCase = true) && parts.size >= 2) {
                val vol = File("/storage/emulated/${parts[1]}")
                if (vol.exists() || safeCanonicalPath(vol) !in roots) {
                    roots.putIfAbsent(
                        safeCanonicalPath(vol),
                        StorageRoot(file = vol, label = "Internal Storage", isRemovable = false),
                    )
                }
            } else if (first.lowercase(Locale.ROOT) !in IGNORED_STORAGE_ENTRIES) {
                val vol = File("/storage/$first")
                roots.putIfAbsent(
                    safeCanonicalPath(vol),
                    StorageRoot(file = vol, label = "USB • $first", isRemovable = true),
                )
            }
        }
    }

    return roots.values.sortedWith(
        compareBy<StorageRoot> { if (it.isRemovable) 1 else 0 }
            .thenBy { it.label.lowercase(Locale.ROOT) },
    )
}

private fun extractVolumeRootFromPath(path: String): String? {
    if (!path.startsWith("/storage/")) return null
    val parts = path.removePrefix("/storage/").split('/')
    val first = parts.firstOrNull() ?: return null
    return if (first.equals("emulated", ignoreCase = true) && parts.size >= 2) {
        "/storage/emulated/${parts[1]}"
    } else if (first.lowercase(Locale.ROOT) !in IGNORED_STORAGE_ENTRIES) {
        "/storage/$first"
    } else {
        null
    }
}

private fun normalizeStoragePath(path: String): String {
    val trimmed = path.trim().trimEnd('/')
    return when {
        trimmed.startsWith("/sdcard/") -> "/storage/emulated/0/" + trimmed.removePrefix("/sdcard/")
        trimmed == "/sdcard" -> "/storage/emulated/0"
        trimmed.startsWith("/mnt/media_rw/") -> "/storage/" + trimmed.removePrefix("/mnt/media_rw/")
        else -> trimmed
    }
}

@Suppress("DEPRECATION")
private fun buildMediaStoreAudioSelection(includeDataColumn: Boolean): String {
    val dataCol = MediaStore.MediaColumns.DATA
    val extClauses = SUPPORTED_AUDIO_EXTENSIONS.joinToString(" OR ") { ext ->
        if (includeDataColumn) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE '%.$ext' OR $dataCol LIKE '%.$ext'"
        } else {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE '%.$ext'"
        }
    }
    return "(${MediaStore.Files.FileColumns.MEDIA_TYPE}=${MediaStore.Files.FileColumns.MEDIA_TYPE_AUDIO}) " +
        "OR (${MediaStore.MediaColumns.MIME_TYPE} LIKE 'audio/%') " +
        "OR ($extClauses)"
}

private suspend fun scanLocalMp3Files(
    context: Context,
    initialRoots: List<StorageRoot>,
): List<LocalMp3Item> = withContext(Dispatchers.IO) {
    val results = mutableListOf<LocalMp3Item>()
    val seenKeys = mutableSetOf<String>()

    fun recordItem(item: LocalMp3Item, volumeTag: String) {
        val normPath = item.absolutePath.trim().lowercase(Locale.ROOT)
        val key = if (normPath.isNotBlank()) {
            normPath
        } else {
            "$volumeTag|${item.folderName.lowercase(Locale.ROOT)}|${item.displayName.lowercase(Locale.ROOT)}|${item.sizeBytes}"
        }
        if (seenKeys.add(key)) {
            results.add(item)
        }
    }

    // Build quick lookup from MediaStore volume name -> root directory path
    val volumeRootByName = mutableMapOf<String, String>()
    for (root in initialRoots) {
        val p = root.file.absolutePath
        val base = File(p).name.lowercase(Locale.ROOT)
        if (p.contains("/emulated/")) {
            volumeRootByName["external_primary"] = p
        } else if (base.isNotBlank()) {
            volumeRootByName[base] = p
        }
    }

    // 1. Collect EVERY external & removable USB volume reported by MediaStore
    val volumeNames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { MediaStore.getExternalVolumeNames(context).toList() }
            .getOrDefault(emptyList())
            .ifEmpty { listOf(MediaStore.VOLUME_EXTERNAL) }
    } else {
        listOf("external")
    }

    @Suppress("DEPRECATION")
    val audioProjection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.TITLE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.Audio.AudioColumns.DURATION,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.DATA,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        },
    )

    // MediaStore.Files does NOT guarantee AudioColumns.DURATION exists on all Android TV ROMs,
    // so querying Files with DURATION can throw IllegalArgumentException and silently drop MP3 files.
    @Suppress("DEPRECATION")
    val filesProjection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.TITLE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.DATA,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            MediaStore.MediaColumns.DATA
        },
    )

    @Suppress("DEPRECATION")
    val minimalProjection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.DATA,
    )

    val filesSelection = buildMediaStoreAudioSelection(includeDataColumn = false)
    val filesSelectionWithData = buildMediaStoreAudioSelection(includeDataColumn = true)

    fun queryCollection(
        collection: Uri,
        volumeName: String,
        projection: Array<String>,
        selection: String?,
    ): Boolean {
        var succeeded = false
        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                null,
            )?.use { cursor ->
                succeeded = true
                val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val titleCol = cursor.getColumnIndex(MediaStore.MediaColumns.TITLE)
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.AudioColumns.DURATION)
                val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                val relCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val dataPath = (if (dataCol >= 0) cursor.getString(dataCol) else null).orEmpty()
                    val dataFileName = dataPath.takeIf { it.isNotBlank() }?.let { File(it).name }?.takeIf { it.isNotBlank() }
                    val displayColName = (if (nameCol >= 0) cursor.getString(nameCol) else null)?.takeIf { it.isNotBlank() }
                    val rawName = when {
                        displayColName != null && '.' in displayColName -> displayColName
                        dataFileName != null && '.' in dataFileName -> dataFileName
                        displayColName != null -> displayColName
                        dataFileName != null -> dataFileName
                        else -> (if (titleCol >= 0) cursor.getString(titleCol) else null)?.takeIf { it.isNotBlank() } ?: continue
                    }
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null)?.lowercase(Locale.ROOT).orEmpty()
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (size < 0L || !isSupportedAudioFile(rawName, mime)) continue

                    val relPath = (if (relCol >= 0) cursor.getString(relCol) else null).orEmpty()
                    val resolvedAbsPath = when {
                        dataPath.startsWith("/") -> dataPath
                        relPath.isNotBlank() -> {
                            val volRoot = volumeRootByName[volumeName.lowercase(Locale.ROOT)]
                                ?: if (volumeName.equals("external_primary", ignoreCase = true)) {
                                    @Suppress("DEPRECATION")
                                    Environment.getExternalStorageDirectory()?.absolutePath
                                } else {
                                    null
                                }
                            if (!volRoot.isNullOrBlank()) {
                                "${volRoot.trimEnd('/')}/${relPath.trim('/')}/$rawName"
                            } else {
                                ""
                            }
                        }
                        else -> ""
                    }

                    val folder = when {
                        resolvedAbsPath.isNotBlank() -> {
                            val parent = File(resolvedAbsPath).parentFile?.name.orEmpty()
                            val volRoot = extractVolumeRootFromPath(resolvedAbsPath)
                            val isRemovableVol = volRoot != null && !volRoot.contains("/emulated/")
                            when {
                                isRemovableVol && parent.isNotBlank() -> "USB/$parent"
                                isRemovableVol -> "USB"
                                parent.isNotBlank() -> parent
                                else -> "Storage"
                            }
                        }
                        relPath.isNotBlank() -> relPath.trim('/').ifBlank { "Storage" }
                        else -> if (volumeName != "external_primary" && volumeName != "external") {
                            "USB"
                        } else {
                            "Storage"
                        }
                    }

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val durationMs = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    recordItem(
                        item = LocalMp3Item(
                            uri = contentUri,
                            displayName = rawName,
                            folderName = folder,
                            sizeBytes = size,
                            durationMs = durationMs,
                            absolutePath = resolvedAbsPath,
                        ),
                        volumeTag = volumeName,
                    )
                }
            }
        } catch (_: Throwable) {
        }
        return succeeded
    }

    for (volName in volumeNames) {
        val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volName)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        // First query Audio table (no IS_MUSIC filter so ringtones/podcasts/USB clips are included)
        if (!queryCollection(audioCollection, volName, audioProjection, selection = null)) {
            queryCollection(audioCollection, volName, minimalProjection, selection = null)
        }

        // Second query Files table WITHOUT DURATION column to catch USB audio files indexed outside Audio table
        // (common on FAT32/exFAT/NTFS USB drives and Android TV MediaScanner)
        val filesCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Files.getContentUri(volName)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val filesOk = queryCollection(filesCollection, volName, filesProjection, selection = filesSelectionWithData) ||
            queryCollection(filesCollection, volName, filesProjection, selection = filesSelection) ||
            queryCollection(filesCollection, volName, minimalProjection, selection = filesSelectionWithData)
        if (!filesOk) {
            queryCollection(filesCollection, volName, minimalProjection, selection = null)
        }
    }

    // 2. Bounded recursive direct File walk across ALL discovered volumes (internal + USB + SD card)
    // Catches audio files placed directly in USB root, /Songs, /MP3, /音樂, etc. before MediaScanner indexes them.
    var visitedDirs = 0
    val maxDirs = 4000
    val maxDepth = 5
    val maxFileItems = 5000
    val queue = ArrayDeque<Pair<File, Int>>()
    val visitedCanonical = mutableSetOf<String>()

    for (root in initialRoots) {
        val key = safeCanonicalPath(root.file)
        if (visitedCanonical.add(key)) {
            queue.addLast(root.file to 0)
        }
    }

    while (queue.isNotEmpty() && visitedDirs < maxDirs && results.size < maxFileItems) {
        val (dir, depth) = queue.removeFirst()
        visitedDirs++
        val children = try {
            dir.listFiles()
        } catch (_: Throwable) {
            null
        } ?: continue

        for (entry in children) {
            val name = entry.name
            if (name.startsWith(".")) continue
            if (entry.isDirectory) {
                if (depth >= maxDepth) continue
                if (name.lowercase(Locale.ROOT) in SKIPPED_SCAN_DIR_NAMES) continue
                val key = safeCanonicalPath(entry)
                if (visitedCanonical.add(key)) {
                    queue.addLast(entry to (depth + 1))
                }
            } else if (entry.isFile && isSupportedAudioFile(name, "")) {
                val volRoot = extractVolumeRootFromPath(entry.absolutePath)
                val isRemovableVol = volRoot != null && !volRoot.contains("/emulated/")
                val folderLabel = if (isRemovableVol) "USB/${dir.name}" else dir.name
                recordItem(
                    item = LocalMp3Item(
                        uri = Uri.fromFile(entry),
                        displayName = name,
                        folderName = folderLabel,
                        sizeBytes = entry.length().coerceAtLeast(0L),
                        durationMs = 0L,
                        absolutePath = entry.absolutePath,
                    ),
                    volumeTag = volRoot ?: "fs",
                )
            }
        }
    }

    results.sortedBy { it.displayName.lowercase(Locale.ROOT) }
}

private fun listDirectoryContents(
    dir: File,
    allIndexedAudio: List<LocalMp3Item>,
): Pair<List<File>, List<LocalMp3Item>> {
    val subDirsByKey = linkedMapOf<String, File>()
    val audioByKey = linkedMapOf<String, LocalMp3Item>()
    val dirKey = safeCanonicalPath(dir)

    // 1. Direct filesystem listing (do NOT drop entries via canRead() or length() == 0L, which give false negatives on some USB FUSE mounts)
    try {
        dir.listFiles()?.forEach { entry ->
            if (entry.name.startsWith(".")) return@forEach
            if (entry.isDirectory) {
                subDirsByKey[safeCanonicalPath(entry)] = entry
            } else if (entry.isFile && isSupportedAudioFile(entry.name, "")) {
                val normKey = normalizeStoragePath(entry.absolutePath).lowercase(Locale.ROOT)
                audioByKey[normKey] = LocalMp3Item(
                    uri = Uri.fromFile(entry),
                    displayName = entry.name,
                    folderName = dir.name,
                    sizeBytes = entry.length().coerceAtLeast(0L),
                    durationMs = 0L,
                    absolutePath = entry.absolutePath,
                )
            }
        }
    } catch (_: Throwable) {
    }

    // 2. Merge MediaStore-indexed audio entries located inside this folder or its subfolders
    // so Android 11-16 Scoped Storage USB music files ALWAYS show up in Folder Browser.
    val dirAbsKey = dir.absolutePath.trimEnd('/')
    val candidateDirKeys = listOf(
        dirKey,
        dirAbsKey,
        normalizeStoragePath(dirKey),
        normalizeStoragePath(dirAbsKey),
    ).distinct()
    for (item in allIndexedAudio) {
        val rawPath = item.absolutePath
        if (rawPath.isBlank()) continue
        val normPath = normalizeStoragePath(rawPath)
        val rawTrimmed = rawPath.trimEnd('/')
        val parentFile = File(normPath).parentFile
        val parentPath = parentFile?.absolutePath?.trimEnd('/').orEmpty()
        val parentNorm = normalizeStoragePath(parentPath)
        val parentCanonical = parentFile?.let { safeCanonicalPath(it) }.orEmpty()
        val rawParentPath = File(rawTrimmed).parentFile?.absolutePath?.trimEnd('/').orEmpty()
        val isDirectChild = candidateDirKeys.any { key ->
            parentPath.equals(key, ignoreCase = true) ||
                parentNorm.equals(key, ignoreCase = true) ||
                parentCanonical.equals(key, ignoreCase = true) ||
                rawParentPath.equals(key, ignoreCase = true)
        }
        if (isDirectChild) {
            val normKey = normPath.lowercase(Locale.ROOT)
            val existing = audioByKey[normKey]
            // Prefer MediaStore content:// URI when available
            if (existing == null || item.uri.scheme == "content") {
                audioByKey[normKey] = item
            }
        } else {
            val matchedPrefix = candidateDirKeys.firstOrNull { key ->
                normPath.startsWith("$key/", ignoreCase = true)
            }
            if (matchedPrefix != null) {
                val remainder = normPath.substring(matchedPrefix.length + 1)
                val childName = remainder.substringBefore('/')
                if (childName.isNotBlank() && !childName.startsWith(".")) {
                    val childFile = File(dir, childName)
                    subDirsByKey.putIfAbsent(safeCanonicalPath(childFile), childFile)
                }
            }
        }
    }

    return Pair(
        subDirsByKey.values.sortedBy { it.name.lowercase(Locale.ROOT) },
        audioByKey.values.sortedBy { it.displayName.lowercase(Locale.ROOT) },
    )
}

private fun formatDurationShort(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSec = durationMs / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.ROOT, "%d:%02d", min, sec)
}

private fun formatFileSizeShort(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.ROOT, "%.1f MB", mb)
    } else {
        String.format(Locale.ROOT, "%d KB", (bytes / 1024L).coerceAtLeast(1L))
    }
}

/**
 * Android TV D-pad / remote-friendly in-app audio file manager:
 * - Tab 1: Scans all supported audio formats across internal storage, Music/Download, and USB drives.
 * - Tab 2: Real folder-by-folder directory browser across internal storage & mounted USB volumes.
 * - Also includes a "File Manager" button using ACTION_GET_CONTENT chooser for installed cloud / explorer apps.
 */
@Composable
fun TvMp3BrowserOverlay(
    currentTrackCount: Int,
    existingTrackUris: Set<String> = emptySet(),
    existingTrackNames: Set<String> = emptySet(),
    onAddSelected: (List<SelectedAudioEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val searchFocusManager = LocalFocusManager.current
    val searchKeyboardController = LocalSoftwareKeyboardController.current
    val imm = remember(context) { context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager }
    val searchTriggerFocus = remember { FocusRequester() }
    val searchInputFocus = remember { FocusRequester() }
    var isSearchEditing by remember { mutableStateOf(false) }
    var restoreSearchTriggerFocus by remember { mutableStateOf(false) }

    BackHandler {
        if (isSearchEditing) {
            searchKeyboardController?.hide()
            isSearchEditing = false
            restoreSearchTriggerFocus = true
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(isSearchEditing) {
        if (isSearchEditing) {
            // Wait one frame so OutlinedTextField attaches its InputConnection on Android TV
            withFrameNanos { }
            runCatching { searchInputFocus.requestFocus() }
            searchKeyboardController?.show()
            delay(80L)
            if (isSearchEditing) {
                searchKeyboardController?.show()
                runCatching { imm?.showSoftInput(hostView, InputMethodManager.SHOW_IMPLICIT) }
            }
        }
    }
    LaunchedEffect(restoreSearchTriggerFocus) {
        if (restoreSearchTriggerFocus) {
            restoreSearchTriggerFocus = false
            runCatching { searchTriggerFocus.requestFocus() }
        }
    }

    val permission = remember { audioReadPermission() }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(BrowserTab.ALL_AUDIO) }
    var sourceFilter by remember { mutableStateOf(SourceFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var scanTrigger by remember { mutableIntStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf<List<LocalMp3Item>>(emptyList()) }
    var storageRoots by remember { mutableStateOf<List<StorageRoot>>(emptyList()) }
    var currentDir by remember { mutableStateOf<File?>(null) }
    var dirSubfolders by remember { mutableStateOf<List<File>>(emptyList()) }
    var dirAudioFiles by remember { mutableStateOf<List<LocalMp3Item>>(emptyList()) }
    val selectedEntries = remember { mutableStateListOf<SelectedAudioEntry>() }
    val remainingSlots = (MAX_PLAYLIST_SIZE - currentTrackCount).coerceAtLeast(0)
    val selectedKeySet = selectedEntries.map { it.uri.toString() }.toSet()

    val isAlreadyInPlaylist: (LocalMp3Item) -> Boolean = { item ->
        val uriKey = item.uri.toString().trim().lowercase(Locale.ROOT)
        val nameKey = item.displayName.trim().lowercase(Locale.ROOT)
        uriKey in existingTrackUris || nameKey in existingTrackNames
    }

    val usbCount = remember(files) { files.count { isUsbAudioItem(it) } }
    val localCount = (files.size - usbCount).coerceAtLeast(0)
    val queryNorm = searchQuery.trim().lowercase(Locale.ROOT)
    val filteredAllFiles = remember(files, sourceFilter, queryNorm) {
        files.filter { item ->
            val matchesSource = when (sourceFilter) {
                SourceFilter.ALL -> true
                SourceFilter.LOCAL -> !isUsbAudioItem(item)
                SourceFilter.USB -> isUsbAudioItem(item)
            }
            val matchesQuery = queryNorm.isEmpty() ||
                item.displayName.lowercase(Locale.ROOT).contains(queryNorm) ||
                item.folderName.lowercase(Locale.ROOT).contains(queryNorm)
            matchesSource && matchesQuery
        }
    }

    val visibleAudioItems = if (activeTab == BrowserTab.FOLDERS) dirAudioFiles else filteredAllFiles
    val selectableVisibleItems = visibleAudioItems.filterNot(isAlreadyInPlaylist)
    val allVisibleSelected = selectableVisibleItems.isNotEmpty() &&
        selectableVisibleItems.all { it.uri.toString() in selectedKeySet }

    val initialFocus = remember { FocusRequester() }

    // Automatically detect USB drive mount / unmount / scan completion
    DisposableEffect(context, hasPermission) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (hasPermission) {
                    scanTrigger++
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addAction(Intent.ACTION_MEDIA_SCANNER_FINISHED)
            addDataScheme("file")
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionRequestedOnce = true
        hasPermission = granted
        if (granted) {
            scanTrigger++
        }
    }

    LaunchedEffect(hasPermission, scanTrigger) {
        if (hasPermission) {
            isScanning = true
            val initialRoots = withContext(Dispatchers.IO) { discoverStorageRoots(context) }
            val scanned = scanLocalMp3Files(context, initialRoots)
            val mergedRoots = withContext(Dispatchers.IO) { discoverStorageRoots(context, scanned) }
            files = scanned
            storageRoots = mergedRoots
            val active = currentDir
            if (active != null && !active.exists() && scanned.none { it.absolutePath.startsWith(safeCanonicalPath(active), ignoreCase = true) }) {
                currentDir = null
            }
            if (currentDir == null && mergedRoots.size == 1) {
                currentDir = mergedRoots.first().file
            }
            isScanning = false
        }
    }

    LaunchedEffect(hasPermission, activeTab, currentDir, scanTrigger, files) {
        if (hasPermission && activeTab == BrowserTab.FOLDERS) {
            val dir = currentDir
            if (dir != null) {
                val (folders, audio) = withContext(Dispatchers.IO) { listDirectoryContents(dir, files) }
                dirSubfolders = folders
                dirAudioFiles = audio
            } else {
                dirSubfolders = emptyList()
                dirAudioFiles = emptyList()
            }
        }
    }

    LaunchedEffect(hasPermission, isScanning, activeTab) {
        runCatching { initialFocus.requestFocus() }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD4050D26))
            .focusGroup(),
        contentAlignment = Alignment.Center,
    ) {
        val isCompact = maxHeight < 640.dp
        val gapSm = if (isCompact) 6.dp else 8.dp
        val gapMd = if (isCompact) 6.dp else 10.dp
        val gapFooter = if (isCompact) 8.dp else 12.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = if (isCompact) 10.dp else 16.dp),
            contentAlignment = Alignment.Center,
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = if (isCompact) 620.dp else 540.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(HudNavyFill)
                .border(2.dp, HudBorderCyan, RoundedCornerShape(18.dp))
                .padding(horizontal = if (isCompact) 16.dp else 18.dp, vertical = if (isCompact) 12.dp else 16.dp)
                .testTag("tv_mp3_browser_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = GoldRank, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.tv_mp3_browser_title),
                        color = TextWhiteDigit,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .tvFocusHighlight(CircleShape)
                        .testTag("tv_mp3_browser_close"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_playlist), tint = TextCyanLabel)
                }
            }

            Text(
                text = stringResource(R.string.tv_mp3_browser_slots, selectedEntries.size, remainingSlots),
                color = TextMutedBlue,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
            )


            Spacer(modifier = Modifier.height(gapMd))

            // Mode Tabs: All Audio vs Folder Browser
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    BrowserTab.ALL_AUDIO to stringResource(R.string.tv_mp3_tab_all),
                    BrowserTab.FOLDERS to stringResource(R.string.tv_mp3_tab_folders),
                ).forEach { (tab, label) ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF1E4C9C) else Color(0xFF0A1D47))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { activeTab = tab }
                            .testTag("tv_mp3_tab_${tab.name.lowercase(Locale.ROOT)}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = if (selected) TextWhiteDigit else TextMutedBlue,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(gapSm))

            // Rescan + one-tap Select All / Deselect All
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        if (hasPermission) scanTrigger++ else permissionLauncher.launch(permission)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("tv_mp3_rescan_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.tv_mp3_rescan), color = TextCyanLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                }
                val canToggleAll = hasPermission && !isScanning && selectableVisibleItems.isNotEmpty() &&
                    (allVisibleSelected || selectedEntries.size < remainingSlots)
                OutlinedButton(
                    onClick = {
                        if (allVisibleSelected) {
                            val visibleSet = selectableVisibleItems.map { it.uri.toString() }.toSet()
                            selectedEntries.removeAll { it.uri.toString() in visibleSet }
                        } else {
                            val existing = selectedEntries.map { it.uri.toString() }.toMutableSet()
                            for (item in selectableVisibleItems) {
                                if (selectedEntries.size >= remainingSlots) break
                                val key = item.uri.toString()
                                if (existing.add(key)) {
                                    selectedEntries.add(SelectedAudioEntry(item.uri, item.displayName))
                                }
                            }
                        }
                    },
                    enabled = canToggleAll,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(10.dp))
                        .testTag("tv_mp3_select_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SelectAll,
                        contentDescription = null,
                        tint = if (canToggleAll) {
                            if (allVisibleSelected) GoldRank else SuccessGreen
                        } else {
                            TextMutedBlue.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (allVisibleSelected) R.string.tv_mp3_deselect_all else R.string.tv_mp3_select_all,
                        ),
                        color = if (canToggleAll) {
                            if (allVisibleSelected) GoldRank else SuccessGreen
                        } else {
                            TextMutedBlue.copy(alpha = 0.4f)
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }

            if (hasPermission && activeTab == BrowserTab.ALL_AUDIO) {
                Spacer(modifier = Modifier.height(gapSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        Triple(SourceFilter.ALL, R.string.tv_mp3_filter_all, files.size),
                        Triple(SourceFilter.LOCAL, R.string.tv_mp3_filter_local, localCount),
                        Triple(SourceFilter.USB, R.string.tv_mp3_filter_usb, usbCount),
                    ).forEach { (filter, labelRes, count) ->
                        val active = sourceFilter == filter
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF1A438A) else Color(0xFF0A1D47))
                                .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable { sourceFilter = filter }
                                .testTag("tv_mp3_filter_${filter.name.lowercase(Locale.ROOT)}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(labelRes, count),
                                color = if (active) GoldRank else TextMutedBlue,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(gapSm))
                if (isTv && !isSearchEditing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .focusRequester(searchTriggerFocus)
                            .tvFocusHighlight(RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A1D47))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { isSearchEditing = true }
                            .padding(start = 12.dp, end = if (searchQuery.isNotEmpty()) 2.dp else 12.dp)
                            .testTag("tv_mp3_search_input"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = TextCyanLabel,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = searchQuery.ifBlank { stringResource(R.string.tv_mp3_search_hint) },
                            color = if (searchQuery.isNotBlank()) TextWhiteDigit else TextMutedBlue.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    restoreSearchTriggerFocus = true
                                },
                                modifier = Modifier.tvFocusHighlight(CircleShape),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.tv_keypad_clear),
                                    tint = TextMutedBlue,
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.tv_mp3_search_hint),
                                color = TextMutedBlue.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = TextCyanLabel, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.tvFocusHighlight(CircleShape),
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.tv_keypad_clear), tint = TextMutedBlue)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                searchKeyboardController?.hide()
                                if (!searchFocusManager.moveFocus(FocusDirection.Down)) {
                                    searchFocusManager.moveFocus(FocusDirection.Next)
                                }
                                if (isTv) isSearchEditing = false
                            },
                        ),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldRank,
                            unfocusedBorderColor = HudBorderCyan.copy(alpha = 0.45f),
                            focusedTextColor = TextWhiteDigit,
                            unfocusedTextColor = TextWhiteDigit,
                            focusedContainerColor = Color(0xFF0A1D47),
                            unfocusedContainerColor = Color(0xFF0A1D47),
                            cursorColor = GoldRank,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchInputFocus)
                            .onFocusChanged { focusState ->
                                if (isTv && isSearchEditing && focusState.isFocused) {
                                    searchKeyboardController?.show()
                                    runCatching { imm?.showSoftInput(hostView, InputMethodManager.SHOW_IMPLICIT) }
                                }
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type != KeyEventType.KeyDown) {
                                    false
                                } else {
                                    when (keyEvent.key) {
                                        Key.DirectionDown -> {
                                            searchKeyboardController?.hide()
                                            if (!searchFocusManager.moveFocus(FocusDirection.Down)) {
                                                searchFocusManager.moveFocus(FocusDirection.Next)
                                            }
                                            if (isTv) isSearchEditing = false
                                            true
                                        }
                                        Key.DirectionUp -> {
                                            searchKeyboardController?.hide()
                                            if (!searchFocusManager.moveFocus(FocusDirection.Up)) {
                                                searchFocusManager.moveFocus(FocusDirection.Previous)
                                            }
                                            if (isTv) isSearchEditing = false
                                            true
                                        }
                                        else -> false
                                    }
                                }
                            }
                            .testTag("tv_mp3_search_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(gapMd))

            when {
                !hasPermission -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1D47))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (permissionRequestedOnce) R.string.tv_mp3_permission_denied
                                else R.string.tv_mp3_permission_prompt,
                            ),
                            color = if (permissionRequestedOnce) ErrorCoral else TextWhiteDigit,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = { permissionLauncher.launch(permission) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color(0xFF041736),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .focusRequester(initialFocus)
                                .tvFocusHighlight(RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(PauseCyan, HudBorderBright, PauseBlue)))
                                .testTag("tv_mp3_grant_permission_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.tv_mp3_grant_permission),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                isScanning -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 96.dp, max = 200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = TextCyanLabel)
                            Text(stringResource(R.string.tv_mp3_scanning), color = TextMutedBlue, fontSize = 12.sp)
                        }
                    }
                }
                activeTab == BrowserTab.FOLDERS -> {
                    val activeDir = currentDir
                    if (activeDir != null) {
                        Text(
                            text = activeDir.absolutePath,
                            color = TextCyanLabel,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = if (isCompact) 320.dp else 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (activeDir == null) {
                            itemsIndexed(storageRoots, key = { _, root -> root.file.absolutePath }) { idx, root ->
                                FolderRow(
                                    label = root.label,
                                    sub = root.file.absolutePath,
                                    isUp = false,
                                    modifier = if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier,
                                    onClick = { currentDir = root.file },
                                )
                            }
                        } else {
                            item(key = "__up__") {
                                FolderRow(
                                    label = stringResource(R.string.tv_mp3_folder_up),
                                    sub = "",
                                    isUp = true,
                                    modifier = Modifier.focusRequester(initialFocus),
                                    onClick = {
                                        val activeKey = safeCanonicalPath(activeDir)
                                        val isAtRoot = storageRoots.any { safeCanonicalPath(it.file) == activeKey }
                                        currentDir = if (isAtRoot) {
                                            if (storageRoots.size > 1) null else activeDir
                                        } else {
                                            activeDir.parentFile
                                        }
                                    },
                                )
                            }
                            itemsIndexed(dirSubfolders, key = { _, f -> f.absolutePath }) { _, folder ->
                                FolderRow(
                                    label = folder.name,
                                    sub = "",
                                    isUp = false,
                                    onClick = { currentDir = folder },
                                )
                            }
                            itemsIndexed(dirAudioFiles, key = { idx, item -> "${item.uri}|${item.absolutePath}|$idx" }) { idx, item ->
                                val itemKey = item.uri.toString()
                                val isSelected = itemKey in selectedKeySet
                                val inPlaylist = isAlreadyInPlaylist(item)
                                AudioFileSelectableRow(
                                    item = item,
                                    isSelected = isSelected,
                                    alreadyInPlaylist = inPlaylist,
                                    canSelectMore = selectedEntries.size < remainingSlots,
                                    testTag = "tv_folder_audio_$idx",
                                    onToggle = {
                                        if (inPlaylist) return@AudioFileSelectableRow
                                        if (isSelected) {
                                            selectedEntries.removeAll { it.uri.toString() == itemKey }
                                        } else if (selectedEntries.size < remainingSlots) {
                                            selectedEntries.add(SelectedAudioEntry(item.uri, item.displayName))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                filteredAllFiles.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 88.dp, max = 160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1D47))
                            .border(1.dp, HudBorderCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(
                                if (files.isEmpty()) R.string.tv_mp3_empty_hint else R.string.tv_mp3_filter_empty,
                            ),
                            color = TextMutedBlue,
                            textAlign = TextAlign.Center,
                            fontSize = 12.sp,
                            modifier = Modifier.focusRequester(initialFocus),
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = if (isCompact) 320.dp else 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(filteredAllFiles, key = { idx, item -> "${item.uri}|${item.absolutePath}|$idx" }) { idx, item ->
                            val itemKey = item.uri.toString()
                            val isSelected = itemKey in selectedKeySet
                            val inPlaylist = isAlreadyInPlaylist(item)
                            AudioFileSelectableRow(
                                item = item,
                                isSelected = isSelected,
                                alreadyInPlaylist = inPlaylist,
                                canSelectMore = selectedEntries.size < remainingSlots,
                                testTag = "tv_mp3_item_$idx",
                                modifier = if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier,
                                onToggle = {
                                    if (inPlaylist) return@AudioFileSelectableRow
                                    if (isSelected) {
                                        selectedEntries.removeAll { it.uri.toString() == itemKey }
                                    } else if (selectedEntries.size < remainingSlots) {
                                        selectedEntries.add(SelectedAudioEntry(item.uri, item.displayName))
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(gapFooter))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HudBorderCyan.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(0.40f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .testTag("tv_mp3_cancel_button"),
                ) {
                    Text(
                        stringResource(R.string.tv_mp3_cancel),
                        color = TextMutedBlue,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val canAdd = selectedEntries.isNotEmpty()
                Button(
                    onClick = { onAddSelected(selectedEntries.toList()) },
                    enabled = canAdd,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color(0xFF172D5A),
                        contentColor = Color(0xFF041736),
                        disabledContentColor = TextMutedBlue.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .weight(0.60f)
                        .height(48.dp)
                        .tvFocusHighlight(RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .then(
                            if (canAdd) {
                                Modifier.background(Brush.horizontalGradient(listOf(PauseCyan, HudBorderBright, PauseBlue)))
                            } else {
                                Modifier
                            },
                        )
                        .testTag("tv_mp3_confirm_add_button"),
                ) {
                    Text(
                        text = stringResource(R.string.tv_mp3_add_selected, selectedEntries.size),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun FolderRow(
    label: String,
    sub: String,
    isUp: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A1D47))
            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isUp) Icons.Filled.ArrowUpward else Icons.Filled.Folder,
            contentDescription = null,
            tint = if (isUp) TextCyanLabel else GoldRank,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = TextWhiteDigit,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    color = TextMutedBlue,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AudioFileSelectableRow(
    item: LocalMp3Item,
    isSelected: Boolean,
    alreadyInPlaylist: Boolean = false,
    canSelectMore: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !alreadyInPlaylist && (isSelected || canSelectMore)
    val formatBadge = item.displayName.substringAfterLast('.', "AUDIO").uppercase(Locale.ROOT).take(4)
    val metaParts = listOf(
        formatBadge,
        item.folderName,
        formatDurationShort(item.durationMs),
        formatFileSizeShort(item.sizeBytes),
    ).filter { it.isNotBlank() }.joinToString(" • ")

    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusHighlight(RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isSelected -> Color(0xFF194284)
                    alreadyInPlaylist -> Color(0xFF0A1634)
                    else -> Color(0xFF0A1D47)
                },
            )
            .border(1.dp, HudBorderCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> SuccessGreen
                        alreadyInPlaylist -> GoldRank.copy(alpha = 0.22f)
                        else -> Color(0xFF142D61)
                    },
                )
                .border(
                    1.dp,
                    when {
                        isSelected -> SuccessGreen
                        alreadyInPlaylist -> GoldRank.copy(alpha = 0.7f)
                        else -> HudBorderCyan.copy(alpha = 0.6f)
                    },
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color(0xFF041D12),
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(
                    imageVector = if (alreadyInPlaylist) Icons.Filled.Check else Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = if (alreadyInPlaylist) GoldRank else TextCyanLabel,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                color = when {
                    isSelected -> SuccessGreen
                    alreadyInPlaylist -> TextMutedBlue.copy(alpha = 0.7f)
                    else -> TextWhiteDigit
                },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metaParts,
                color = TextMutedBlue,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (alreadyInPlaylist) {
            Text(
                text = stringResource(R.string.tv_mp3_already_added_badge),
                color = GoldRank,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(GoldRank.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}
