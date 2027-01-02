package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
import com.example.data.AudioPlaybackSource
import com.example.data.PlaylistPlayMode
import com.example.game.GameEvent
import com.example.game.LevelCurve
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Procedural real-time arcade synth music + sound effects engine.
 *
 * Background music seamlessly escalates as the player climbs from Level 1 to Level 99:
 * - Tempo climbs smoothly from 112 BPM to 188 BPM (+8 BPM urgency bump in danger mode).
 * - Layers progressively unlock across 6 musical tiers:
 *   Tier 1 (LV 1-14): Warm melody + soft bass pulse
 *   Tier 2 (LV 15-29): Crisp hi-hats + light snare backbeat
 *   Tier 3 (LV 30-49): Punchy kick + sparkling 16th-note arpeggio
 *   Tier 4 (LV 50-69): Driving saw bass + soaring harmony lead
 *   Tier 5 (LV 70-84): Energetic double-time synth stabs
 *   Tier 6 (LV 85-99): Full APEX overdrive dual-detuned lead & octave arps
 */
class DynamicAudioEngine {
    private val sampleRate = 22050
    private val twoPi = 2.0 * PI

    @Volatile
    private var running = false

    @Volatile
    private var playingMusic = false

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var sfxEnabled = true

    @Volatile
    private var musicVolume = 0.85f

    @Volatile
    private var sfxVolume = 0.85f

    @Volatile
    private var audioFocusDuckFactor = 1.0f

    @Volatile
    private var hasAudioFocus = true

    @Volatile
    private var pausedByAudioFocus = false

    @Volatile
    private var currentLevel = 1

    @Volatile
    private var isDanger = false

    @Volatile
    private var useCustomPlaylist = false

    @Volatile
    private var playMode: PlaylistPlayMode = PlaylistPlayMode.ORDER

    @Volatile
    private var customMusicActive = false

    @Volatile
    private var keepAwakeInBackground = false

