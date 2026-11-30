package com.example.ui.screens

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.media.MediaFormatting
import com.example.permissions.findActivity
import com.example.player.PlayableItem
import com.example.player.PlayerGestureUtils
import com.example.player.PlayerResizeMode
import com.example.player.TapZone
import com.example.player.VerticalDragSide
import com.example.player.buildExoMediaItem
import com.example.player.inferFormatLabel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val VlcAccentOrange = Color(0xFFFF7A18)

private enum class SeekFeedbackType {
  BACKWARD_10,
  PLAY,
  PAUSE,
  FORWARD_10,
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  playlist: List<PlayableItem>,
  startIndex: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  playerOverride: Player? = null,
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }
  val lifecycleOwner = LocalLifecycleOwner.current
  val configuration = LocalConfiguration.current
  val isInspectionMode = LocalInspectionMode.current

  val initialWindowBrightness =
    remember(activity) { activity?.window?.attributes?.screenBrightness ?: -1f }

  val handleExit: () -> Unit = {
    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    activity?.window?.let { win ->
      win.attributes = win.attributes.apply { screenBrightness = initialWindowBrightness }
    }
    onBack()
  }

  BackHandler(onBack = handleExit)

  DisposableEffect(activity) {
    onDispose {
      activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
      activity?.window?.let { win ->
        win.attributes = win.attributes.apply { screenBrightness = initialWindowBrightness }
      }
    }
  }

  if (playlist.isEmpty()) {
    EmptyPlayerView(onBack = handleExit, modifier = modifier)
    return
  }

  val safeStartIndex = startIndex.coerceIn(0, playlist.lastIndex)
  val playlistSignature =
    remember(playlist) { playlist.map { it.uri.toString() to it.displayName }.hashCode() }
  var hasInitializedPlayback by
    rememberSaveable(safeStartIndex, playlist.size, playlistSignature) { mutableStateOf(false) }
  var currentIndex by
    rememberSaveable(safeStartIndex, playlist.size, playlistSignature) {
      mutableIntStateOf(safeStartIndex)
    }
  var savedPositionMs by
    rememberSaveable(safeStartIndex, playlist.size, playlistSignature) { mutableLongStateOf(0L) }
  var hasPlaybackError by remember(playlist, safeStartIndex) { mutableStateOf(false) }
  var isVideoPlaybackActive by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(false) }
  var currentPositionMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(0L) }
  var isSeeking by remember { mutableStateOf(false) }
  var seekingPositionMs by remember { mutableLongStateOf(0L) }

  val currentItem = playlist[currentIndex.coerceIn(0, playlist.lastIndex)]

  var controlsVisible by remember(currentItem.isAudio) { mutableStateOf(true) }
  var interactionToken by remember { mutableIntStateOf(0) }
  var isLocked by remember { mutableStateOf(false) }
  var resizeMode by remember { mutableStateOf(PlayerResizeMode.FIT) }
  var preferredOrientation by remember { mutableStateOf<Int?>(null) }

  var statusPillText by remember { mutableStateOf<String?>(null) }
  var statusPillToken by remember { mutableIntStateOf(0) }

  var seekFeedback by remember { mutableStateOf<SeekFeedbackType?>(null) }
  var seekFeedbackToken by remember { mutableIntStateOf(0) }

  val audioManager =
    remember(context) {
      context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
  val maxStreamVolume =
    remember(audioManager) {
      audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
    }
  var volumeOverlayVisible by remember { mutableStateOf(false) }
  var isVolumeDragging by remember { mutableStateOf(false) }
  var volumeRatio by remember { mutableFloatStateOf(0.5f) }
  var volumeHideToken by remember { mutableIntStateOf(0) }

  var brightnessOverlayVisible by remember { mutableStateOf(false) }
  var isBrightnessDragging by remember { mutableStateOf(false) }
  var brightnessRatio by remember { mutableFloatStateOf(0.5f) }
  var brightnessHideToken by remember { mutableIntStateOf(0) }

  val bumpControlsTimer: () -> Unit = {
    if (!isLocked) {
      controlsVisible = true
      interactionToken++
    }
  }

  val showStatusPill: (String) -> Unit = { text ->
    statusPillText = text
    statusPillToken++
  }

  val showSeekFeedback: (SeekFeedbackType) -> Unit = { type ->
    seekFeedback = type
    seekFeedbackToken++
  }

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
      val targetIndex =
        if (!hasInitializedPlayback) safeStartIndex else currentIndex.coerceIn(0, mediaItems.lastIndex)
      val targetPosMs = if (!hasInitializedPlayback) 0L else savedPositionMs.coerceAtLeast(0L)
      hasPlaybackError = false
      currentIndex = targetIndex
      activePlayer.setMediaItems(mediaItems, targetIndex, targetPosMs)
      activePlayer.seekToDefaultPosition(targetIndex)
      if (targetPosMs > 0L) {
        activePlayer.seekTo(targetIndex, targetPosMs)
      }
      activePlayer.prepare()
      activePlayer.playWhenReady = true
      hasInitializedPlayback = true
    }

    DisposableEffect(activePlayer, playlist) {
      val syncPlayerState: () -> Unit = {
        val state = activePlayer.playbackState
        isPlaying = activePlayer.isPlaying
        isVideoPlaybackActive =
          activePlayer.isPlaying ||
            (activePlayer.playWhenReady &&
              state != Player.STATE_IDLE &&
              state != Player.STATE_ENDED)
        if (!isSeeking) {
          currentPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        }
        val rawDuration = activePlayer.duration
        durationMs = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) rawDuration else 0L
      }

      val listener =
        object : Player.Listener {
          override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = activePlayer.currentMediaItemIndex
            if (idx in playlist.indices) {
              currentIndex = idx
            }
            hasPlaybackError = false
            syncPlayerState()
          }

          override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
              hasPlaybackError = false
            }
            syncPlayerState()
          }

          override fun onIsPlayingChanged(isNowPlaying: Boolean) {
            syncPlayerState()
          }

          override fun onPlayerError(error: PlaybackException) {
            hasPlaybackError = true
            isVideoPlaybackActive = false
            isPlaying = false
          }

          override fun onEvents(player: Player, events: Player.Events) {
            if (hasInitializedPlayback && player.mediaItemCount > 0) {
              val idx = player.currentMediaItemIndex
              if (idx in playlist.indices && idx != currentIndex) {
                currentIndex = idx
              }
            }
            syncPlayerState()
          }
        }
      activePlayer.addListener(listener)
      syncPlayerState()
      onDispose {
        savedPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        activePlayer.removeListener(listener)
      }
    }

    LaunchedEffect(activePlayer, isPlaying, isSeeking, currentIndex) {
      while (true) {
        if (!isSeeking) {
          currentPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        }
        val rawDuration = activePlayer.duration
        if (rawDuration != C.TIME_UNSET && rawDuration > 0L) {
          durationMs = rawDuration
        }
        delay(250L)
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

  // Auto-hide video controls after 3 seconds of inactivity.
  LaunchedEffect(
    controlsVisible,
    interactionToken,
    isLocked,
    isSeeking,
    currentItem.isAudio,
    isPlaying,
    hasPlaybackError,
  ) {
    if (!currentItem.isAudio &&
      !isLocked &&
      controlsVisible &&
      !isSeeking &&
      !hasPlaybackError &&
      isPlaying
    ) {
      delay(3000L)
      controlsVisible = false
    }
  }

  // Auto-hide resize/orientation status badge.
  LaunchedEffect(statusPillToken) {
    if (statusPillText != null) {
      delay(1200L)
      statusPillText = null
    }
  }

  // Auto-hide double-tap seek/play-pause feedback badge.
  LaunchedEffect(seekFeedbackToken) {
    if (seekFeedback != null) {
      delay(750L)
      seekFeedback = null
    }
  }

  // Auto-hide vertical volume bar after drag completes.
  LaunchedEffect(volumeHideToken, isVolumeDragging) {
    if (volumeOverlayVisible && !isVolumeDragging) {
      delay(900L)
      volumeOverlayVisible = false
    }
  }

  // Auto-hide vertical brightness bar after drag completes.
  LaunchedEffect(brightnessHideToken, isBrightnessDragging) {
    if (brightnessOverlayVisible && !isBrightnessDragging) {
      delay(900L)
      brightnessOverlayVisible = false
    }
  }

  val keepScreenAwake = !currentItem.isAudio && !hasPlaybackError && isVideoPlaybackActive
  val isVideoGestureLayerActive = !currentItem.isAudio && !hasPlaybackError && !isLocked
  val showOverlayControls = !hasPlaybackError && !isLocked && (currentItem.isAudio || controlsVisible)

  val fitLabel = stringResource(resizeMode.labelRes)
  val landscapeLabel = stringResource(R.string.player_orientation_landscape)
  val portraitLabel = stringResource(R.string.player_orientation_portrait)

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
            useController = false
            this.resizeMode = resizeMode.aspectRatioResizeMode
            player = activePlayer
          }
        },
        update = { playerView ->
          if (playerView.player !== activePlayer) {
            playerView.player = activePlayer
          }
          playerView.useController = false
          playerView.resizeMode = resizeMode.aspectRatioResizeMode
          playerView.keepScreenOn = keepScreenAwake
          if (currentItem.isAudio || hasPlaybackError) {
            playerView.setShutterBackgroundColor(AndroidColor.TRANSPARENT)
            playerView.setBackgroundColor(AndroidColor.TRANSPARENT)
          } else {
            playerView.setShutterBackgroundColor(AndroidColor.BLACK)
            playerView.setBackgroundColor(AndroidColor.BLACK)
          }
        },
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (hasPlaybackError) {
      PlaybackErrorOverlay(
        formatLabel = inferFormatLabel(currentItem),
        onGoBack = handleExit,
        modifier = Modifier.fillMaxSize().padding(top = 72.dp, bottom = 24.dp),
      )
      PlayerTopOverlay(
        displayName = currentItem.displayName,
        trackNumber = currentIndex + 1,
        totalTracks = playlist.size,
        onBack = handleExit,
        modifier = Modifier.align(Alignment.TopCenter),
      )
      return@Box
    }

    // Gesture surface for video playback (disabled when locked or audio mode)
    if (!currentItem.isAudio) {
      var dragVolumeAccumulator by remember { mutableFloatStateOf(0f) }
      var lastAppliedStreamVolume by remember { mutableIntStateOf(-1) }
      var dragBrightness by remember { mutableFloatStateOf(0.5f) }
      var activeDragSide by remember { mutableStateOf<VerticalDragSide?>(null) }

      fun resolveCurrentBrightness(): Float {
        val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        if (windowBrightness >= 0f) {
          return windowBrightness.coerceIn(
            PlayerGestureUtils.MIN_BRIGHTNESS,
            PlayerGestureUtils.MAX_BRIGHTNESS,
          )
        }
        val sysBrightness =
          runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
          }.getOrDefault(128)
        return (sysBrightness / 255f).coerceIn(
          PlayerGestureUtils.MIN_BRIGHTNESS,
          PlayerGestureUtils.MAX_BRIGHTNESS,
        )
      }

      Box(
        modifier =
          Modifier.fillMaxSize()
            .then(
              if (isVideoGestureLayerActive) {
                Modifier.pointerInput(activePlayer, currentIndex, durationMs) {
                  detectTapGestures(
                    onTap = {
                      val nextVisible = !controlsVisible
                      controlsVisible = nextVisible
                      if (nextVisible) {
                        interactionToken++
                      }
                    },
                    onDoubleTap = { offset ->
                      val player = activePlayer ?: return@detectTapGestures
                      val zone =
                        PlayerGestureUtils.determineTapZone(
                          offsetX = offset.x,
                          containerWidth = size.width.toFloat(),
                        )
                      when (zone) {
                        TapZone.LEFT -> {
                          val target =
                            PlayerGestureUtils.calculateClampedSeekPosition(
                              currentMs = player.currentPosition,
                              deltaMs = -PlayerGestureUtils.DOUBLE_TAP_SEEK_MS,
                              durationMs = player.duration,
                            )
                          player.seekTo(target)
                          currentPositionMs = target
                          showSeekFeedback(SeekFeedbackType.BACKWARD_10)
                        }

                        TapZone.MIDDLE -> {
                          if (player.isPlaying) {
                            player.pause()
                            showSeekFeedback(SeekFeedbackType.PAUSE)
                          } else {
                            player.play()
                            showSeekFeedback(SeekFeedbackType.PLAY)
                          }
                        }

                        TapZone.RIGHT -> {
                          val target =
                            PlayerGestureUtils.calculateClampedSeekPosition(
                              currentMs = player.currentPosition,
                              deltaMs = PlayerGestureUtils.DOUBLE_TAP_SEEK_MS,
                              durationMs = player.duration,
                            )
                          player.seekTo(target)
                          currentPositionMs = target
                          showSeekFeedback(SeekFeedbackType.FORWARD_10)
                        }
                      }
                      if (controlsVisible) {
                        interactionToken++
                      }
                    },
                  )
                }.pointerInput(audioManager, maxStreamVolume, activity) {
                  detectVerticalDragGestures(
                    onDragStart = { startOffset ->
                      val side =
                        PlayerGestureUtils.determineVerticalDragSide(
                          startX = startOffset.x,
                          containerWidth = size.width.toFloat(),
                        )
                      activeDragSide = side
                      when (side) {
                        VerticalDragSide.LEFT_BRIGHTNESS -> {
                          dragBrightness = resolveCurrentBrightness()
                          brightnessRatio = dragBrightness
                          isBrightnessDragging = true
                          brightnessOverlayVisible = true
                        }

                        VerticalDragSide.RIGHT_VOLUME -> {
                          if (audioManager != null) {
                            val currentVol =
                              audioManager
                                .getStreamVolume(AudioManager.STREAM_MUSIC)
                                .coerceIn(0, maxStreamVolume)
                            dragVolumeAccumulator = currentVol.toFloat()
                            lastAppliedStreamVolume = currentVol
                            volumeRatio =
                              (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(0f, 1f)
                            isVolumeDragging = true
                            volumeOverlayVisible = true
                          }
                        }

                        null -> Unit
                      }
                    },
                    onVerticalDrag = { change, dragAmount ->
                      when (activeDragSide) {
                        VerticalDragSide.LEFT_BRIGHTNESS -> {
                          change.consume()
                          dragBrightness =
                            PlayerGestureUtils.calculateNextBrightness(
                              currentBrightness = dragBrightness,
                              dragDeltaY = dragAmount,
                              dragAreaHeightPx = size.height.toFloat(),
                            )
                          brightnessRatio = dragBrightness
                          activity?.window?.let { win ->
                            win.attributes =
                              win.attributes.apply { screenBrightness = dragBrightness }
                          }
                        }

                        VerticalDragSide.RIGHT_VOLUME -> {
                          if (audioManager != null) {
                            change.consume()
                            dragVolumeAccumulator =
                              PlayerGestureUtils.calculateNextVolumeAccumulator(
                                currentAccumulator = dragVolumeAccumulator,
                                dragDeltaY = dragAmount,
                                dragAreaHeightPx = size.height.toFloat(),
                                maxVolume = maxStreamVolume,
                              )
                            volumeRatio =
                              (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(0f, 1f)
                            val targetVol =
                              dragVolumeAccumulator.roundToInt().coerceIn(0, maxStreamVolume)
                            if (targetVol != lastAppliedStreamVolume) {
                              audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                              lastAppliedStreamVolume = targetVol
                            }
                          }
                        }

                        null -> Unit
                      }
                    },
                    onDragEnd = {
                      when (activeDragSide) {
                        VerticalDragSide.LEFT_BRIGHTNESS -> {
                          isBrightnessDragging = false
                          brightnessHideToken++
                        }

                        VerticalDragSide.RIGHT_VOLUME -> {
                          isVolumeDragging = false
                          volumeHideToken++
                        }

                        null -> Unit
                      }
                      activeDragSide = null
                    },
                    onDragCancel = {
                      when (activeDragSide) {
                        VerticalDragSide.LEFT_BRIGHTNESS -> {
                          isBrightnessDragging = false
                          brightnessHideToken++
                        }

                        VerticalDragSide.RIGHT_VOLUME -> {
                          isVolumeDragging = false
                          volumeHideToken++
                        }

                        null -> Unit
                      }
                      activeDragSide = null
                    },
                  )
                }
              } else {
                Modifier
              }
            )
      )
    }

    if (currentItem.isAudio) {
      AudioArtworkOverlay(
        displayName = currentItem.displayName,
        trackPosition = currentIndex + 1,
        totalTracks = playlist.size,
        modifier = Modifier.fillMaxSize().padding(top = 72.dp, bottom = 148.dp),
      )
    }

    // Double-tap visual feedback badge (left / middle / right)
    seekFeedback?.let { feedback ->
      SeekGestureIndicator(
        feedback = feedback,
        modifier =
          Modifier.align(
            when (feedback) {
              SeekFeedbackType.BACKWARD_10 -> Alignment.CenterStart
              SeekFeedbackType.PLAY,
              SeekFeedbackType.PAUSE -> Alignment.Center
              SeekFeedbackType.FORWARD_10 -> Alignment.CenterEnd
            }
          ).padding(horizontal = 32.dp),
      )
    }

    // Vertical VLC-style brightness bar + percentage overlay (left side)
    AnimatedVisibility(
      visible = brightnessOverlayVisible && !isLocked,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
    ) {
      VlcBrightnessOverlay(brightnessRatio = brightnessRatio)
    }

    // Vertical VLC-style volume bar + percentage overlay (right side)
    AnimatedVisibility(
      visible = volumeOverlayVisible && !isLocked,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp),
    ) {
      VlcVolumeOverlay(volumeRatio = volumeRatio)
    }

    // Brief status badge for Resize Mode or Orientation toggle
    AnimatedVisibility(
      visible = statusPillText != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp),
    ) {
      statusPillText?.let { label ->
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Black.copy(alpha = 0.78f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          )
        }
      }
    }

    // Top bar overlay
    AnimatedVisibility(
      visible = showOverlayControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter),
    ) {
      PlayerTopOverlay(
        displayName = currentItem.displayName,
        trackNumber = currentIndex + 1,
        totalTracks = playlist.size,
        onBack = handleExit,
      )
    }

    // Bottom VLC controls bar
    AnimatedVisibility(
      visible = showOverlayControls,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      VlcBottomControlsBar(
        positionMs = if (isSeeking) seekingPositionMs else currentPositionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        isAudio = currentItem.isAudio,
        canSkip = playlist.size > 1,
        onSeekChanged = { newPosMs ->
          isSeeking = true
          seekingPositionMs = newPosMs
          bumpControlsTimer()
        },
        onSeekFinished = {
          activePlayer?.seekTo(seekingPositionMs)
          currentPositionMs = seekingPositionMs
          isSeeking = false
          bumpControlsTimer()
        },
        onLockClick = {
          isLocked = true
          controlsVisible = false
          isBrightnessDragging = false
          isVolumeDragging = false
          brightnessOverlayVisible = false
          volumeOverlayVisible = false
        },
        onPreviousClick = {
          val player = activePlayer ?: return@VlcBottomControlsBar
          if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
          } else if (currentIndex > 0) {
            player.seekTo(currentIndex - 1, 0L)
          }
          bumpControlsTimer()
        },
        onPlayPauseClick = {
          val player = activePlayer ?: return@VlcBottomControlsBar
          if (player.isPlaying) {
            player.pause()
          } else {
            player.play()
          }
          bumpControlsTimer()
        },
        onNextClick = {
          val player = activePlayer ?: return@VlcBottomControlsBar
          if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
          } else if (currentIndex < playlist.lastIndex) {
            player.seekTo(currentIndex + 1, 0L)
          }
          bumpControlsTimer()
        },
        onResizeModeClick = {
          val nextMode = resizeMode.next()
          resizeMode = nextMode
          bumpControlsTimer()
        },
        onRotateClick = {
          val currentlyLandscape =
            preferredOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE ||
              (preferredOrientation == null &&
                configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
          val nextOrientation =
            if (currentlyLandscape) {
              ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
              ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
          preferredOrientation = nextOrientation
          activity?.requestedOrientation = nextOrientation
          showStatusPill(
            if (nextOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
              landscapeLabel
            } else {
              portraitLabel
            }
          )
          bumpControlsTimer()
        },
      )
    }

    // Show active resize mode pill cleanly whenever resizeMode changes after first composition
    var hasInitializedResizeMode by remember { mutableStateOf(false) }
    LaunchedEffect(resizeMode) {
      if (hasInitializedResizeMode) {
        showStatusPill(fitLabel)
      } else {
        hasInitializedResizeMode = true
      }
    }

    // Locked-screen corner unlock padlock button
    if (isLocked && !currentItem.isAudio) {
      Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier =
          Modifier.align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(start = 16.dp, top = 14.dp),
      ) {
        IconButton(
          onClick = {
            isLocked = false
            controlsVisible = true
            interactionToken++
          }
        ) {
          Icon(
            imageVector = Icons.Rounded.LockOpen,
            contentDescription = stringResource(R.string.player_action_unlock_screen),
            tint = VlcAccentOrange,
          )
        }
      }
    }
  }
}

