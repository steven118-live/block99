package com.example.ui.game

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.MAX_PLAYLIST_SIZE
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
)

private enum class BrowserTab { ALL_AUDIO, FOLDERS }

private fun audioReadPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun discoverStorageRoots(context: Context): List<File> {
    val roots = linkedMapOf<String, File>()
    try {
        val primary = Environment.getExternalStorageDirectory()
        if (primary != null && primary.exists() && primary.canRead()) {
            roots[primary.canonicalPath] = primary
        }
    } catch (_: Throwable) {
    }
    try {
        context.getExternalFilesDirs(null).forEach { dir ->
            val path = dir?.absolutePath ?: return@forEach
            val androidIdx = path.indexOf("/Android/data")
            if (androidIdx > 0) {
                val volRoot = File(path.substring(0, androidIdx))
                if (volRoot.exists() && volRoot.canRead()) {
                    roots[volRoot.canonicalPath] = volRoot
                }
            }
        }
    } catch (_: Throwable) {
    }
    return roots.values.toList()
}

private suspend fun scanLocalMp3Files(context: Context): List<LocalMp3Item> = withContext(Dispatchers.IO) {
    val results = mutableListOf<LocalMp3Item>()
    val seenKeys = mutableSetOf<String>()

    // 1. Scan MediaStore across all mounted volumes (internal storage, Music, Download, USB drives on Android TV)
    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.MIME_TYPE,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Audio.Media.DATA
        },
    )

    try {
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.Audio.Media.DISPLAY_NAME} COLLATE NOCASE ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            }

            while (cursor.moveToNext()) {
                val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                val name = (if (nameCol >= 0) cursor.getString(nameCol) else null)?.takeIf { it.isNotBlank() } ?: continue
                val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null)?.lowercase(Locale.ROOT).orEmpty()
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                if (!isSupportedAudioFile(name, mime) || size <= 0L) continue

                val rawPath = (if (pathCol >= 0) cursor.getString(pathCol) else null).orEmpty()
                val folder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    rawPath.trim('/').ifBlank { "Storage" }
                } else {
                    File(rawPath).parentFile?.name?.ifBlank { "Storage" } ?: "Storage"
                }
                val dedupeKey = "${name.lowercase(Locale.ROOT)}|$size"
                if (!seenKeys.add(dedupeKey)) continue

                val contentUri = ContentUris.withAppendedId(collection, id)
                val durationMs = if (durCol >= 0) cursor.getLong(durCol) else 0L
                results.add(
                    LocalMp3Item(
                        uri = contentUri,
                        displayName = name,
                        folderName = folder,
                        sizeBytes = size,
                        durationMs = durationMs,
                    ),
                )
            }
        }
    } catch (_: Throwable) {
    }

    // 2. Supplement with direct readable audio files in Music / Download across discovered storage volumes
    val extraDirs = buildList {
        add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC))
        add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
        discoverStorageRoots(context).forEach { root ->
            add(File(root, "Music"))
            add(File(root, "Download"))
        }
    }.filterNotNull()

    for (dir in extraDirs) {
        try {
            if (dir.exists() && dir.isDirectory && dir.canRead()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile && file.canRead() && file.length() > 0L &&
                        isSupportedAudioFile(file.name, "")
                    ) {
                        val dedupeKey = "${file.name.lowercase(Locale.ROOT)}|${file.length()}"
                        if (seenKeys.add(dedupeKey)) {
                            results.add(
                                LocalMp3Item(
                                    uri = Uri.fromFile(file),
                                    displayName = file.name,
                                    folderName = dir.name,
                                    sizeBytes = file.length(),
                                    durationMs = 0L,
                                ),
                            )
                        }
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    results.sortedBy { it.displayName.lowercase(Locale.ROOT) }
}

private fun listDirectoryContents(dir: File): Pair<List<File>, List<LocalMp3Item>> {
    val subDirs = mutableListOf<File>()
    val audioFiles = mutableListOf<LocalMp3Item>()
    try {
        dir.listFiles()?.forEach { entry ->
            if (entry.name.startsWith(".") || !entry.canRead()) return@forEach
            if (entry.isDirectory) {
                subDirs.add(entry)
            } else if (entry.isFile && entry.length() > 0L && isSupportedAudioFile(entry.name, "")) {
                audioFiles.add(
                    LocalMp3Item(
                        uri = Uri.fromFile(entry),
                        displayName = entry.name,
                        folderName = dir.name,
                        sizeBytes = entry.length(),
                        durationMs = 0L,
                    ),
                )
            }
        }
    } catch (_: Throwable) {
    }
    return Pair(
        subDirs.sortedBy { it.name.lowercase(Locale.ROOT) },
        audioFiles.sortedBy { it.displayName.lowercase(Locale.ROOT) },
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
    onAddSelected: (List<SelectedAudioEntry>) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val permission = remember { audioReadPermission() }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(BrowserTab.ALL_AUDIO) }
    var scanTrigger by remember { mutableIntStateOf(0) }
    var isScanning by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf<List<LocalMp3Item>>(emptyList()) }
    var storageRoots by remember { mutableStateOf<List<File>>(emptyList()) }
    var currentDir by remember { mutableStateOf<File?>(null) }
    var dirSubfolders by remember { mutableStateOf<List<File>>(emptyList()) }
    var dirAudioFiles by remember { mutableStateOf<List<LocalMp3Item>>(emptyList()) }
    val selectedEntries = remember { mutableStateListOf<SelectedAudioEntry>() }
    val remainingSlots = (MAX_PLAYLIST_SIZE - currentTrackCount).coerceAtLeast(0)
    val selectedKeySet = selectedEntries.map { it.uri.toString() }.toSet()
    val visibleAudioItems = if (activeTab == BrowserTab.FOLDERS) dirAudioFiles else files
    val allVisibleSelected = visibleAudioItems.isNotEmpty() &&
        visibleAudioItems.all { it.uri.toString() in selectedKeySet }

    val initialFocus = remember { FocusRequester() }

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
            files = scanLocalMp3Files(context)
            storageRoots = discoverStorageRoots(context)
            if (currentDir == null && storageRoots.size == 1) {
                currentDir = storageRoots.first()
            }
            isScanning = false
        }
    }

    LaunchedEffect(hasPermission, activeTab, currentDir, scanTrigger) {
        if (hasPermission && activeTab == BrowserTab.FOLDERS) {
            val dir = currentDir
            if (dir != null) {
                val (folders, audio) = withContext(Dispatchers.IO) { listDirectoryContents(dir) }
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
                val canToggleAll = hasPermission && !isScanning && visibleAudioItems.isNotEmpty() &&
                    (allVisibleSelected || selectedEntries.size < remainingSlots)
                OutlinedButton(
                    onClick = {
                        if (allVisibleSelected) {
                            val visibleSet = visibleAudioItems.map { it.uri.toString() }.toSet()
                            selectedEntries.removeAll { it.uri.toString() in visibleSet }
                        } else {
                            val existing = selectedEntries.map { it.uri.toString() }.toMutableSet()
                            for (item in visibleAudioItems) {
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
                            itemsIndexed(storageRoots, key = { _, f -> f.absolutePath }) { idx, root ->
                                FolderRow(
                                    label = root.name.ifBlank { root.absolutePath },
                                    sub = root.absolutePath,
                                    isUp = false,
                                    modifier = if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier,
                                    onClick = { currentDir = root },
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
                                        val isAtRoot = storageRoots.any { it.canonicalPath == activeDir.canonicalPath }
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
                            itemsIndexed(dirAudioFiles, key = { _, item -> item.uri.toString() }) { idx, item ->
                                val itemKey = item.uri.toString()
                                val isSelected = itemKey in selectedKeySet
                                AudioFileSelectableRow(
                                    item = item,
                                    isSelected = isSelected,
                                    canSelectMore = selectedEntries.size < remainingSlots,
                                    testTag = "tv_folder_audio_$idx",
                                    onToggle = {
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
                files.isEmpty() -> {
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
                            text = stringResource(R.string.tv_mp3_empty_hint),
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
                        itemsIndexed(files, key = { _, item -> item.uri.toString() }) { idx, item ->
                            val itemKey = item.uri.toString()
                            val isSelected = itemKey in selectedKeySet
                            AudioFileSelectableRow(
                                item = item,
                                isSelected = isSelected,
                                canSelectMore = selectedEntries.size < remainingSlots,
                                testTag = "tv_mp3_item_$idx",
                                modifier = if (idx == 0) Modifier.focusRequester(initialFocus) else Modifier,
                                onToggle = {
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
    canSelectMore: Boolean,
    testTag: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = isSelected || canSelectMore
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
            .background(if (isSelected) Color(0xFF194284) else Color(0xFF0A1D47))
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
                .background(if (isSelected) SuccessGreen else Color(0xFF142D61))
                .border(
                    1.dp,
                    if (isSelected) SuccessGreen else HudBorderCyan.copy(alpha = 0.6f),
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
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = TextCyanLabel,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName,
                color = if (isSelected) SuccessGreen else TextWhiteDigit,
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
    }
}
