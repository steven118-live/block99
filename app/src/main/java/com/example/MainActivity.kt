package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import java.util.Locale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CustomMusicStore
import com.example.data.GameAction
import com.example.data.GameDatabase
import com.example.data.GameKeyBindings
import com.example.data.GamePreferences
import com.example.data.GameSaveStore
import com.example.data.LeaderboardRepository
import com.example.game.GamePhase
import com.example.ui.game.GameBoardCanvas
import com.example.ui.game.GameHud
import com.example.ui.game.GameOverOverlay
import com.example.ui.game.GameViewModel
import com.example.ui.game.HexTechBackground
import com.example.ui.game.KeyBindingsEditorOverlay
import com.example.ui.game.LeaderboardOverlay
import com.example.ui.game.MilestoneScoreOverlay
import com.example.ui.game.MiniPieceCard
import com.example.ui.game.PauseOverlay
import com.example.ui.game.PlayerRosterEditorOverlay
import com.example.ui.game.PlaylistEditorOverlay
import com.example.ui.game.ReadyOverlay
import com.example.ui.game.SideLeftTouchControls
import com.example.ui.game.SideRightTouchControls
import com.example.ui.game.StageClearOverlay
import com.example.ui.game.TouchControls
import com.example.ui.game.TvControlsLegendCard
import com.example.ui.game.TvHudSidePanel
import com.example.ui.game.TvMp3BrowserOverlay
import com.example.ui.game.isTelevisionDevice
import com.example.ui.theme.NeonBlocks99Theme

