package com.istudio.demo

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.google.common.collect.ImmutableList

@UnstableApi
class DualProvider(private val context: Context) : MediaNotification.Provider {

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        val player = mediaSession.player
        val item = player.currentMediaItem
        val kind = item?.mediaMetadata?.extras?.getString(DualMediaService.EXTRA_KIND) ?: "audio"
        val isVideo = kind == "video"

        val isPlaying = player.playWhenReady && player.playbackState == Player.STATE_READY

        // System media icons (replace with your own drawables if desired)
        val playIcon = IconCompat.createWithResource(context, android.R.drawable.ic_media_play)
        val pauseIcon = IconCompat.createWithResource(context, android.R.drawable.ic_media_pause)
        val rewindIcon = IconCompat.createWithResource(context, android.R.drawable.ic_media_rew)
        val forwardIcon = IconCompat.createWithResource(context, android.R.drawable.ic_media_ff)

        val playPause = actionFactory.createMediaAction(
            mediaSession,
            if (isPlaying) pauseIcon else playIcon,
            if (isPlaying) "Pause" else "Play",
            Player.COMMAND_PLAY_PAUSE
        )
        val rewind = actionFactory.createMediaAction(
            mediaSession, rewindIcon, "Rewind", Player.COMMAND_SEEK_BACK
        )
        val forward = actionFactory.createMediaAction(
            mediaSession, forwardIcon, "Forward", Player.COMMAND_SEEK_FORWARD
        )

        val builder = NotificationCompat.Builder(
            context, if (isVideo) DualMediaService.CHANNEL_VIDEO else DualMediaService.CHANNEL_AUDIO
        )
            .setSmallIcon(
                if (isVideo) android.R.drawable.presence_video_online
                else android.R.drawable.ic_media_play
            )
            .setContentTitle(item?.mediaMetadata?.title ?: if (isVideo) "Video" else "Audio")
            .setContentText(item?.mediaMetadata?.artist ?: "Media3 sample")
            .setContentIntent(mediaSession.sessionActivity)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setLargeIcon(
                BitmapFactory.decodeResource(
                    context.resources,
                    android.R.drawable.sym_def_app_icon
                )
            )
            .setStyle(
                MediaStyleNotificationHelper.MediaStyle(mediaSession)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .addAction(rewind)
            .addAction(playPause)
            .addAction(forward)

        // Ensure only ONE notification is visible at a time
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (isVideo) nm.cancel(DualMediaService.NOTIF_ID_AUDIO) else nm.cancel(DualMediaService.NOTIF_ID_VIDEO)

        val notification: Notification = builder.build()
        val id = if (isVideo) DualMediaService.NOTIF_ID_VIDEO else DualMediaService.NOTIF_ID_AUDIO
        return MediaNotification(id, notification)
    }

    override fun handleCustomCommand(
        mediaSession: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean = false
}
