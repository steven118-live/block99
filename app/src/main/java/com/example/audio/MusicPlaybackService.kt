package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PlaylistPlayMode

data class MusicNotificationState(
    val active: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val hasPrevNext: Boolean = false,
    val showPlayMode: Boolean = false,
    val playMode: PlaylistPlayMode = PlaylistPlayMode.ORDER,
)

interface MusicPlaybackCallbacks {
    fun onPlayPause()
    fun onPlay()
    fun onPause()
    fun onPrevious()
    fun onNext()
    fun onCyclePlayMode()
    fun onStop()
}

/**
 * Process-scoped bridge connecting [GameViewModel]'s live [DynamicAudioEngine]
 * to [MusicPlaybackService] so background playback, lock screen controls, and
 * notification actions control the exact same audio session without restarts.
 */
object MusicPlaybackController {
    internal const val ACTION_UPDATE = "com.example.action.MUSIC_UPDATE"
    internal const val ACTION_PLAY_PAUSE = "com.example.action.MUSIC_PLAY_PAUSE"
    internal const val ACTION_PREV = "com.example.action.MUSIC_PREV"
    internal const val ACTION_NEXT = "com.example.action.MUSIC_NEXT"
    internal const val ACTION_CYCLE_PLAY_MODE = "com.example.action.MUSIC_CYCLE_PLAY_MODE"
    internal const val ACTION_STOP = "com.example.action.MUSIC_STOP"

    @Volatile
    internal var callbacks: MusicPlaybackCallbacks? = null

    @Volatile
    var currentState: MusicNotificationState = MusicNotificationState()
        private set

    @Volatile
    internal var serviceRequested: Boolean = false

    fun setCallbacks(listener: MusicPlaybackCallbacks) {
        callbacks = listener
    }

    fun clearCallbacks(listener: MusicPlaybackCallbacks) {
        if (callbacks === listener) {
            callbacks = null
        }
    }

    fun updateStateOnly(state: MusicNotificationState) {
        currentState = state
    }

    fun startOrUpdate(context: Context, state: MusicNotificationState) {
        val prev = currentState
        currentState = state
        if (!state.active) {
            stop(context)
            return
        }
        val appContext = context.applicationContext
        val intent = Intent(appContext, MusicPlaybackService::class.java).apply {
            action = ACTION_UPDATE
        }
        try {
            when {
                state.isPlaying -> {
                    serviceRequested = true
                    ContextCompat.startForegroundService(appContext, intent)
                }
                prev.active && serviceRequested -> appContext.startService(intent)
                else -> return // Avoid spinning up an empty FGS just to render a paused card
            }
        } catch (_: Throwable) {
            runCatching { appContext.startService(intent) }
        }
    }

    fun stop(context: Context) {
        val hadService = serviceRequested || currentState.active
        currentState = MusicNotificationState(active = false, isPlaying = false)
        serviceRequested = false
        if (!hadService) return
        val appContext = context.applicationContext
        runCatching {
            appContext.stopService(Intent(appContext, MusicPlaybackService::class.java))
        }
    }
}

class MusicPlaybackService : Service() {

