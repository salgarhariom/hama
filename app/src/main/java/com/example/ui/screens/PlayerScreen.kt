package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.player.PlayableItem
import com.example.player.buildExoMediaItem
import com.example.player.inferFormatLabel

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  playlist: List<PlayableItem>,
  startIndex: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  playerOverride: Player? = null,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val isInspectionMode = LocalInspectionMode.current

  if (playlist.isEmpty()) {
    EmptyPlayerView(onBack = onBack, modifier = modifier)
    return
  }

  val safeStartIndex = startIndex.coerceIn(0, playlist.lastIndex)
  var currentIndex by
    rememberSaveable(safeStartIndex, playlist.size) { mutableIntStateOf(safeStartIndex) }
  var savedPositionMs by
    rememberSaveable(safeStartIndex, playlist.size) { mutableLongStateOf(0L) }
  var hasPlaybackError by remember(playlist, safeStartIndex) { mutableStateOf(false) }
  var isVideoPlaybackActive by remember { mutableStateOf(false) }

  val currentItem = playlist[currentIndex.coerceIn(0, playlist.lastIndex)]

  val ownedExoPlayer =
    if (!isInspectionMode && playerOverride == null) {
      remember(context) { ExoPlayer.Builder(context).build() }
    } else {
      null
    }
  val activePlayer: Player? = playerOverride ?: ownedExoPlayer

  if (activePlayer != null) {
    LaunchedEffect(activePlayer, playlist, safeStartIndex) {
      val mediaItems = playlist.map { buildExoMediaItem(it) }
      val resumeIndex = currentIndex.coerceIn(0, mediaItems.lastIndex)
      val resumePos = if (savedPositionMs > 0L) savedPositionMs else C.TIME_UNSET
      hasPlaybackError = false
      activePlayer.setMediaItems(mediaItems, resumeIndex, resumePos)
      activePlayer.prepare()
      activePlayer.playWhenReady = true
    }

    DisposableEffect(activePlayer, playlist) {
      val updateActiveState: () -> Unit = {
        val state = activePlayer.playbackState
        isVideoPlaybackActive =
          activePlayer.isPlaying ||
            (activePlayer.playWhenReady &&
              state != Player.STATE_IDLE &&
              state != Player.STATE_ENDED)
      }

      val listener =
        object : Player.Listener {
          override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = activePlayer.currentMediaItemIndex
            if (idx in playlist.indices) {
              currentIndex = idx
            }
            hasPlaybackError = false
            updateActiveState()
          }

          override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
              hasPlaybackError = false
            }
            updateActiveState()
          }

          override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateActiveState()
          }

          override fun onPlayerError(error: PlaybackException) {
            hasPlaybackError = true
            isVideoPlaybackActive = false
          }

          override fun onEvents(player: Player, events: Player.Events) {
            val idx = player.currentMediaItemIndex
            if (idx in playlist.indices && idx != currentIndex) {
              currentIndex = idx
            }
            updateActiveState()
          }
        }
      activePlayer.addListener(listener)
      updateActiveState()
      onDispose {
        savedPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        activePlayer.removeListener(listener)
      }
    }

    DisposableEffect(lifecycleOwner, activePlayer) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_PAUSE) {
          savedPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
          activePlayer.pause()
          isVideoPlaybackActive = false
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
  }

  if (ownedExoPlayer != null) {
    DisposableEffect(ownedExoPlayer) {
      onDispose { ownedExoPlayer.release() }
    }
  }

  val keepScreenAwake = !currentItem.isAudio && !hasPlaybackError && isVideoPlaybackActive

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          if (currentItem.isAudio || hasPlaybackError) MaterialTheme.colorScheme.background
          else Color.Black
        )
  ) {
    if (activePlayer != null) {
      AndroidView(
        factory = { ctx ->
          PlayerView(ctx).apply {
            layoutParams =
              ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
            useController = true
            setShowNextButton(true)
            setShowPreviousButton(true)
            player = activePlayer
          }
        },
        update = { playerView ->
          if (playerView.player !== activePlayer) {
            playerView.player = activePlayer
          }
          playerView.keepScreenOn = keepScreenAwake
          if (hasPlaybackError) {
            playerView.hideController()
            playerView.setShutterBackgroundColor(AndroidColor.TRANSPARENT)
            playerView.setBackgroundColor(AndroidColor.TRANSPARENT)
          } else if (currentItem.isAudio) {
            playerView.setShutterBackgroundColor(AndroidColor.TRANSPARENT)
            playerView.setBackgroundColor(AndroidColor.TRANSPARENT)
            playerView.controllerShowTimeoutMs = 0
            playerView.controllerHideOnTouch = false
            playerView.showController()
          } else {
            playerView.setShutterBackgroundColor(AndroidColor.BLACK)
            playerView.setBackgroundColor(AndroidColor.BLACK)
            playerView.controllerShowTimeoutMs = 3000
            playerView.controllerHideOnTouch = true
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (hasPlaybackError) {
      PlaybackErrorOverlay(
        formatLabel = inferFormatLabel(currentItem),
        onGoBack = onBack,
        modifier = Modifier.fillMaxSize().padding(top = 72.dp, bottom = 24.dp),
      )
    } else if (currentItem.isAudio) {
      AudioArtworkOverlay(
        displayName = currentItem.displayName,
        trackPosition = currentIndex + 1,
        totalTracks = playlist.size,
        modifier = Modifier.fillMaxSize().padding(top = 72.dp, bottom = 128.dp),
      )
    }

    PlayerTopOverlay(
      displayName = currentItem.displayName,
      trackNumber = currentIndex + 1,
      totalTracks = playlist.size,
      onBack = onBack,
      modifier = Modifier.align(Alignment.TopCenter),
    )
  }
}

@Composable
private fun PlayerTopOverlay(
  displayName: String,
  trackNumber: Int,
  totalTracks: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
          )
        )
        .statusBarsPadding()
        .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(onClick = onBack) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = stringResource(R.string.action_back),
        tint = Color.White,
      )
    }

    Spacer(modifier = Modifier.width(4.dp))

    Text(
      text = displayName,
      style = MaterialTheme.typography.titleMedium,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )

    if (totalTracks > 1) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.player_track_counter, trackNumber, totalTracks),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.padding(end = 12.dp),
      )
    }
  }
}

