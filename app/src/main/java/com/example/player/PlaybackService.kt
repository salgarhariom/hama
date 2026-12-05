package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class PlaybackService : MediaSessionService() {

  companion object {
    const val PLAYBACK_NOTIFICATION_CHANNEL_ID = "hama_media_playback_channel"
    const val PLAYBACK_NOTIFICATION_ID = 1001
  }

  internal var playerInstance: ExoPlayer? = null
    private set

  internal var mediaSessionInstance: MediaSession? = null
    private set

  internal var notificationProviderClassName: String? = null
    private set

  internal var sessionAvailablePlayerCommands: Player.Commands? = null
    private set

  private var mediaSession: MediaSession? = null

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()
    ensureLockscreenPlaybackChannel()

    val notificationProvider =
      DefaultMediaNotificationProvider.Builder(this)
        .setChannelId(PLAYBACK_NOTIFICATION_CHANNEL_ID)
        .setChannelName(R.string.playback_notification_channel_name)
        .setNotificationId(PLAYBACK_NOTIFICATION_ID)
        .build()
        .apply { setSmallIcon(R.drawable.ic_stat_media_playback) }
    notificationProviderClassName = notificationProvider::class.java.simpleName
    setMediaNotificationProvider(notificationProvider)

    val audioAttributes =
      AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    val extractorsFactory =
      DefaultExtractorsFactory().setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)

    val savedPlaybackMode = SharedPrefsAudioPlaybackModeStore(this).loadMode()

    val player =
      ExoPlayer.Builder(this)
        .setMediaSourceFactory(DefaultMediaSourceFactory(this, extractorsFactory))
        .setAudioAttributes(audioAttributes, true)
        .build()
        .apply {
          setWakeMode(C.WAKE_MODE_LOCAL)
          setHandleAudioBecomingNoisy(true)
          savedPlaybackMode.applyTo(this)
        }
    playerInstance = player

    val launchIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val sessionActivityPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val availablePlayerCommands =
      MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
        .addAll(
          Player.COMMAND_PLAY_PAUSE,
          Player.COMMAND_SEEK_TO_PREVIOUS,
          Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
          Player.COMMAND_SEEK_TO_NEXT,
          Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
          Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
          Player.COMMAND_SEEK_TO_MEDIA_ITEM,
          Player.COMMAND_SET_REPEAT_MODE,
          Player.COMMAND_SET_SHUFFLE_MODE,
          Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
          Player.COMMAND_GET_METADATA,
          Player.COMMAND_GET_TIMELINE,
        )
        .build()
    sessionAvailablePlayerCommands = availablePlayerCommands

    val session =
      MediaSession.Builder(this, player)
        .setSessionActivity(sessionActivityPendingIntent)
        .setCallback(
          object : MediaSession.Callback {
            override fun onConnect(
              session: MediaSession,
              controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult =
              MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
                .setAvailablePlayerCommands(availablePlayerCommands)
                .build()

            override fun onAddMediaItems(
              mediaSession: MediaSession,
              controller: MediaSession.ControllerInfo,
              mediaItems: MutableList<MediaItem>,
            ): ListenableFuture<MutableList<MediaItem>> {
              val resolved = mediaItems.map { resolveMediaItemForPlayback(it) }.toMutableList()
              return Futures.immediateFuture(resolved)
            }
          }
        )
        .build()
    mediaSession = session
    mediaSessionInstance = session
  }

  private fun ensureLockscreenPlaybackChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val notificationManager = getSystemService(NotificationManager::class.java) ?: return
      val channel =
        NotificationChannel(
          PLAYBACK_NOTIFICATION_CHANNEL_ID,
          getString(R.string.playback_notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        ).apply {
          description = getString(R.string.playback_notification_channel_description)
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          setShowBadge(false)
        }
      notificationManager.createNotificationChannel(channel)
    }
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
    mediaSession

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    if (player == null ||
      !player.playWhenReady ||
      player.mediaItemCount == 0 ||
      player.playbackState == Player.STATE_ENDED
    ) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    mediaSession?.run {
      player.release()
      release()
    }
    mediaSession = null
    mediaSessionInstance = null
    notificationProviderClassName = null
    sessionAvailablePlayerCommands = null
    playerInstance = null
    super.onDestroy()
  }
}