class MainActivity : ComponentActivity() {
    private var gameplayKeyHandler: ((KeyEvent) -> Boolean)? = null
    private var keyCaptureHandler: ((Int?) -> Unit)? = null
    private var lastCapturedKeyCode: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
        )
        setContent {
            NeonBlocks99Theme {
                GameScreen(
                    onRegisterKeyHandler = { handler -> gameplayKeyHandler = handler },
                    onRegisterKeyCapture = { capture -> keyCaptureHandler = capture },
                )
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val activeCapture = keyCaptureHandler
        if (activeCapture != null) {
            if (event.keyCode in GameKeyBindings.RESERVED_SYSTEM_KEYS) {
                return super.dispatchKeyEvent(event)
            }
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                lastCapturedKeyCode = event.keyCode
                if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                    activeCapture(null)
                } else {
                    activeCapture(event.keyCode)
                }
                return true
            }
            if (event.action == KeyEvent.ACTION_UP && lastCapturedKeyCode == event.keyCode) {
                lastCapturedKeyCode = null
                return true
            }
            return true
        }
        // Swallow orphan ACTION_UP right after a key was captured so clickable rows don't re-trigger listening mode
        if (event.action == KeyEvent.ACTION_UP && lastCapturedKeyCode == event.keyCode) {
            lastCapturedKeyCode = null
            return true
        }
        if (gameplayKeyHandler?.invoke(event) == true) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun GameScreen(
    onRegisterKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onRegisterKeyCapture: (((Int?) -> Unit)?) -> Unit,
) {
    val vm: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = GameDatabase.getInstance(app.applicationContext)
                GameViewModel(
                    repository = LeaderboardRepository(db.scoreDao()),
                    preferences = GamePreferences(app.applicationContext),
                    saveStore = GameSaveStore(app.applicationContext),
                    customMusicStore = CustomMusicStore(app.applicationContext),
                )
            }
        },
    )

    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedStageTarget by vm.selectedStageTarget.collectAsStateWithLifecycle()
    val singleSpeedUpEnabled by vm.singleSpeedUpEnabled.collectAsStateWithLifecycle()
    val singleSpeedStepLines by vm.singleSpeedStepLines.collectAsStateWithLifecycle()
    val milestonePopupEnabled by vm.milestonePopupEnabled.collectAsStateWithLifecycle()
    val bonusModeEnabled by vm.bonusModeEnabled.collectAsStateWithLifecycle()
    val selectedStartLevel by vm.selectedStartLevel.collectAsStateWithLifecycle()
    val savedGame by vm.savedGame.collectAsStateWithLifecycle()
    val savedPlayerNames by vm.savedPlayerNames.collectAsStateWithLifecycle()
    val showLeaderboard by vm.showLeaderboard.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val saveStatus by vm.saveStatus.collectAsStateWithLifecycle()
    val customMusicNotice by vm.customMusicNotice.collectAsStateWithLifecycle()
    val playlist by vm.playlist.collectAsStateWithLifecycle()
    val unavailableTrackIds by vm.unavailableTrackIds.collectAsStateWithLifecycle()
    val currentTrackIndex by vm.currentTrackIndex.collectAsStateWithLifecycle()
    val isHomeMusicPlaying by vm.isHomeMusicPlaying.collectAsStateWithLifecycle()
    val currentTrackName = playlist.getOrNull(currentTrackIndex)?.displayName.orEmpty()
    val showPlaylistEditor by vm.showPlaylistEditor.collectAsStateWithLifecycle()
    val showPlayerRosterEditor by vm.showPlayerRosterEditor.collectAsStateWithLifecycle()
    val showKeyBindingsEditor by vm.showKeyBindingsEditor.collectAsStateWithLifecycle()
    val playerRosterNotice by vm.playerRosterNotice.collectAsStateWithLifecycle()

    val baseContext = LocalContext.current
    val isTv = remember(baseContext) { isTelevisionDevice(baseContext) }
    var showTvMp3Browser by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* Playback continues gracefully even if notification permission is denied */ }

    val handleToggleHomeMusicPlay: () -> Unit = {
        val willPlay = !isHomeMusicPlaying
        if (willPlay &&
            !isTv &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                baseContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        vm.toggleHomeMusicPreview()
    }

    // Open the built-in All Audio / Folder Browser on all platforms (Phone, Tablet, and Android TV)
    val launchMp3Picker: () -> Unit = {
        showTvMp3Browser = true
    }

    // Pause and persist game cleanly when app moves to background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> vm.pauseIfPlaying()
                Lifecycle.Event.ON_RESUME -> vm.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Monitor USB drive mount / unmount across TV and phone so playlist availability stays current
    DisposableEffect(baseContext, vm) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                vm.refreshPlaylistAvailability()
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
            ContextCompat.registerReceiver(baseContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose {
            runCatching { baseContext.unregisterReceiver(receiver) }
        }
    }

    val hasBlockingModal = showLeaderboard || showPlaylistEditor || showPlayerRosterEditor || showKeyBindingsEditor || showTvMp3Browser
    val anyOverlayOpen = hasBlockingModal || snapshot.phase != GamePhase.PLAYING
    val latestPhase by rememberUpdatedState(snapshot.phase)
    val latestHasBlockingModal by rememberUpdatedState(hasBlockingModal)
    val latestKeyBindings by rememberUpdatedState(settings.keyBindings)
    val keyRepeatScope = rememberCoroutineScope()
    val activeRepeatJob = remember { mutableStateOf<Job?>(null) }
    val activeRepeatKeyCode = remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(snapshot.phase, hasBlockingModal) {
        if (snapshot.phase != GamePhase.PLAYING || hasBlockingModal) {
            activeRepeatJob.value?.cancel()
            activeRepeatJob.value = null
            activeRepeatKeyCode.value = null
        }
    }

    // Register hardware key listener for Android TV remotes, D-pads, keyboards, and gamepads
    DisposableEffect(vm) {
        val stopRepeat: (Int?) -> Unit = { releasedKeyCode ->
            if (releasedKeyCode == null || activeRepeatKeyCode.value == releasedKeyCode) {
                activeRepeatJob.value?.cancel()
                activeRepeatJob.value = null
                activeRepeatKeyCode.value = null
            }
        }
        val startRepeat: (Int, GameAction) -> Unit = { keyCode, action ->
            stopRepeat(null)
            activeRepeatKeyCode.value = keyCode
            activeRepeatJob.value = keyRepeatScope.launch {
                // Responsive arcade DAS/ARR so holding TV remote D-pad glides smoothly
                delay(145L)
                val intervalMs = if (action == GameAction.SOFT_DROP) 42L else 52L
                while (isActive && latestPhase == GamePhase.PLAYING && !latestHasBlockingModal) {
                    when (action) {
                        GameAction.MOVE_LEFT -> vm.moveLeft()
                        GameAction.MOVE_RIGHT -> vm.moveRight()
                        GameAction.SOFT_DROP -> vm.softDrop()
                        else -> break
                    }
                    delay(intervalMs)
                }
            }
        }
        val handler: (KeyEvent) -> Boolean = { event ->
            val modalOpen = latestHasBlockingModal
            val phase = latestPhase
            if (event.action == KeyEvent.ACTION_UP) {
                stopRepeat(event.keyCode)
                false
            } else if (event.action != KeyEvent.ACTION_DOWN) {
                false
            } else {
                // Hardware media keys (TV remotes / headsets) work cleanly during gameplay or pause
                val mediaHandled = if (event.repeatCount == 0 && !modalOpen) {
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_NEXT -> {
                            vm.nextPlaylistTrack()
                            true
                        }
                        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                            vm.prevPlaylistTrack()
                            true
                        }
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                            when (phase) {
                                GamePhase.PLAYING -> {
                                    vm.pauseGame()
                                    true
                                }
                                GamePhase.PAUSED -> {
                                    vm.resumeGame()
                                    true
                                }
                                GamePhase.READY -> {
                                    vm.toggleHomeMusicPreview()
                                    true
                                }
                                else -> false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
                if (mediaHandled) {
                    true
                } else {
                    val action = latestKeyBindings.resolveAction(event.keyCode)
                    when {
                    !modalOpen && phase == GamePhase.PAUSED -> {
                        stopRepeat(null)
                        if (action == GameAction.PAUSE && event.repeatCount == 0) {
                            vm.resumeGame()
                            true
                        } else {
                            false
                        }
                    }
                    !modalOpen && phase == GamePhase.PLAYING -> when (action) {
                        GameAction.MOVE_LEFT -> {
                            if (event.repeatCount == 0) {
                                vm.moveLeft()
                                startRepeat(event.keyCode, GameAction.MOVE_LEFT)
                            }
                            true
                        }
                        GameAction.MOVE_RIGHT -> {
                            if (event.repeatCount == 0) {
                                vm.moveRight()
                                startRepeat(event.keyCode, GameAction.MOVE_RIGHT)
                            }
                            true
                        }
                        GameAction.SOFT_DROP -> {
                            if (event.repeatCount == 0) {
                                vm.softDrop()
                                startRepeat(event.keyCode, GameAction.SOFT_DROP)
                            }
                            true
                        }
                        GameAction.ROTATE -> {
                            if (event.repeatCount == 0) vm.rotate()
                            true
                        }
                        GameAction.HARD_DROP -> {
                            stopRepeat(null)
                            if (event.repeatCount == 0) vm.hardDrop()
                            true
                        }
                        GameAction.HOLD -> {
                            stopRepeat(null)
                            if (event.repeatCount == 0) vm.hold()
                            true
                        }
                        GameAction.PAUSE -> {
                            stopRepeat(null)
                            if (event.repeatCount == 0) vm.pauseGame()
                            true
                        }
                        null -> false
                    }
                    else -> false
                    }
                }
            }
        }
        onRegisterKeyHandler(handler)
        onDispose {
            stopRepeat(null)
            onRegisterKeyHandler(null)
        }
    }

    // Pressing the Android back button during active play pauses & saves
    BackHandler(enabled = snapshot.phase == GamePhase.PLAYING && !hasBlockingModal) {
        vm.pauseGame()
    }

    // Provide instant, flicker-free in-app locale switching while keeping Activity context unwrapped cleanly
    val baseConfig = LocalConfiguration.current
    val languageTag = settings.appLanguageTag
    val localizedContext = remember(baseContext, baseConfig, languageTag) {
        if (languageTag.isBlank()) {
            baseContext
        } else {
            val locale = Locale.forLanguageTag(languageTag)
            val newConfig = Configuration(baseConfig).apply {
                setLocale(locale)
                setLayoutDirection(locale)
            }
            val configCtx = baseContext.createConfigurationContext(newConfig)
            object : ContextWrapper(baseContext) {
                override fun getResources(): Resources = configCtx.resources
                override fun getAssets(): AssetManager = configCtx.assets
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalResources provides localizedContext.resources,
    ) {
        HexTechBackground(
            intensityPulse = snapshot.levelUpPulse,
            isDanger = snapshot.isDanger,
        ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
            contentAlignment = Alignment.Center,
        ) {
            val useWideLayout = isTv || (maxWidth > maxHeight && maxWidth >= 560.dp)
            val isLargeTabletLandscape = !isTv && maxWidth >= 840.dp && maxHeight >= 560.dp
            val isPortraitTablet = !useWideLayout && maxWidth >= 600.dp

            if (useWideLayout) {
                // Symmetric side widths keep the board dead-center on landscape tablets
                val touchSideWidth = if (isLargeTabletLandscape) 236.dp else 192.dp
                val touchEnabled = snapshot.phase == GamePhase.PLAYING && !hasBlockingModal

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (isTv) 28.dp else if (isLargeTabletLandscape) 18.dp else 12.dp,
                            vertical = if (isTv) 18.dp else if (isLargeTabletLandscape) 12.dp else 8.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(
                        space = if (isTv) 20.dp else if (isLargeTabletLandscape) 16.dp else 10.dp,
                        alignment = Alignment.CenterHorizontally,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isTv) {
                        // Android TV left HUD (unchanged, D-pad/remote focused)
                        TvHudSidePanel(
                            snapshot = snapshot,
                            musicEnabled = settings.musicEnabled,
                            sfxEnabled = settings.sfxEnabled,
                            useCustomPlaylist = settings.useCustomPlaylist,
                            playlistCount = playlist.size,
                            currentTrackIndex = currentTrackIndex,
                            onTogglePause = vm::togglePause,
                            onOpenLeaderboard = vm::openLeaderboard,
                            onToggleMusic = vm::toggleMusic,
                            onToggleSfx = vm::toggleSfx,
                            onHoldClick = if (snapshot.phase == GamePhase.PLAYING && !anyOverlayOpen) vm::hold else null,
                            interactive = !anyOverlayOpen,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(216.dp),
                        )
                    } else {
                        // Landscape tablet left column: compact HUD + anchored left-thumb controls
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(touchSideWidth),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            TvHudSidePanel(
                                snapshot = snapshot,
                                musicEnabled = settings.musicEnabled,
                                sfxEnabled = settings.sfxEnabled,
                                useCustomPlaylist = settings.useCustomPlaylist,
                                playlistCount = playlist.size,
                                currentTrackIndex = currentTrackIndex,
                                onTogglePause = vm::togglePause,
                                onOpenLeaderboard = vm::openLeaderboard,
                                onToggleMusic = vm::toggleMusic,
                                onToggleSfx = vm::toggleSfx,
                                onHoldClick = if (snapshot.phase == GamePhase.PLAYING) vm::hold else null,
                                compactForTouch = true,
                                showHoldCard = isLargeTabletLandscape,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                            SideLeftTouchControls(
                                enabled = touchEnabled,
                                onMoveLeft = vm::moveLeft,
                                onMoveRight = vm::moveRight,
                                onSoftDrop = vm::softDrop,
                                large = isLargeTabletLandscape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    GameBoardCanvas(
                        snapshot = snapshot,
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f, fill = false),
                        onTapRotate = vm::rotate,
                        onMoveLeft = vm::moveLeft,
                        onMoveRight = vm::moveRight,
                        onSoftDrop = vm::softDrop,
                        onHardDrop = vm::hardDrop,
                    )

                    if (isTv) {
                        // Android TV right panel: NEXT + remote/gamepad legend (unchanged)
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(188.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MiniPieceCard(
                                title = "NEXT",
                                pieces = snapshot.nextQueue.take(3),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            TvControlsLegendCard(keyBindings = settings.keyBindings)
                        }
                    } else {
                        // Landscape tablet right column: scrollable NEXT (+ HOLD on compact height) + anchored right-thumb controls
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(touchSideWidth),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                MiniPieceCard(
                                    title = "NEXT",
                                    pieces = snapshot.nextQueue.take(3),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (!isLargeTabletLandscape) {
                                    MiniPieceCard(
                                        title = "HOLD",
                                        pieces = listOf(snapshot.holdPiece),
                                        dimmed = !snapshot.canHold,
                                        onClick = if (snapshot.phase == GamePhase.PLAYING) vm::hold else null,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            SideRightTouchControls(
                                enabled = touchEnabled,
                                onRotate = vm::rotate,
                                onHardDrop = vm::hardDrop,
                                onHold = vm::hold,
                                large = isLargeTabletLandscape,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                // Portrait phone & portrait tablet layout
                val sideCardWidth = if (isPortraitTablet) 92.dp else 62.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (isPortraitTablet) 680.dp else 560.dp)
                        .padding(
                            horizontal = if (isPortraitTablet) 16.dp else 10.dp,
                            vertical = if (isPortraitTablet) 10.dp else 6.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    GameHud(
                        snapshot = snapshot,
                        musicEnabled = settings.musicEnabled,
                        sfxEnabled = settings.sfxEnabled,
                        useCustomPlaylist = settings.useCustomPlaylist,
                        playlistCount = playlist.size,
                        currentTrackIndex = currentTrackIndex,
                        onTogglePause = vm::togglePause,
                        onOpenLeaderboard = vm::openLeaderboard,
                        onToggleMusic = vm::toggleMusic,
                        onToggleSfx = vm::toggleSfx,
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            space = if (isPortraitTablet) 12.dp else 6.dp,
                            alignment = Alignment.CenterHorizontally,
                        ),
                        verticalAlignment = Alignment.Top,
                    ) {
                        MiniPieceCard(
                            title = "HOLD",
                            pieces = listOf(snapshot.holdPiece),
                            dimmed = !snapshot.canHold,
                            onClick = if (snapshot.phase == GamePhase.PLAYING) vm::hold else null,
                            modifier = Modifier.width(sideCardWidth),
                        )

                        GameBoardCanvas(
                            snapshot = snapshot,
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(1f, fill = false),
                            onTapRotate = vm::rotate,
                            onMoveLeft = vm::moveLeft,
                            onMoveRight = vm::moveRight,
                            onSoftDrop = vm::softDrop,
                            onHardDrop = vm::hardDrop,
                        )

                        MiniPieceCard(
                            title = "NEXT",
                            pieces = snapshot.nextQueue.take(3),
                            modifier = Modifier.width(sideCardWidth),
                        )
                    }

                    TouchControls(
                        enabled = snapshot.phase == GamePhase.PLAYING && !hasBlockingModal,
                        onMoveLeft = vm::moveLeft,
                        onMoveRight = vm::moveRight,
                        onSoftDrop = vm::softDrop,
                        onHardDrop = vm::hardDrop,
                        onRotate = vm::rotate,
                        onHold = vm::hold,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }

            when {
                showKeyBindingsEditor -> KeyBindingsEditorOverlay(
                    keyBindings = settings.keyBindings,
                    onBindKey = vm::updateKeyBinding,
                    onResetBindings = vm::resetKeyBindings,
                    onRegisterKeyCapture = onRegisterKeyCapture,
                    onDismiss = vm::closeKeyBindingsEditor,
                )
                showTvMp3Browser -> {
                    val existingUris = remember(playlist) {
                        playlist.mapNotNull { it.sourceUri.trim().lowercase(Locale.ROOT).takeIf(String::isNotEmpty) }.toSet()
                    }
                    val existingNames = remember(playlist) {
                        playlist.map { it.displayName.trim().lowercase(Locale.ROOT) }.toSet()
                    }
                    TvMp3BrowserOverlay(
                        currentTrackCount = playlist.size,
                        existingTrackUris = existingUris,
                        existingTrackNames = existingNames,
                        onAddSelected = { entries ->
                            showTvMp3Browser = false
                            if (entries.isNotEmpty()) {
                                vm.addPlaylistTracks(entries)
                            }
                        },
                        onDismiss = { showTvMp3Browser = false },
                    )
                }
                showPlayerRosterEditor -> PlayerRosterEditorOverlay(
                    currentPlayerName = settings.playerName,
                    roster = settings.playerRoster,
                    savedPlayerNames = savedPlayerNames,
                    notice = playerRosterNotice,
                    onSelectPlayer = vm::updatePlayerName,
                    onAddPlayer = vm::addPlayerToRoster,
                    onRenamePlayer = vm::renamePlayerInRoster,
                    onRemovePlayer = vm::removePlayerFromRoster,
                    onResetRoster = vm::resetPlayerRoster,
                    onDismiss = vm::closePlayerRosterEditor,
                )
                showPlaylistEditor -> PlaylistEditorOverlay(
                    tracks = playlist,
                    unavailableTrackIds = unavailableTrackIds,
                    currentTrackIndex = currentTrackIndex,
                    useCustomPlaylist = settings.useCustomPlaylist,
                    repeatSingleTrack = settings.repeatSingleTrack,
                    playlistPlayMode = settings.playMode,
                    notice = customMusicNotice,
                    onAddMp3 = launchMp3Picker,
                    onToggleRepeatSingle = vm::cyclePlaylistPlayMode,
                    onSelectTrack = vm::selectPlaylistTrack,
                    onMoveTrackUp = vm::movePlaylistTrackUp,
                    onMoveTrackDown = vm::movePlaylistTrackDown,
                    onRemoveTrack = vm::removePlaylistTrack,
                    onCleanUnavailable = vm::removeUnavailableTracks,
                    onResetPlaylist = vm::clearPlaylist,
                    onDismiss = vm::closePlaylistEditor,
                )
                showLeaderboard -> LeaderboardOverlay(
                    state = leaderboardState,
                    onClearAll = vm::clearLeaderboard,
                    onDismiss = vm::closeLeaderboard,
                )
                snapshot.phase == GamePhase.READY -> ReadyOverlay(
                    playerName = settings.playerName,
                    playerRoster = settings.playerRoster,
                    savedPlayerNames = savedPlayerNames,
                    selectedMode = selectedMode,
                    selectedStageTarget = selectedStageTarget,
                    singleSpeedUpEnabled = singleSpeedUpEnabled,
                    singleSpeedStepLines = singleSpeedStepLines,
                    milestonePopupEnabled = milestonePopupEnabled,
                    bonusModeEnabled = bonusModeEnabled,
                    selectedLevel = selectedStartLevel,
                    highestUnlockedLevel = vm.highestUnlockedLevel(),
                    bestScore = snapshot.bestScore,
                    savedGame = savedGame,
                    useCustomPlaylist = settings.useCustomPlaylist,
                    playlistCount = playlist.size,
                    currentTrackIndex = currentTrackIndex,
                    currentTrackName = currentTrackName,
                    unavailableCount = unavailableTrackIds.size,
                    musicVolume = settings.musicVolume,
                    sfxVolume = settings.sfxVolume,
                    onAdjustMusicVolume = vm::adjustMusicVolume,
                    onAdjustSfxVolume = vm::adjustSfxVolume,
                    onPrevTrack = vm::prevPlaylistTrack,
                    onNextTrack = vm::nextPlaylistTrack,
                    customMusicNotice = customMusicNotice,
                    selectedLanguageTag = settings.appLanguageTag,
                    onPlayerNameChange = vm::updatePlayerName,
                    onEditPlayerRoster = vm::openPlayerRosterEditor,
                    onSelectMode = vm::selectGameMode,
                    onSelectStageTarget = vm::selectStageTargetLines,
                    onToggleSingleSpeedUp = vm::setSingleSpeedUpEnabled,
                    onSelectSingleSpeedStep = vm::selectSingleSpeedStepLines,
                    onToggleMilestonePopup = vm::setMilestonePopupEnabled,
                    onToggleBonusMode = vm::setBonusModeEnabled,
                    onSelectLevel = vm::selectStartLevel,
                    onToggleUseCustomPlaylist = vm::setUseCustomPlaylist,
                    onEditPlaylist = vm::openPlaylistEditor,
                    onResumeSaved = vm::resumeSavedGame,
                    onStart = vm::startNewGame,
                    onResetAll = vm::resetAllProgressAndSettings,
                    onSelectLanguage = vm::setAppLanguageTag,
                    onOpenLeaderboard = vm::openLeaderboard,
                    keyBindings = settings.keyBindings,
                    onEditKeyBindings = vm::openKeyBindingsEditor,
                    repeatSingleTrack = settings.repeatSingleTrack,
                    playlistPlayMode = settings.playMode,
                    isHomeMusicPlaying = isHomeMusicPlaying,
                    onToggleHomeMusicPlay = handleToggleHomeMusicPlay,
                    onCyclePlayMode = vm::cyclePlaylistPlayMode,
                )
                snapshot.phase == GamePhase.STAGE_CLEAR -> StageClearOverlay(
                    snapshot = snapshot,
                    onNextStage = vm::continueToNextStage,
                    onReturnToTitle = vm::returnToTitle,
                )
                snapshot.phase == GamePhase.MILESTONE_SCORE -> MilestoneScoreOverlay(
                    snapshot = snapshot,
                    onContinue = vm::continueFromMilestone,
                    onReturnToTitle = vm::returnToTitle,
                )
                snapshot.phase == GamePhase.PAUSED -> PauseOverlay(
                    snapshot = snapshot,
                    musicEnabled = settings.musicEnabled,
                    sfxEnabled = settings.sfxEnabled,
                    useCustomPlaylist = settings.useCustomPlaylist,
                    playlistCount = playlist.size,
                    currentTrackIndex = currentTrackIndex,
                    currentTrackName = currentTrackName,
                    unavailableCount = unavailableTrackIds.size,
                    musicVolume = settings.musicVolume,
                    sfxVolume = settings.sfxVolume,
                    onAdjustMusicVolume = vm::adjustMusicVolume,
                    onAdjustSfxVolume = vm::adjustSfxVolume,
                    onPrevTrack = vm::prevPlaylistTrack,
                    onNextTrack = vm::nextPlaylistTrack,
                    customMusicNotice = customMusicNotice,
                    onResume = vm::resumeGame,
                    onRestart = vm::startNewGame,
                    onToggleMusic = vm::toggleMusic,
                    onToggleSfx = vm::toggleSfx,
                    onToggleUseCustomPlaylist = vm::setUseCustomPlaylist,
                    onEditPlaylist = vm::openPlaylistEditor,
                    onOpenLeaderboard = vm::openLeaderboard,
                    onReturnToTitle = vm::returnToTitle,
                    keyBindings = settings.keyBindings,
                    onEditKeyBindings = vm::openKeyBindingsEditor,
                    repeatSingleTrack = settings.repeatSingleTrack,
                    playlistPlayMode = settings.playMode,
                    onCyclePlayMode = vm::cyclePlaylistPlayMode,
                )
                snapshot.phase == GamePhase.GAME_OVER || snapshot.phase == GamePhase.VICTORY -> GameOverOverlay(
                    snapshot = snapshot,
                    saveStatus = saveStatus,
                    onPlayAgain = vm::startNewGame,
                    onReturnToTitle = vm::returnToTitle,
                    onOpenLeaderboard = vm::openLeaderboard,
                )
            }
        }
    }
    }
}