@Composable
private fun VlcBottomControlsBar(
  positionMs: Long,
  durationMs: Long,
  isPlaying: Boolean,
  isAudio: Boolean,
  canSkip: Boolean,
  onSeekChanged: (Long) -> Unit,
  onSeekFinished: () -> Unit,
  onLockClick: () -> Unit,
  onPreviousClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onNextClick: () -> Unit,
  onResizeModeClick: () -> Unit,
  onRotateClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val safeDurationMs = durationMs.coerceAtLeast(0L)
  val clampedPosMs =
    if (safeDurationMs > 0L) positionMs.coerceIn(0L, safeDurationMs) else positionMs.coerceAtLeast(0L)

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
          )
        )
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = MediaFormatting.formatDuration(clampedPosMs),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = Color.White,
        modifier = Modifier.widthIn(min = 44.dp),
      )

      Slider(
        value = if (safeDurationMs > 0L) clampedPosMs.toFloat() else 0f,
        onValueChange = { value -> onSeekChanged(value.roundToLong()) },
        onValueChangeFinished = onSeekFinished,
        valueRange = 0f..(if (safeDurationMs > 0L) safeDurationMs.toFloat() else 1f),
        enabled = safeDurationMs > 0L,
        colors =
          SliderDefaults.colors(
            thumbColor = VlcAccentOrange,
            activeTrackColor = VlcAccentOrange,
            inactiveTrackColor = Color.White.copy(alpha = 0.30f),
            disabledThumbColor = Color.White.copy(alpha = 0.50f),
            disabledActiveTrackColor = Color.White.copy(alpha = 0.24f),
            disabledInactiveTrackColor = Color.White.copy(alpha = 0.16f),
          ),
        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
      )

      Text(
        text = MediaFormatting.formatDuration(safeDurationMs),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = Color.White.copy(alpha = 0.85f),
        textAlign = TextAlign.End,
        modifier = Modifier.widthIn(min = 44.dp),
      )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!isAudio) {
        IconButton(onClick = onLockClick) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = stringResource(R.string.player_action_lock_screen),
            tint = Color.White,
          )
        }
      } else {
        Spacer(modifier = Modifier.size(48.dp))
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(onClick = onPreviousClick, enabled = canSkip) {
          Icon(
            imageVector = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.player_action_previous),
            tint = if (canSkip) Color.White else Color.White.copy(alpha = 0.38f),
            modifier = Modifier.size(30.dp),
          )
        }

        Surface(
          shape = CircleShape,
          color = VlcAccentOrange,
          modifier = Modifier.size(48.dp),
        ) {
          IconButton(onClick = onPlayPauseClick) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription =
                stringResource(
                  if (isPlaying) R.string.player_action_pause else R.string.player_action_play
                ),
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        IconButton(onClick = onNextClick, enabled = canSkip) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.player_action_next),
            tint = if (canSkip) Color.White else Color.White.copy(alpha = 0.38f),
            modifier = Modifier.size(30.dp),
          )
        }
      }

      if (!isAudio) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onResizeModeClick) {
            Icon(
              imageVector = Icons.Rounded.AspectRatio,
              contentDescription = stringResource(R.string.player_action_resize_mode),
              tint = Color.White,
            )
          }
          IconButton(onClick = onRotateClick) {
            Icon(
              imageVector = Icons.Rounded.ScreenRotation,
              contentDescription = stringResource(R.string.player_action_rotate_screen),
              tint = Color.White,
            )
          }
        }
      } else {
        Spacer(modifier = Modifier.size(48.dp))
      }
    }
  }
}