    private var mediaSession: MediaSession? = null
    private var notificationManager: NotificationManager? = null
    private var artworkBitmap: Bitmap? = null
    private var isInForeground = false
    private var hasPromotedForeground = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ensureNotificationChannel()
        artworkBitmap = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_emblem, bounds)
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 256) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_emblem, opts)
        }.getOrNull()
        setupMediaSession()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            MusicPlaybackController.ACTION_PLAY_PAUSE -> {
                MusicPlaybackController.callbacks?.onPlayPause()
                renderCurrentState()
            }
            MusicPlaybackController.ACTION_PREV -> {
                MusicPlaybackController.callbacks?.onPrevious()
                renderCurrentState()
            }
            MusicPlaybackController.ACTION_NEXT -> {
                MusicPlaybackController.callbacks?.onNext()
                renderCurrentState()
            }
            MusicPlaybackController.ACTION_CYCLE_PLAY_MODE -> {
                MusicPlaybackController.callbacks?.onCyclePlayMode()
                renderCurrentState()
            }
            MusicPlaybackController.ACTION_STOP -> {
                MusicPlaybackController.callbacks?.onStop()
                stopServiceCleanly()
                return START_NOT_STICKY
            }
            else -> {
                renderCurrentState()
            }
        }
        return if (MusicPlaybackController.currentState.active) START_STICKY else START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val state = MusicPlaybackController.currentState
        if (!state.active || !state.isPlaying) {
            MusicPlaybackController.callbacks?.onStop()
            stopServiceCleanly()
        }
    }

    override fun onDestroy() {
        teardownSessionAndNotification()
        artworkBitmap = null
        super.onDestroy()
    }

    private fun setupMediaSession() {
        if (mediaSession != null) return
        val session = MediaSession(this, "NeonBlocks99Music")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                MusicPlaybackController.callbacks?.onPlay()
                renderCurrentState()
            }

            override fun onPause() {
                MusicPlaybackController.callbacks?.onPause()
                renderCurrentState()
            }

            override fun onSkipToNext() {
                MusicPlaybackController.callbacks?.onNext()
                renderCurrentState()
            }

            override fun onSkipToPrevious() {
                MusicPlaybackController.callbacks?.onPrevious()
                renderCurrentState()
            }

            override fun onCustomAction(action: String, extras: Bundle?) {
                when (action) {
                    CUSTOM_ACTION_CYCLE_PLAY_MODE -> {
                        MusicPlaybackController.callbacks?.onCyclePlayMode()
                        renderCurrentState()
                    }
                    CUSTOM_ACTION_STOP -> {
                        MusicPlaybackController.callbacks?.onStop()
                        stopServiceCleanly()
                    }
                }
            }

            override fun onStop() {
                MusicPlaybackController.callbacks?.onStop()
                stopServiceCleanly()
            }
        })
        session.setSessionActivity(createContentIntent())
        // Activate the session only after metadata & playback state are populated in updateMediaSession()
        // so SystemUI never displays an empty "Media playback" placeholder page.
        mediaSession = session
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = notificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_music_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notif_music_channel_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    private fun renderCurrentState() {
        val state = MusicPlaybackController.currentState
        if (!state.active) {
            stopServiceCleanly()
            return
        }
        updateMediaSession(state)
        val notification = buildNotification(state)

        when {
            state.isPlaying -> {
                startForegroundSafe(notification)
            }
            isInForeground -> {
                // Keep the single MediaStyle card visible when paused so the user can resume or
                // switch play mode with one tap, while letting the OS release foreground priority.
                notificationManager?.notify(NOTIFICATION_ID, notification)
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                isInForeground = false
            }
            !hasPromotedForeground -> {
                startForegroundSafe(notification)
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                isInForeground = false
            }
            else -> {
                notificationManager?.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
            isInForeground = true
            hasPromotedForeground = true
        } catch (_: Throwable) {
            notificationManager?.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun teardownSessionAndNotification() {
        runCatching {
            mediaSession?.setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_NONE, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 0f)
                    .build(),
            )
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        isInForeground = false
        hasPromotedForeground = false
        MusicPlaybackController.serviceRequested = false
        runCatching {
            notificationManager?.cancel(NOTIFICATION_ID)
        }
    }

    private fun stopServiceCleanly() {
        teardownSessionAndNotification()
        stopSelf()
    }

    private fun playModeIconRes(mode: PlaylistPlayMode): Int = when (mode) {
        PlaylistPlayMode.ORDER -> R.drawable.ic_notif_repeat
        PlaylistPlayMode.REPEAT_ONE -> R.drawable.ic_notif_repeat_one
        PlaylistPlayMode.SHUFFLE -> R.drawable.ic_notif_shuffle
    }

    private fun playModeLabel(mode: PlaylistPlayMode): String = when (mode) {
        PlaylistPlayMode.ORDER -> getString(R.string.playlist_repeat_badge_all)
        PlaylistPlayMode.REPEAT_ONE -> getString(R.string.playlist_repeat_badge_one)
        PlaylistPlayMode.SHUFFLE -> getString(R.string.playlist_repeat_badge_shuffle)
    }

    private fun updateMediaSession(state: MusicNotificationState) {
        val session = mediaSession ?: return
        val title = state.title.ifBlank { getString(R.string.notif_music_default_title) }
        val subtitle = state.subtitle.ifBlank { getString(R.string.app_name) }

        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
            .putString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, subtitle)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, getString(R.string.app_name))
        artworkBitmap?.let { bmp ->
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, bmp)
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ART, bmp)
        }
        session.setMetadata(metadataBuilder.build())

        var actions = PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            if (state.isPlaying) PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY
        if (state.hasPrevNext) {
            actions = actions or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_SKIP_TO_NEXT
        }

        val stateBuilder = PlaybackState.Builder()
            .setActions(actions)
            .setState(
                if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN,
                if (state.isPlaying) 1.0f else 0.0f,
            )

        // Android 13+ SystemUI Media Player renders these custom actions directly inside the
        // notification shade & lock-screen card alongside Prev / Play-Pause / Next.
        if (state.showPlayMode) {
            stateBuilder.addCustomAction(
                PlaybackState.CustomAction.Builder(
                    CUSTOM_ACTION_CYCLE_PLAY_MODE,
                    playModeLabel(state.playMode),
                    playModeIconRes(state.playMode),
                ).build(),
            )
        }
        stateBuilder.addCustomAction(
            PlaybackState.CustomAction.Builder(
                CUSTOM_ACTION_STOP,
                getString(R.string.notif_music_stop),
                R.drawable.ic_notif_close,
            ).build(),
        )

        session.setPlaybackState(stateBuilder.build())
        if (!session.isActive) {
            session.isActive = true
        }
    }

    private fun buildNotification(state: MusicNotificationState): Notification {
        val title = state.title.ifBlank { getString(R.string.notif_music_default_title) }
        val subtitle = state.subtitle.ifBlank { getString(R.string.app_name) }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(
                this,
                if (state.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play,
            ),
            getString(if (state.isPlaying) R.string.cd_pause_music else R.string.cd_play_music),
            createServiceIntent(MusicPlaybackController.ACTION_PLAY_PAUSE, REQ_PLAY_PAUSE),
        ).build()

        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notif_close),
            getString(R.string.notif_music_stop),
            createServiceIntent(MusicPlaybackController.ACTION_STOP, REQ_STOP),
        ).build()

        val playModeAction = if (state.showPlayMode) {
            Notification.Action.Builder(
                Icon.createWithResource(this, playModeIconRes(state.playMode)),
                playModeLabel(state.playMode),
                createServiceIntent(MusicPlaybackController.ACTION_CYCLE_PLAY_MODE, REQ_PLAY_MODE),
            ).build()
        } else {
            null
        }

        val mediaStyle = Notification.MediaStyle()
        mediaSession?.sessionToken?.let { token ->
            mediaStyle.setMediaSession(token)
        }

        when {
            state.hasPrevNext && playModeAction != null -> {
                val prevAction = Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_notif_prev),
                    getString(R.string.cd_prev_track),
                    createServiceIntent(MusicPlaybackController.ACTION_PREV, REQ_PREV),
                ).build()
                val nextAction = Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_notif_next),
                    getString(R.string.cd_next_track),
                    createServiceIntent(MusicPlaybackController.ACTION_NEXT, REQ_NEXT),
                ).build()
                builder.addAction(playModeAction)
                builder.addAction(prevAction)
                builder.addAction(playPauseAction)
                builder.addAction(nextAction)
                builder.addAction(stopAction)
                mediaStyle.setShowActionsInCompactView(1, 2, 3)
            }
            state.hasPrevNext -> {
                val prevAction = Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_notif_prev),
                    getString(R.string.cd_prev_track),
                    createServiceIntent(MusicPlaybackController.ACTION_PREV, REQ_PREV),
                ).build()
                val nextAction = Notification.Action.Builder(
                    Icon.createWithResource(this, R.drawable.ic_notif_next),
                    getString(R.string.cd_next_track),
                    createServiceIntent(MusicPlaybackController.ACTION_NEXT, REQ_NEXT),
                ).build()
                builder.addAction(prevAction)
                builder.addAction(playPauseAction)
                builder.addAction(nextAction)
                builder.addAction(stopAction)
                mediaStyle.setShowActionsInCompactView(0, 1, 2)
            }
            playModeAction != null -> {
                builder.addAction(playModeAction)
                builder.addAction(playPauseAction)
                builder.addAction(stopAction)
                mediaStyle.setShowActionsInCompactView(0, 1, 2)
            }
            else -> {
                builder.addAction(playPauseAction)
                builder.addAction(stopAction)
                mediaStyle.setShowActionsInCompactView(0, 1)
            }
        }

        builder
            .setSmallIcon(R.drawable.ic_music_note_notif)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(createContentIntent())
            .setDeleteIntent(createServiceIntent(MusicPlaybackController.ACTION_STOP, REQ_DELETE))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setAutoCancel(false)
            .setOngoing(state.isPlaying)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setStyle(mediaStyle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }

        artworkBitmap?.let { builder.setLargeIcon(it) }

        return builder.build()
    }

    private fun createContentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQ_CONTENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createServiceIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val CHANNEL_ID = "music_playback"
        private const val NOTIFICATION_ID = 1001
        private const val REQ_CONTENT = 100
        private const val REQ_PREV = 101
        private const val REQ_PLAY_PAUSE = 102
        private const val REQ_NEXT = 103
        private const val REQ_STOP = 104
        private const val REQ_DELETE = 105
        private const val REQ_PLAY_MODE = 106
        private const val CUSTOM_ACTION_CYCLE_PLAY_MODE = "com.example.custom.CYCLE_PLAY_MODE"
        private const val CUSTOM_ACTION_STOP = "com.example.custom.STOP"
    }
}
