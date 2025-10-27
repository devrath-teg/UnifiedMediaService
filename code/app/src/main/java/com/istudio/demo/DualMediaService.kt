package com.istudio.demo

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class DualMediaService : MediaSessionService() {

    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private lateinit var notificationManager: NotificationManager

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createChannels()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(mainActivityPI())
            .setId("dual-session")
            .build()

        // Attach custom provider that switches the notification channel/ID by kind (audio/video).
        setMediaNotificationProvider(DualProvider(this))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession?.release()
        player.release()
        super.onDestroy()
    }

    private fun mainActivityPI(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audio = NotificationChannel(
                CHANNEL_AUDIO, "Audio playback", NotificationManager.IMPORTANCE_LOW
            )
            val video = NotificationChannel(
                CHANNEL_VIDEO, "Video playback", NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(audio)
            notificationManager.createNotificationChannel(video)
        }
    }

    companion object {
        const val CHANNEL_AUDIO = "audio_playback"
        const val CHANNEL_VIDEO = "video_playback"
        const val NOTIF_ID_AUDIO = 1001
        const val NOTIF_ID_VIDEO = 1002

        // Custom extra to label the item so the provider can switch
        const val EXTRA_KIND = "kind" // "audio" | "video"
    }
}