private fun Float.roundToLong(): Long = kotlin.math.round(this.toDouble()).toLong()

@Composable
private fun SeekGestureIndicator(
  feedback: SeekFeedbackType,
  modifier: Modifier = Modifier,
) {
  val icon: ImageVector
  val label: String
  when (feedback) {
    SeekFeedbackType.BACKWARD_10 -> {
      icon = Icons.Rounded.FastRewind
      label = stringResource(R.string.player_seek_backward_10)
    }

    SeekFeedbackType.PLAY -> {
      icon = Icons.Rounded.PlayArrow
      label = stringResource(R.string.player_action_play)
    }

    SeekFeedbackType.PAUSE -> {
      icon = Icons.Rounded.Pause
      label = stringResource(R.string.player_action_pause)
    }

    SeekFeedbackType.FORWARD_10 -> {
      icon = Icons.Rounded.FastForward
      label = stringResource(R.string.player_seek_forward_10)
    }
  }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = Color.Black.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = VlcAccentOrange,
        modifier = Modifier.size(30.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )
    }
  }
}

@Composable
private fun VlcBrightnessOverlay(
  brightnessRatio: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = brightnessRatio.coerceIn(0f, 1f)
  val percent = (clamped * 100f).roundToInt().coerceIn(1, 100)
  val icon =
    when {
      percent >= 66 -> Icons.Rounded.BrightnessHigh
      percent >= 33 -> Icons.Rounded.BrightnessMedium
      else -> Icons.Rounded.BrightnessLow
    }

  VlcVerticalMeterOverlay(
    fillRatio = clamped,
    percentText = stringResource(R.string.player_brightness_percent, percent),
    icon = icon,
    modifier = modifier,
  )
}

@Composable
private fun VlcVolumeOverlay(
  volumeRatio: Float,
  modifier: Modifier = Modifier,
) {
  val clamped = volumeRatio.coerceIn(0f, 1f)
  val percent = (clamped * 100f).roundToInt()

  VlcVerticalMeterOverlay(
    fillRatio = clamped,
    percentText = stringResource(R.string.player_volume_percent, percent),
    icon =
      if (percent == 0) Icons.AutoMirrored.Rounded.VolumeOff
      else Icons.AutoMirrored.Rounded.VolumeUp,
    modifier = modifier,
  )
}

@Composable
private fun VlcVerticalMeterOverlay(
  fillRatio: Float,
  percentText: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  val clamped = fillRatio.coerceIn(0f, 1f)

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = Color.Black.copy(alpha = 0.76f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = percentText,
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = Color.White,
      )

      Box(
        modifier =
          Modifier.width(8.dp)
            .height(120.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .fillMaxHeight(clamped)
              .clip(RoundedCornerShape(4.dp))
              .background(VlcAccentOrange)
        )
      }

      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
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