    private val mediaLock = Any()
    private var appContext: Context? = null
    private var audioManager: AudioManager? = null
    private var powerManager: PowerManager? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focusRequest: AudioFocusRequest? = null
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioFocusDuckFactor = 1.0f
                hasAudioFocus = true
                pausedByAudioFocus = false
                synchronized(mediaLock) {
                    applyCustomPlayerVolumeLocked()
                    syncCustomPlayerStateLocked()
                }
                syncWakeLock()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioFocusDuckFactor = 0.25f
                synchronized(mediaLock) {
                    applyCustomPlayerVolumeLocked()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                pausedByAudioFocus = true
                synchronized(mediaLock) {
                    syncCustomPlayerStateLocked()
                }
                syncWakeLock()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                pausedByAudioFocus = false
                audioFocusDuckFactor = 1.0f
                synchronized(mediaLock) {
                    syncCustomPlayerStateLocked()
                }
                syncWakeLock()
                onAudioFocusLost?.invoke()
            }
        }
    }
    private var customPlayer: MediaPlayer? = null
    private var customPlayerPrepared = false
    private var preparedSourceKey: String? = null
    private var playlistSources: List<AudioPlaybackSource> = emptyList()
    private var currentTrackIndex = 0
    private val shuffleBag = mutableListOf<Int>()
    private val shuffleRng = Random(System.currentTimeMillis())
    private var onTrackChanged: ((Int) -> Unit)? = null
    private var onAudioFocusLost: (() -> Unit)? = null

    private var audioThread: Thread? = null
    private val activeSfx = CopyOnWriteArrayList<ActiveSfxVoice>()
    private val rng = Random(42)

    // Original upbeat minor-key arcade melody (MIDI note numbers, 0 = rest, 16th-note grid, 64 steps = 4 bars)
    private val melodyA = intArrayOf(
        76, 0, 76, 0, 71, 0, 72, 0, 74, 0, 74, 0, 72, 0, 71, 0,
        69, 0, 69, 0, 69, 0, 72, 0, 76, 0, 74, 0, 72, 0, 71, 0,
        71, 0, 71, 0, 72, 0, 74, 0, 76, 0, 76, 0, 72, 0, 69, 0,
        69, 0, 0, 0, 71, 0, 72, 0, 74, 0, 76, 0, 79, 0, 76, 0,
    )

    private val melodyB = intArrayOf(
        74, 0, 77, 0, 81, 0, 79, 0, 77, 0, 76, 0, 72, 0, 76, 0,
        74, 0, 72, 0, 71, 0, 71, 0, 72, 0, 74, 0, 76, 0, 76, 0,
        77, 0, 81, 0, 84, 0, 83, 0, 81, 0, 79, 0, 76, 0, 79, 0,
        74, 0, 76, 0, 74, 0, 72, 0, 71, 0, 69, 0, 69, 0, 0, 0,
    )

    // Bass root progression per 16th step (2 sections of 4 bars)
    private val bassA = intArrayOf(
        40, 0, 52, 0, 40, 0, 52, 0, 40, 0, 52, 0, 40, 0, 52, 0,
        45, 0, 57, 0, 45, 0, 57, 0, 45, 0, 57, 0, 45, 0, 57, 0,
        43, 0, 55, 0, 43, 0, 55, 0, 45, 0, 57, 0, 45, 0, 57, 0,
        45, 0, 57, 0, 43, 0, 55, 0, 40, 0, 52, 0, 40, 0, 52, 0,
    )

    private val bassB = intArrayOf(
        38, 0, 50, 0, 38, 0, 50, 0, 41, 0, 53, 0, 41, 0, 53, 0,
        40, 0, 52, 0, 40, 0, 52, 0, 45, 0, 57, 0, 45, 0, 57, 0,
        38, 0, 50, 0, 41, 0, 53, 0, 43, 0, 55, 0, 40, 0, 52, 0,
        38, 0, 50, 0, 40, 0, 52, 0, 45, 0, 57, 0, 45, 0, 0, 0,
    )

    // Chord arpeggio intervals (semitones above root) for energetic mid/late levels
    private val arpChordsA = arrayOf(
        intArrayOf(52, 55, 59, 64), // Em
        intArrayOf(57, 60, 64, 69), // Am
        intArrayOf(55, 59, 62, 67), // G
        intArrayOf(57, 60, 64, 71), // Am9
    )

    private val arpChordsB = arrayOf(
        intArrayOf(50, 53, 57, 62), // Dm
        intArrayOf(52, 56, 59, 64), // E
        intArrayOf(53, 57, 60, 65), // F
        intArrayOf(57, 60, 64, 69), // Am
    )

    fun setOnTrackChangedListener(listener: (Int) -> Unit) {
        onTrackChanged = listener
    }

    fun setOnAudioFocusLostListener(listener: () -> Unit) {
        onAudioFocusLost = listener
    }

    fun setKeepAwakeInBackground(enabled: Boolean) {
        keepAwakeInBackground = enabled
        syncWakeLock()
    }

    private fun syncWakeLock() {
        val shouldHold = keepAwakeInBackground && playingMusic && musicEnabled && hasAudioFocus && !customMusicActive
        try {
            if (shouldHold) {
                val pm = powerManager ?: return
                val lock = wakeLock ?: pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "NeonBlocks99:BackgroundMusic",
                ).apply {
                    setReferenceCounted(false)
                    wakeLock = this
                }
                if (!lock.isHeld) {
                    lock.acquire(2 * 60 * 60 * 1000L) // 2h safety cap
                }
            } else {
                releaseWakeLock()
            }
        } catch (_: Throwable) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Throwable) {
        }
    }

    fun start() {
        if (running) return
        running = true
        audioThread = Thread(::runAudioLoop, "NeonBlocksAudio").apply {
            priority = Thread.MAX_PRIORITY - 1
            isDaemon = true
            start()
        }
    }

    fun release() {
        running = false
        playingMusic = false
        keepAwakeInBackground = false
        abandonAudioFocus()
        releaseWakeLock()
        audioThread?.interrupt()
        audioThread = null
        activeSfx.clear()
        synchronized(mediaLock) {
            releaseCustomPlayerLocked()
            customMusicActive = false
        }
    }

    fun setMusicPlaying(active: Boolean) {
        if (playingMusic == active && (!active || hasAudioFocus)) {
            syncWakeLock()
            return
        }
        playingMusic = active
        if (active && musicEnabled) {
            requestAudioFocus()
        } else if (!active) {
            pausedByAudioFocus = false
        }
        synchronized(mediaLock) {
            syncCustomPlayerStateLocked()
        }
        syncWakeLock()
    }

    fun setPreferences(musicOn: Boolean, sfxOn: Boolean) {
        if (musicEnabled == musicOn && sfxEnabled == sfxOn) return
        musicEnabled = musicOn
        sfxEnabled = sfxOn
        if (musicOn && playingMusic) {
            requestAudioFocus()
        }
        synchronized(mediaLock) {
            syncCustomPlayerStateLocked()
        }
        syncWakeLock()
    }

    fun setVolumes(musicVol: Float, sfxVol: Float) {
        val m = musicVol.coerceIn(0f, 1f)
        val s = sfxVol.coerceIn(0f, 1f)
        if (musicVolume == m && sfxVolume == s) return
        musicVolume = m
        sfxVolume = s
        synchronized(mediaLock) {
            applyCustomPlayerVolumeLocked()
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                )
            }
            if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                hasAudioFocus = true
                audioFocusDuckFactor = 1.0f
                pausedByAudioFocus = false
            }
        } catch (_: Throwable) {
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        } catch (_: Throwable) {
        }
    }

    private fun applyCustomPlayerVolumeLocked() {
        val vol = (0.78f * musicVolume * audioFocusDuckFactor).coerceIn(0f, 1f)
        try {
            customPlayer?.setVolume(vol, vol)
        } catch (_: Throwable) {
        }
    }

    /**
     * Updates the ordered MP3 playlist and whether custom playlist playback is enabled.
     * Call from a background thread (e.g., Dispatchers.IO) because MediaPlayer.prepare() is synchronous.
     * All synth SFX remain completely unchanged regardless of this setting.
     */
    fun setRepeatSingleTrack(enabled: Boolean) {
        setPlayMode(if (enabled) PlaylistPlayMode.REPEAT_ONE else PlaylistPlayMode.ORDER)
    }

    fun attachContext(context: Context) {
        val app = context.applicationContext
        appContext = app
        audioManager = app.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        powerManager = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }

    fun setPlayMode(mode: PlaylistPlayMode) {
        synchronized(mediaLock) {
            playMode = mode
            shuffleBag.clear()
            try {
                customPlayer?.isLooping = (mode == PlaylistPlayMode.REPEAT_ONE) || (playlistSources.size == 1)
            } catch (_: Throwable) {
                // Safe ignore
            }
        }
    }

    fun selectTrack(index: Int) {
        synchronized(mediaLock) {
            if (playlistSources.isEmpty()) return
            val target = index.coerceIn(0, playlistSources.lastIndex)
            currentTrackIndex = target
            shuffleBag.remove(target)
            if (useCustomPlaylist) {
                prepareTrackLocked(startIndex = target, autoSkip = true)
            } else {
                onTrackChanged?.invoke(target)
            }
        }
    }

    fun skipToNextTrack() {
        synchronized(mediaLock) {
            if (playlistSources.isEmpty()) return
            val size = playlistSources.size
            val nextIdx = if (playMode == PlaylistPlayMode.SHUFFLE && size > 1) {
                pickNextShuffleIndexLocked(size, excludeIndex = currentTrackIndex)
            } else {
                (currentTrackIndex + 1).coerceAtLeast(0) % size
            }
            currentTrackIndex = nextIdx
            if (useCustomPlaylist) {
                prepareTrackLocked(startIndex = nextIdx, autoSkip = true)
            } else {
                onTrackChanged?.invoke(nextIdx)
            }
        }
    }

    fun skipToPreviousTrack() {
        synchronized(mediaLock) {
            if (playlistSources.isEmpty()) return
            val size = playlistSources.size
            val prevIdx = if (currentTrackIndex in 0 until size) {
                (currentTrackIndex - 1 + size) % size
            } else {
                0
            }
            currentTrackIndex = prevIdx
            shuffleBag.remove(prevIdx)
            if (useCustomPlaylist) {
                prepareTrackLocked(startIndex = prevIdx, autoSkip = true)
            } else {
                onTrackChanged?.invoke(prevIdx)
            }
        }
    }

    fun configurePlaylist(
        files: List<File>,
        usePlaylist: Boolean,
        resetToFirst: Boolean = false,
        repeatSingle: Boolean = playMode == PlaylistPlayMode.REPEAT_ONE,
        mode: PlaylistPlayMode? = null,
    ): Boolean = configurePlaylistSources(
        sources = files.filter { it.exists() && it.length() > 0L }.map { AudioPlaybackSource(key = it.absolutePath, file = it) },
        usePlaylist = usePlaylist,
        resetToFirst = resetToFirst,
        repeatSingle = repeatSingle,
        mode = mode,
    )

    fun configurePlaylistSources(
        sources: List<AudioPlaybackSource>,
        usePlaylist: Boolean,
        resetToFirst: Boolean = false,
        repeatSingle: Boolean = playMode == PlaylistPlayMode.REPEAT_ONE,
        mode: PlaylistPlayMode? = null,
    ): Boolean = synchronized(mediaLock) {
        val validSources = sources.filter { src ->
            (src.file != null && src.file.exists() && src.file.length() > 0L) || src.uri != null
        }
        playlistSources = validSources
        useCustomPlaylist = usePlaylist
        playMode = mode ?: if (repeatSingle) PlaylistPlayMode.REPEAT_ONE else playMode
        shuffleBag.clear()

        if (!usePlaylist || validSources.isEmpty()) {
            releaseCustomPlayerLocked()
            customMusicActive = false
            onTrackChanged?.invoke(-1)
            return@synchronized true
        }

        // If the currently prepared track is still in the reordered list and resetToFirst is false,
        // update currentTrackIndex smoothly without interrupting playback.
        val existingPreparedIndex = if (!resetToFirst && customPlayerPrepared && preparedSourceKey != null) {
            validSources.indexOfFirst { it.key == preparedSourceKey }
        } else {
            -1
        }
        if (existingPreparedIndex >= 0) {
            currentTrackIndex = existingPreparedIndex
            try {
                customPlayer?.isLooping = (playMode == PlaylistPlayMode.REPEAT_ONE) || validSources.size == 1
            } catch (_: Throwable) {
                // Safe ignore
            }
            customMusicActive = true
            syncCustomPlayerStateLocked()
            onTrackChanged?.invoke(existingPreparedIndex)
            return@synchronized true
        }

        val targetIndex = when {
            resetToFirst && playMode == PlaylistPlayMode.SHUFFLE && validSources.size > 1 ->
                pickNextShuffleIndexLocked(validSources.size, excludeIndex = -1)
            resetToFirst || currentTrackIndex !in validSources.indices -> 0
            else -> currentTrackIndex
        }
        prepareTrackLocked(startIndex = targetIndex, autoSkip = true)
    }

    fun restartMusicFromBeginning() {
        synchronized(mediaLock) {
            if (!useCustomPlaylist || playlistSources.isEmpty()) return
            val targetIdx = if (playMode != PlaylistPlayMode.ORDER && currentTrackIndex in playlistSources.indices) {
                currentTrackIndex
            } else if (playMode == PlaylistPlayMode.SHUFFLE && playlistSources.size > 1) {
                pickNextShuffleIndexLocked(playlistSources.size, excludeIndex = -1)
            } else {
                0
            }
            if (currentTrackIndex == targetIdx && customPlayerPrepared) {
                try {
                    customPlayer?.seekTo(0)
                    syncCustomPlayerStateLocked()
                } catch (_: Throwable) {
                    prepareTrackLocked(startIndex = targetIdx, autoSkip = true)
                }
            } else {
                prepareTrackLocked(startIndex = targetIdx, autoSkip = true)
            }
        }
    }

    private fun pickNextShuffleIndexLocked(size: Int, excludeIndex: Int): Int {
        if (size <= 1) return 0
        if (shuffleBag.isEmpty()) {
            shuffleBag.addAll(0 until size)
            shuffleBag.shuffle(shuffleRng)
            if (excludeIndex in 0 until size && shuffleBag.first() == excludeIndex && shuffleBag.size > 1) {
                val swapIdx = shuffleBag.lastIndex
                val tmp = shuffleBag[0]
                shuffleBag[0] = shuffleBag[swapIdx]
                shuffleBag[swapIdx] = tmp
            }
        }
        return shuffleBag.removeAt(0).coerceIn(0, size - 1)
    }

    private fun prepareTrackLocked(startIndex: Int, autoSkip: Boolean): Boolean {
        val list = playlistSources
        if (list.isEmpty() || !useCustomPlaylist) {
            releaseCustomPlayerLocked()
            customMusicActive = false
            onTrackChanged?.invoke(-1)
            return false
        }

        val attempts = if (autoSkip) list.size else 1
        for (offset in 0 until attempts) {
            val idx = (startIndex + offset) % list.size
            val source = list[idx]
            releaseCustomPlayerLocked()
            try {
                val player = MediaPlayer().apply {
                    appContext?.let { ctx ->
                        runCatching { setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK) }
                    }
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    when {
                        source.file != null -> setDataSource(source.file.absolutePath)
                        source.uri != null -> {
                            val ctx = appContext ?: throw IllegalStateException("Missing context")
                            setDataSource(ctx, source.uri)
                        }
                        else -> throw IllegalStateException("Empty audio source")
                    }
                    isLooping = (playMode == PlaylistPlayMode.REPEAT_ONE) || (list.size == 1)
                    val vol = (0.78f * musicVolume * audioFocusDuckFactor).coerceIn(0f, 1f)
                    setVolume(vol, vol)
                    setOnCompletionListener {
                        synchronized(mediaLock) {
                            if (!useCustomPlaylist || playlistSources.isEmpty()) return@synchronized
                            val nextIdx = when (playMode) {
                                PlaylistPlayMode.REPEAT_ONE ->
                                    if (currentTrackIndex in playlistSources.indices) currentTrackIndex else 0
                                PlaylistPlayMode.SHUFFLE ->
                                    pickNextShuffleIndexLocked(playlistSources.size, excludeIndex = currentTrackIndex)
                                PlaylistPlayMode.ORDER ->
                                    (currentTrackIndex + 1) % playlistSources.size
                            }
                            prepareTrackLocked(
                                startIndex = nextIdx,
                                autoSkip = playMode != PlaylistPlayMode.REPEAT_ONE,
                            )
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        synchronized(mediaLock) {
                            if (!useCustomPlaylist || playlistSources.size <= 1) {
                                releaseCustomPlayerLocked()
                                customMusicActive = false
                                onTrackChanged?.invoke(-1)
                            } else {
                                val nextIdx = (currentTrackIndex + 1) % playlistSources.size
                                prepareTrackLocked(startIndex = nextIdx, autoSkip = false)
                            }
                        }
                        true
                    }
                    prepare()
                }
                customPlayer = player
                customPlayerPrepared = true
                preparedSourceKey = source.key
                currentTrackIndex = idx
                customMusicActive = true
                syncCustomPlayerStateLocked()
                syncWakeLock()
                onTrackChanged?.invoke(idx)
                return true
            } catch (_: Throwable) {
                releaseCustomPlayerLocked()
            }
        }

        customMusicActive = false
        syncWakeLock()
        onTrackChanged?.invoke(-1)
        return false
    }

    private fun syncCustomPlayerStateLocked() {
        val player = customPlayer ?: return
        if (!customPlayerPrepared) return
        val shouldPlay = playingMusic && musicEnabled && useCustomPlaylist && customMusicActive && hasAudioFocus
        try {
            if (shouldPlay) {
                applyCustomPlayerVolumeLocked()
                if (!player.isPlaying) {
                    player.start()
                }
            } else {
                if (player.isPlaying) {
                    player.pause()
                }
            }
        } catch (_: Throwable) {
            // Safe guard against transient MediaPlayer state errors
        }
    }

    private fun releaseCustomPlayerLocked() {
        val player = customPlayer
        customPlayer = null
        customPlayerPrepared = false
        preparedSourceKey = null
        if (player != null) {
            try {
                if (player.isPlaying) player.stop()
            } catch (_: Throwable) {
                // Ignore
            }
            try {
                player.release()
            } catch (_: Throwable) {
                // Ignore
            }
        }
    }

    fun updateGameState(level: Int, danger: Boolean) {
        val clamped = level.coerceIn(1, 99)
        if (currentLevel != clamped) currentLevel = clamped
        if (isDanger != danger) isDanger = danger
    }

    fun playEvent(event: GameEvent) {
        if (!sfxEnabled) return
        when (event) {
            GameEvent.Move -> spawnSfx(SfxType.MOVE)
            GameEvent.Rotate -> spawnSfx(SfxType.ROTATE)
            GameEvent.SoftDrop -> spawnSfx(SfxType.SOFT_DROP)
            GameEvent.HardDrop -> spawnSfx(SfxType.HARD_DROP)
            GameEvent.Hold -> spawnSfx(SfxType.HOLD)
            GameEvent.Lock -> spawnSfx(SfxType.LOCK)
            is GameEvent.LineClear -> {
                spawnSfx(
                    when {
                        event.count >= 4 -> SfxType.TETRIS
                        event.count == 3 -> SfxType.CLEAR_3
                        event.count == 2 -> SfxType.CLEAR_2
                        else -> SfxType.CLEAR_1
                    },
                    combo = event.combo,
                )
            }
            is GameEvent.LevelUp -> spawnSfx(SfxType.LEVEL_UP)
            is GameEvent.StageClear -> spawnSfx(SfxType.VICTORY)
            is GameEvent.MilestoneReached -> spawnSfx(SfxType.VICTORY)
            GameEvent.StateChanged -> Unit
            GameEvent.GameOver -> spawnSfx(SfxType.GAME_OVER)
            GameEvent.Victory -> spawnSfx(SfxType.VICTORY)
        }
    }

    private fun spawnSfx(type: SfxType, combo: Int = 0) {
        if (activeSfx.size > 10) {
            activeSfx.removeAt(0)
        }
        val durationSec = when (type) {
            SfxType.MOVE -> 0.055f
            SfxType.ROTATE -> 0.085f
            SfxType.SOFT_DROP -> 0.045f
            SfxType.HARD_DROP -> 0.19f
            SfxType.HOLD -> 0.12f
            SfxType.LOCK -> 0.09f
            SfxType.CLEAR_1 -> 0.24f
            SfxType.CLEAR_2 -> 0.30f
            SfxType.CLEAR_3 -> 0.38f
            SfxType.TETRIS -> 0.56f
            SfxType.LEVEL_UP -> 0.62f
            SfxType.GAME_OVER -> 0.85f
            SfxType.VICTORY -> 1.15f
        }
        activeSfx.add(
            ActiveSfxVoice(
                type = type,
                totalSamples = (durationSec * sampleRate).toInt(),
                comboPitchBoost = (combo.coerceIn(0, 10) * 0.045f),
            ),
        )
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            return
        }

        try {
            track.play()
        } catch (_: Throwable) {
            track.release()
            return
        }

        val chunkSize = 512
        val buffer = ShortArray(chunkSize)

        var stepSampleCounter = 0.0
        var stepIndex = 0
        var sectionIndex = 0

        // Oscillator phases
        var leadPhase = 0.0
        var lead2Phase = 0.0
        var harmonyPhase = 0.0
        var bassPhase = 0.0
        var arpPhase = 0.0
        var kickPhase = 0.0

        var leadNote = 0
        var harmonyNote = 0
        var bassNote = 0
        var arpNote = 0
        var leadEnv = 0.0
        var bassEnv = 0.0
        var arpEnv = 0.0
        var kickEnv = 0.0
        var snareEnv = 0.0
        var hatEnv = 0.0
        var prevSample = 0.0

        while (running) {
            val musicActive = playingMusic && musicEnabled && !customMusicActive && hasAudioFocus && musicVolume > 0.001f
            val mVol = musicVolume * audioFocusDuckFactor
            val sVol = if (sfxEnabled) sfxVolume else 0f
            val level = currentLevel
            val tier = LevelCurve.musicTier(level)
            val bpm = LevelCurve.musicBpm(level, isDanger)
            val samplesPerStep = sampleRate * 60.0 / bpm / 4.0 // 16th-note resolution

            for (i in 0 until chunkSize) {
                var mix = 0.0

                if (musicActive) {
                    if (stepSampleCounter <= 0.0) {
                        stepSampleCounter += samplesPerStep
                        val useB = sectionIndex % 2 == 1
                        val melodyArr = if (useB) melodyB else melodyA
                        val bassArr = if (useB) bassB else bassA
                        val bar = (stepIndex / 16) % 4
                        val arpArr = (if (useB) arpChordsB else arpChordsA)[bar]

                        val nextMel = melodyArr[stepIndex]
                        if (nextMel > 0) {
                            leadNote = nextMel + if (isDanger) 1 else 0
                            harmonyNote = leadNote + when {
                                tier >= 6 -> 12 // blazing octave lead
                                tier >= 4 -> 7  // heroic fifth harmony
                                else -> 0
                            }
                            leadEnv = 1.0
                        }

                        val nextBass = bassArr[stepIndex]
                        if (nextBass > 0) {
                            bassNote = nextBass + if (isDanger) 1 else 0
                            bassEnv = 1.0
                        } else if (tier >= 4 && stepIndex % 2 == 0) {
                            bassNote = (bassArr[(stepIndex / 2) * 2].takeIf { it > 0 } ?: bassNote)
                            bassEnv = 0.65
                        }

                        // Sparkling arpeggio layer starts at Tier 3 (LV 30+)
                        if (tier >= 3) {
                            val arpIdx = (stepIndex + bar) % arpArr.size
                            arpNote = arpArr[arpIdx] + (if (tier >= 5) 12 else 0) + (if (isDanger) 1 else 0)
                            arpEnv = 1.0
                        }

                        // Percussion progressively escalates with level tier
                        val beatPos = stepIndex % 16
                        if (tier >= 3 && (beatPos == 0 || beatPos == 4 || beatPos == 8 || beatPos == 12)) {
                            kickEnv = 1.0
                            kickPhase = 0.0
                        } else if (tier >= 5 && beatPos == 14) {
                            kickEnv = 0.78
                            kickPhase = 0.0
                        }
                        if (tier >= 2 && (beatPos == 4 || beatPos == 12)) {
                            snareEnv = if (tier >= 4) 1.0 else 0.65
                        }
                        if (tier >= 2 && beatPos % 2 == 0) {
                            hatEnv = if (beatPos % 4 == 2) 0.85 else 0.35
                        } else if (tier >= 5) {
                            hatEnv = 0.45
                        }

                        stepIndex++
                        if (stepIndex >= 64) {
                            stepIndex = 0
                            sectionIndex++
                        }
                    }
                    stepSampleCounter -= 1.0

                    // Lead synth
                    if (leadNote > 0 && leadEnv > 0.002) {
                        val freq = midiToHz(leadNote)
                        leadPhase += freq / sampleRate
                        lead2Phase += (freq * if (tier >= 6) 1.006 else 1.003) / sampleRate
                        var lSig = pulseWave(leadPhase, if (tier >= 4) 0.35 else 0.5) * 0.6 +
                            triangleWave(lead2Phase) * 0.4
                        if (tier >= 4 && harmonyNote > 0) {
                            harmonyPhase += midiToHz(harmonyNote) / sampleRate
                            lSig += triangleWave(harmonyPhase) * 0.36
                        }
                        mix += lSig * leadEnv * (0.20 + tier * 0.014)
                        leadEnv *= if (tier >= 4) 0.9993 else 0.9989
                    }

                    // Bass synth
                    if (bassNote > 0 && bassEnv > 0.002) {
                        val bFreq = midiToHz(bassNote)
                        bassPhase += bFreq / sampleRate
                        val bSig = if (tier >= 4) {
                            sawWave(bassPhase) * 0.55 + sin(twoPi * bassPhase) * 0.45
                        } else {
                            triangleWave(bassPhase) * 0.7 + sin(twoPi * bassPhase) * 0.3
                        }
                        mix += bSig * bassEnv * (0.22 + tier * 0.012)
                        bassEnv *= 0.9988
                    }

                    // Arpeggio synth (LV 30+)
                    if (tier >= 3 && arpNote > 0 && arpEnv > 0.002) {
                        arpPhase += midiToHz(arpNote) / sampleRate
                        val aSig = pulseWave(arpPhase, 0.25)
                        mix += aSig * arpEnv * (0.075 + (tier - 2) * 0.015)
                        arpEnv *= 0.9978
                    }

                    // Kick drum (LV 30+)
                    if (kickEnv > 0.003) {
                        val kFreq = 46.0 + 135.0 * kickEnv.pow(2.2)
                        kickPhase += kFreq / sampleRate
                        mix += sin(twoPi * kickPhase) * kickEnv * (0.26 + tier * 0.018)
                        kickEnv *= 0.9966
                    }

                    // Snare drum (LV 15+)
                    if (snareEnv > 0.003) {
                        val noise = rng.nextDouble() * 2.0 - 1.0
                        mix += noise * snareEnv * 0.14
                        snareEnv *= 0.9942
                    }

                    // Hi-hat (LV 15+)
                    if (hatEnv > 0.003) {
                        val noise = rng.nextDouble() * 2.0 - 1.0
                        mix += (noise - prevSample * 0.65) * hatEnv * 0.065
                        hatEnv *= 0.985
                    }
                }

                // Mix active SFX voices seamlessly on top
                var sfxMix = 0.0
                for (voice in activeSfx) {
                    val sample = renderSfxSample(voice)
                    sfxMix += sample
                    voice.pos++
                    if (voice.pos >= voice.totalSamples) {
                        activeSfx.remove(voice)
                    }
                }

                // Gentle low-pass smoothing + soft saturation so audio is crisp and never clips
                val combined = (mix * 0.72 * mVol + sfxMix * 0.85 * sVol)
                val smoothed = prevSample * 0.18 + combined * 0.82
                prevSample = smoothed
                val shaped = tanh(smoothed * 1.15)
                buffer[i] = (shaped * Short.MAX_VALUE * 0.88).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            try {
                track.write(buffer, 0, chunkSize)
            } catch (_: Throwable) {
                break
            }
        }

        try {
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe teardown
        }
    }

    private fun renderSfxSample(voice: ActiveSfxVoice): Double {
        val t = voice.pos.toDouble() / sampleRate
        val p = voice.pos.toDouble() / voice.totalSamples.coerceAtLeast(1)
        val env = (1.0 - p).pow(1.45)

        return when (voice.type) {
            SfxType.MOVE -> {
                val freq = 340.0 + 180.0 * p
                sin(twoPi * freq * t) * exp(-p * 6.0) * 0.18
            }
            SfxType.ROTATE -> {
                val freq = 520.0 + 460.0 * p
                triangleWave(freq * t) * exp(-p * 5.0) * 0.24
            }
            SfxType.SOFT_DROP -> {
                val freq = 190.0 - 50.0 * p
                sin(twoPi * freq * t) * exp(-p * 7.0) * 0.12
            }
            SfxType.HARD_DROP -> {
                val thud = sin(twoPi * (145.0 * exp(-p * 4.5) + 42.0) * t) * exp(-p * 4.0) * 0.45
                val shimmer = triangleWave((920.0 - 420.0 * p) * t) * exp(-p * 5.5) * 0.16
                thud + shimmer
            }
            SfxType.HOLD -> {
                val freq = if (p < 0.45) 440.0 else 660.0
                triangleWave(freq * t) * env * 0.24
            }
            SfxType.LOCK -> {
                sin(twoPi * (230.0 - 110.0 * p) * t) * exp(-p * 6.5) * 0.24
            }
            SfxType.CLEAR_1 -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)] * (1.0 + voice.comboPitchBoost)
                triangleWave(freq * t) * env * 0.34
            }
            SfxType.CLEAR_2 -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)] * (1.0 + voice.comboPitchBoost)
                pulseWave(freq * t, 0.35) * env * 0.30
            }
            SfxType.CLEAR_3 -> {
                val notes = doubleArrayOf(587.33, 739.99, 880.0, 1174.66)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)] * (1.0 + voice.comboPitchBoost)
                pulseWave(freq * t, 0.3) * env * 0.32 + triangleWave(freq * 1.5 * t) * env * 0.12
            }
            SfxType.TETRIS -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51, 1567.98)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)] * (1.0 + voice.comboPitchBoost * 0.5)
                (pulseWave(freq * t, 0.3) * 0.30 + sin(twoPi * freq * 0.5 * t) * 0.22) * env
            }
            SfxType.LEVEL_UP -> {
                val notes = doubleArrayOf(440.0, 554.37, 659.25, 880.0, 1108.73)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)]
                (pulseWave(freq * t, 0.35) * 0.28 + triangleWave(freq * 2.0 * t) * 0.14) * env
            }
            SfxType.GAME_OVER -> {
                val notes = doubleArrayOf(392.0, 369.99, 329.63, 293.66, 220.0)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)]
                sawWave(freq * t) * env * 0.26
            }
            SfxType.VICTORY -> {
                val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 783.99, 1046.5, 1318.51)
                val freq = notes[(p * notes.size).toInt().coerceAtMost(notes.lastIndex)]
                (pulseWave(freq * t, 0.35) * 0.28 + triangleWave(freq * 0.5 * t) * 0.20) * env
            }
        }
    }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun pulseWave(phase: Double, duty: Double): Double {
        val f = phase - phase.toInt()
        val wrapped = if (f < 0) f + 1.0 else f
        return if (wrapped < duty) 1.0 else -1.0
    }

    private fun triangleWave(phase: Double): Double {
        val f = phase - phase.toInt()
        val wrapped = if (f < 0) f + 1.0 else f
        return 4.0 * kotlin.math.abs(wrapped - 0.5) - 1.0
    }

    private fun sawWave(phase: Double): Double {
        val f = phase - phase.toInt()
        val wrapped = if (f < 0) f + 1.0 else f
        return 2.0 * wrapped - 1.0
    }

    private enum class SfxType {
        MOVE, ROTATE, SOFT_DROP, HARD_DROP, HOLD, LOCK,
        CLEAR_1, CLEAR_2, CLEAR_3, TETRIS, LEVEL_UP, GAME_OVER, VICTORY,
    }

    private class ActiveSfxVoice(
        val type: SfxType,
        val totalSamples: Int,
        val comboPitchBoost: Float,
        @Volatile var pos: Int = 0,
    )
}