@Composable
private fun PlaybackErrorOverlay(
  formatLabel: String?,
  onGoBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    Box(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .heightIn(min = viewportHeight)
          .padding(horizontal = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            modifier = Modifier.size(64.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.errorContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Text(
            text = stringResource(R.string.player_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text =
              if (formatLabel != null) {
                stringResource(R.string.player_error_with_format, formatLabel)
              } else {
                stringResource(R.string.player_error_generic)
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(22.dp))

          Button(
            onClick = onGoBack,
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(text = stringResource(R.string.player_action_go_back))
          }
        }
      }
    }
  }
}

@Composable
private fun AudioArtworkOverlay(
  displayName: String,
  trackPosition: Int,
  totalTracks: Int,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Surface(
          modifier = Modifier.size(116.dp),
          shape = RoundedCornerShape(28.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(54.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
          text = stringResource(R.string.player_audio_now_playing),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = displayName,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        if (totalTracks > 1) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.player_track_counter, trackPosition, totalTracks),
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun EmptyPlayerView(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
  ) {
    PlayerTopOverlay(
      displayName = stringResource(R.string.app_name),
      trackNumber = 0,
      totalTracks = 0,
      onBack = onBack,
      modifier = Modifier.align(Alignment.TopCenter),
    )
    Text(
      text = stringResource(R.string.player_empty_playlist),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.align(Alignment.Center),
    )
  }
}
