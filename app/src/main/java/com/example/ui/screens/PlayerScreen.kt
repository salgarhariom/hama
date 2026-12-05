package com.example.ui.screens

import android.app.Activity
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.media.MediaFormatting
import com.example.permissions.findActivity
import com.example.player.AudioPlaybackMode
import com.example.player.AudioPlaybackModeStore
import com.example.player.AudioSwipeDirection
import com.example.player.GestureDragMode
import com.example.player.LiquidGlassSettings
import com.example.player.LiquidGlassSettingsStore
import com.example.player.PlayableItem
import com.example.player.PlaybackService
import com.example.player.PlayerGestureUtils
import com.example.player.PlayerResizeMode
import com.example.player.SharedPrefsAudioPlaybackModeStore
import com.example.player.SharedPrefsLiquidGlassSettingsStore
import com.example.player.TapZone
import com.example.player.VerticalDragSide
import com.example.player.buildExoMediaItem
import com.example.player.formatAudioCardSubtitle
import com.example.player.inferFormatLabel
import com.example.player.shouldRetryWithoutMimeTypeOverride
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val VlcAccentOrange = Color(0xFFFF7A18)

private enum class SeekFeedbackType {
  BACKWARD_10,
  PLAY,
  PAUSE,
  FORWARD_10,
}

private enum class GestureOverlayType {
  NONE,
  BRIGHTNESS,
  VOLUME,
  HORIZONTAL_SEEK,
}

@Stable
private class VideoGestureOverlayState {
  var gestureOverlayType by mutableStateOf(GestureOverlayType.NONE)
  var isDragging by mutableStateOf(false)
  var activeBrightness by mutableFloatStateOf(0.5f)
  var activeVolume by mutableFloatStateOf(0.5f)
  var horizontalSeekTargetMs by mutableLongStateOf(0L)
  var horizontalSeekDeltaMs by mutableLongStateOf(0L)
  var hideToken by mutableIntStateOf(0)
}

@Stable
private class AudioGestureState {
  var isHorizontalDragging by mutableStateOf(false)
  var dragTranslationX by mutableFloatStateOf(0f)
  val releaseAnimatable = Animatable(0f)
  var swipeHintDirection by mutableStateOf<AudioSwipeDirection?>(null)
  var isVolumeDragging by mutableStateOf(false)
  var isVolumeVisible by mutableStateOf(false)
  var activeVolume by mutableFloatStateOf(0.5f)
  var volumeHideToken by mutableIntStateOf(0)
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  playlist: List<PlayableItem>,
  startIndex: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  playerOverride: Player? = null,
  reuseExistingPlayback: Boolean = false,
  connectToPlaybackService: Boolean = true,
  audioPlaybackModeStoreOverride: AudioPlaybackModeStore? = null,
  liquidGlassSettingsStoreOverride: LiquidGlassSettingsStore? = null,
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }
  val lifecycleOwner = LocalLifecycleOwner.current
  val configuration = LocalConfiguration.current
  val isInspectionMode = LocalInspectionMode.current
  val hasActivityResultRegistry = LocalActivityResultRegistryOwner.current != null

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
  var retriedWithoutMimeIndices by
    remember(playlist, safeStartIndex) { mutableStateOf(emptySet<Int>()) }
  var hasVideoFrames by remember(playlist, safeStartIndex) { mutableStateOf(false) }
  var isVideoPlaybackActive by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(false) }
  var currentPositionMs by remember { mutableLongStateOf(0L) }
  var bufferedPositionMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(0L) }
  var isSeeking by remember { mutableStateOf(false) }
  var seekingPositionMs by remember { mutableLongStateOf(0L) }
  val gestureOverlayState = remember { VideoGestureOverlayState() }
  val audioGestureState = remember { AudioGestureState() }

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

  val isAudioPlaylist = playlist[safeStartIndex].isAudio
  val playbackModeStore =
    remember(context, isInspectionMode, audioPlaybackModeStoreOverride) {
      audioPlaybackModeStoreOverride
        ?: if (!isInspectionMode) SharedPrefsAudioPlaybackModeStore(context) else null
    }
  var audioPlaybackMode by
    remember(playbackModeStore) {
      mutableStateOf(playbackModeStore?.loadMode() ?: AudioPlaybackMode.SERIES)
    }

  val glassSettingsStore =
    remember(context, isInspectionMode, liquidGlassSettingsStoreOverride) {
      liquidGlassSettingsStoreOverride
        ?: if (!isInspectionMode) SharedPrefsLiquidGlassSettingsStore(context) else null
    }
  var glassSettings by
    remember(glassSettingsStore) {
      mutableStateOf(glassSettingsStore?.loadSettings() ?: LiquidGlassSettings())
    }
  var showAudioGlassSettings by rememberSaveable { mutableStateOf(false) }

  if (!isInspectionMode &&
    hasActivityResultRegistry &&
    isAudioPlaylist &&
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
  ) {
    val notificationPermissionLauncher =
      rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
      ) { _ -> }
    LaunchedEffect(playlistSignature) {
      if (ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
      ) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val ownedExoPlayer =
    if (!isInspectionMode && playerOverride == null && !isAudioPlaylist) {
      remember(context) {
        val extractorsFactory =
          DefaultExtractorsFactory().setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
        ExoPlayer.Builder(context)
          .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractorsFactory))
          .build()
      }
    } else {
      null
    }

  var ownedMediaController by remember { mutableStateOf<MediaController?>(null) }
  if (!isInspectionMode &&
    playerOverride == null &&
    isAudioPlaylist &&
    connectToPlaybackService
  ) {
    DisposableEffect(context) {
      val sessionToken =
        SessionToken(context, ComponentName(context, PlaybackService::class.java))
      val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
      controllerFuture.addListener(
        {
          runCatching { controllerFuture.get() }.getOrNull()?.let { controller ->
            playbackModeStore?.loadMode()?.applyTo(controller)
            ownedMediaController = controller
          }
        },
        ContextCompat.getMainExecutor(context),
      )
      onDispose {
        ownedMediaController = null
        MediaController.releaseFuture(controllerFuture)
      }
    }
  }

  val activePlayer: Player? =
    playerOverride ?: if (isAudioPlaylist) ownedMediaController else ownedExoPlayer

  if (activePlayer != null) {
    LaunchedEffect(activePlayer, playlist, safeStartIndex, reuseExistingPlayback) {
      if (isAudioPlaylist) {
        audioPlaybackMode.applyTo(activePlayer)
      }
      val shouldReuseExisting = reuseExistingPlayback && !hasInitializedPlayback
      if (shouldReuseExisting) {
        val liveIndex = activePlayer.currentMediaItemIndex
        if (activePlayer.mediaItemCount > 0 && liveIndex in playlist.indices) {
          currentIndex = liveIndex
        }
        hasPlaybackError = false
        hasInitializedPlayback = true
      } else {
        val mediaItems = playlist.map { buildExoMediaItem(it) }
        val targetIndex =
          if (!hasInitializedPlayback) safeStartIndex else currentIndex.coerceIn(0, mediaItems.lastIndex)
        val targetPosMs = if (!hasInitializedPlayback) 0L else savedPositionMs.coerceAtLeast(0L)
        hasPlaybackError = false
        retriedWithoutMimeIndices = emptySet()
        durationMs = 0L
        currentPositionMs = 0L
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
        if (!isSeeking &&
          !(gestureOverlayState.isDragging &&
            gestureOverlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK)
        ) {
          currentPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        }
        bufferedPositionMs = activePlayer.bufferedPosition.coerceAtLeast(0L)
        durationMs =
          activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
      }

      val listener =
        object : Player.Listener {
          override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val idx = activePlayer.currentMediaItemIndex
            if (idx in playlist.indices) {
              currentIndex = idx
            }
            hasPlaybackError = false
            durationMs = 0L
            currentPositionMs = 0L
            bufferedPositionMs = 0L
            val size = activePlayer.videoSize
            hasVideoFrames = size.width > 0 && size.height > 0
            syncPlayerState()
          }

          override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncPlayerState()
          }

          override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
              hasVideoFrames = true
            }
          }

          override fun onTracksChanged(tracks: Tracks) {
            val hasSelectedVideoTrack =
              tracks.groups.any { group ->
                group.type == C.TRACK_TYPE_VIDEO && group.isSelected
              }
            val size = activePlayer.videoSize
            hasVideoFrames = hasSelectedVideoTrack && size.width > 0 && size.height > 0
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

          override fun onRepeatModeChanged(repeatMode: Int) {
            if (isAudioPlaylist && hasInitializedPlayback) {
              val synced =
                AudioPlaybackMode.fromPlayerState(
                  repeatMode = repeatMode,
                  shuffleModeEnabled = activePlayer.shuffleModeEnabled,
                )
              if (synced != audioPlaybackMode) {
                audioPlaybackMode = synced
                playbackModeStore?.saveMode(synced)
              }
            }
          }

          override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (isAudioPlaylist && hasInitializedPlayback) {
              val synced =
                AudioPlaybackMode.fromPlayerState(
                  repeatMode = activePlayer.repeatMode,
                  shuffleModeEnabled = shuffleModeEnabled,
                )
              if (synced != audioPlaybackMode) {
                audioPlaybackMode = synced
                playbackModeStore?.saveMode(synced)
              }
            }
          }

          override fun onPlayerError(error: PlaybackException) {
            val activeIdx =
              activePlayer.currentMediaItemIndex.takeIf { it in playlist.indices }
                ?: currentIndex.coerceIn(0, playlist.lastIndex)
            val activeItem = playlist.getOrNull(activeIdx)
            if (shouldRetryWithoutMimeTypeOverride(
                errorCode = error.errorCode,
                activeItem = activeItem,
                currentIndex = activeIdx,
                retriedIndices = retriedWithoutMimeIndices,
              ) && activeItem != null
            ) {
              retriedWithoutMimeIndices = retriedWithoutMimeIndices + activeIdx
              hasPlaybackError = false
              durationMs = 0L
              currentPositionMs = 0L
              val fallbackItem = buildExoMediaItem(activeItem.copy(mimeTypeOverride = null))
              val updatedItems =
                playlist.mapIndexed { index, item ->
                  if (index in retriedWithoutMimeIndices) {
                    buildExoMediaItem(item.copy(mimeTypeOverride = null))
                  } else {
                    buildExoMediaItem(item)
                  }
                }
              if (activePlayer.mediaItemCount > activeIdx) {
                runCatching { activePlayer.replaceMediaItem(activeIdx, fallbackItem) }
                  .onFailure { activePlayer.setMediaItems(updatedItems, activeIdx, 0L) }
              } else {
                activePlayer.setMediaItems(updatedItems, activeIdx, 0L)
              }
              activePlayer.seekTo(activeIdx, 0L)
              activePlayer.prepare()
              activePlayer.play()
            } else {
              hasPlaybackError = true
              isVideoPlaybackActive = false
              isPlaying = false
            }
          }

          override fun onEvents(player: Player, events: Player.Events) {
            if (hasInitializedPlayback && player.mediaItemCount > 0) {
              val idx = player.currentMediaItemIndex
              if (idx in playlist.indices && idx != currentIndex) {
                currentIndex = idx
              }
            }
            val size = player.videoSize
            if (size.width > 0 && size.height > 0) {
              hasVideoFrames = true
            }
            syncPlayerState()
          }
        }
      activePlayer.addListener(listener)
      val initialVideoSize = activePlayer.videoSize
      hasVideoFrames = initialVideoSize.width > 0 && initialVideoSize.height > 0
      syncPlayerState()
      onDispose {
        savedPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        activePlayer.removeListener(listener)
      }
    }

    LaunchedEffect(activePlayer, currentIndex) {
      while (true) {
        val isHorizontallyDragging =
          gestureOverlayState.isDragging &&
            gestureOverlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK
        if (!isSeeking && !isHorizontallyDragging) {
          currentPositionMs = activePlayer.currentPosition.coerceAtLeast(0L)
        }
        bufferedPositionMs = activePlayer.bufferedPosition.coerceAtLeast(0L)
        durationMs =
          activePlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
        delay(250L)
      }
    }

    DisposableEffect(lifecycleOwner, activePlayer, currentItem.isAudio) {
      val observer = LifecycleEventObserver { _, event ->
        if (!currentItem.isAudio &&
          (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP)
        ) {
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
      while (
        gestureOverlayState.isDragging &&
          gestureOverlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK
      ) {
        delay(250L)
      }
      delay(3000L)
      if (
        !(gestureOverlayState.isDragging &&
          gestureOverlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK)
      ) {
        controlsVisible = false
      }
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
          when {
            currentItem.isAudio && !hasPlaybackError -> Color(0xFF0A0F1F)
            hasPlaybackError -> MaterialTheme.colorScheme.background
            else -> Color.Black
          }
        )
  ) {
    if (currentItem.isAudio && !hasPlaybackError) {
      val backdropBlurModifier =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glassSettings.clampedBlurDp > 0f) {
          Modifier.blur(glassSettings.clampedBlurDp.dp)
        } else {
          Modifier
        }
      Box(
        modifier = Modifier.fillMaxSize().testTag("audio_liquid_backdrop"),
      ) {
        AnimatedLiquidMeshBackdrop(
          modifier = Modifier.fillMaxSize().then(backdropBlurModifier)
        )
        if (!hasVideoFrames) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = glassSettings.backdropScrimAlpha * 0.45f))
          )
        }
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
                this.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                setBackgroundColor(AndroidColor.TRANSPARENT)
                player = activePlayer
              }
            },
            update = { playerView ->
              if (playerView.player !== activePlayer) {
                playerView.player = activePlayer
              }
              playerView.useController = false
              playerView.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
              playerView.keepScreenOn = false
              playerView.setShutterBackgroundColor(AndroidColor.TRANSPARENT)
              playerView.setBackgroundColor(AndroidColor.TRANSPARENT)
            },
            modifier =
              Modifier.fillMaxSize()
                .testTag("audio_video_behind_glass")
                .alpha(if (hasVideoFrames) 1f else 0f)
                .then(backdropBlurModifier),
          )
        }
        if (hasVideoFrames) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .testTag("audio_video_scrim")
                .background(Color.Black.copy(alpha = glassSettings.backdropScrimAlpha))
          )
        }
      }
    } else if (activePlayer != null) {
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
        isGlassStyle = false,
        modifier = Modifier.align(Alignment.TopCenter),
      )
      return@Box
    }

    // Zero-delay unified gesture surface for video playback (disabled when locked or audio mode)
    if (!currentItem.isAudio) {
      VideoGestureTouchSurface(
        enabled = isVideoGestureLayerActive,
        activePlayer = activePlayer,
        durationMs = durationMs,
        audioManager = audioManager,
        maxStreamVolume = maxStreamVolume,
        activity = activity,
        overlayState = gestureOverlayState,
        onSingleTap = {
          val nextVisible = !controlsVisible
          controlsVisible = nextVisible
          if (nextVisible) {
            interactionToken++
          }
        },
        onDoubleTap = { zone, player ->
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
        onSeekCommitted = { targetMs ->
          currentPositionMs = targetMs
          if (controlsVisible) {
            interactionToken++
          }
        },
        onHorizontalDragEnded = {
          if (controlsVisible) {
            interactionToken++
          }
        },
        modifier = Modifier.fillMaxSize().testTag("player_video_gesture_surface"),
      )
    }

    val wrapPlaylist =
      isAudioPlaylist &&
        playlist.size > 1 &&
        (audioPlaybackMode == AudioPlaybackMode.LOOP_ALL ||
          audioPlaybackMode == AudioPlaybackMode.SHUFFLE)

    val skipToPreviousTrack: () -> Unit = {
      val player = activePlayer
      if (player != null) {
        hasPlaybackError = false
        if (player.hasPreviousMediaItem()) {
          player.seekToPreviousMediaItem()
        } else if (currentIndex > 0) {
          player.seekTo(currentIndex - 1, 0L)
        } else if (wrapPlaylist) {
          player.seekTo(playlist.lastIndex, 0L)
        }
        if (player.playbackState == Player.STATE_IDLE) {
          player.prepare()
          player.playWhenReady = true
        }
        val updatedIdx = player.currentMediaItemIndex
        if (updatedIdx in playlist.indices && updatedIdx != currentIndex) {
          currentIndex = updatedIdx
          durationMs = 0L
          currentPositionMs = 0L
        }
      }
    }

    val skipToNextTrack: () -> Unit = {
      val player = activePlayer
      if (player != null) {
        hasPlaybackError = false
        if (player.hasNextMediaItem()) {
          player.seekToNextMediaItem()
        } else if (currentIndex < playlist.lastIndex) {
          player.seekTo(currentIndex + 1, 0L)
        } else if (wrapPlaylist) {
          player.seekTo(0, 0L)
        }
        if (player.playbackState == Player.STATE_IDLE) {
          player.prepare()
          player.playWhenReady = true
        }
        val updatedIdx = player.currentMediaItemIndex
        if (updatedIdx in playlist.indices && updatedIdx != currentIndex) {
          currentIndex = updatedIdx
          durationMs = 0L
          currentPositionMs = 0L
        }
      }
    }

    if (currentItem.isAudio) {
      val canGoNext =
        (activePlayer?.hasNextMediaItem() == true) ||
          currentIndex < playlist.lastIndex ||
          wrapPlaylist
      val canGoPrevious =
        (activePlayer?.hasPreviousMediaItem() == true) || currentIndex > 0 || wrapPlaylist

      AudioGestureTouchSurface(
        enabled = !hasPlaybackError,
        audioManager = audioManager,
        maxStreamVolume = maxStreamVolume,
        canGoNext = canGoNext,
        canGoPrevious = canGoPrevious,
        gestureState = audioGestureState,
        onSwipeNext = skipToNextTrack,
        onSwipePrevious = skipToPreviousTrack,
        modifier = Modifier.fillMaxSize().testTag("player_audio_gesture_surface"),
      ) {
        AudioLiquidGlassCard(
          displayName = currentItem.displayName,
          subtitle =
            formatAudioCardSubtitle(
              artist = currentItem.artist,
              formatLabel = inferFormatLabel(currentItem),
            ),
          trackPosition = currentIndex + 1,
          totalTracks = playlist.size,
          positionMs =
            if (isSeeking) seekingPositionMs else currentPositionMs,
          bufferedPositionMs = bufferedPositionMs,
          durationMs = durationMs,
          isPlaying = isPlaying,
          canSkip = playlist.size > 1,
          playbackMode = audioPlaybackMode,
          glassTransparency = glassSettings.clampedTransparency,
          onCyclePlaybackMode = {
            val nextMode = audioPlaybackMode.next()
            audioPlaybackMode = nextMode
            playbackModeStore?.saveMode(nextMode)
            activePlayer?.let { nextMode.applyTo(it) }
          },
          cardTranslationXProvider = {
            if (audioGestureState.isHorizontalDragging) {
              audioGestureState.dragTranslationX
            } else {
              audioGestureState.releaseAnimatable.value
            }
          },
          onSeekChanged = { newPosMs ->
            isSeeking = true
            seekingPositionMs = newPosMs
          },
          onSeekFinished = {
            activePlayer?.seekTo(seekingPositionMs)
            currentPositionMs = seekingPositionMs
            isSeeking = false
          },
          onPreviousClick = skipToPreviousTrack,
          onPlayPauseClick = {
            val player = activePlayer ?: return@AudioLiquidGlassCard
            if (player.isPlaying) {
              player.pause()
            } else {
              player.play()
            }
          },
          onNextClick = skipToNextTrack,
          modifier = Modifier.fillMaxSize().padding(top = 56.dp, bottom = 8.dp),
        )
      }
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

    // Isolated drag overlays (brightness / volume / MX seek pill)
    if (!currentItem.isAudio && !isLocked) {
      VideoGestureOverlays(
        overlayState = gestureOverlayState,
        modifier = Modifier.fillMaxSize(),
      )
    } else if (currentItem.isAudio) {
      AudioGestureOverlays(
        gestureState = audioGestureState,
        modifier = Modifier.fillMaxSize(),
      )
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
        isGlassStyle = currentItem.isAudio,
        onMoreClick =
          if (currentItem.isAudio && !hasPlaybackError) {
            { showAudioGlassSettings = true }
          } else {
            null
          },
      )
    }

    if (currentItem.isAudio && !hasPlaybackError && showAudioGlassSettings) {
      AudioGlassSettingsSheet(
        settings = glassSettings,
        playbackMode = audioPlaybackMode,
        onTransparencyChange = { newTransparency ->
          val updated =
            LiquidGlassSettings(
              glassTransparency =
                newTransparency.coerceIn(
                  LiquidGlassSettings.MIN_GLASS_TRANSPARENCY,
                  LiquidGlassSettings.MAX_GLASS_TRANSPARENCY,
                ),
              glassBlurDp = glassSettings.clampedBlurDp,
            )
          glassSettings = updated
          glassSettingsStore?.saveSettings(updated)
        },
        onBlurChange = { newBlurDp ->
          val updated =
            LiquidGlassSettings(
              glassTransparency = glassSettings.clampedTransparency,
              glassBlurDp =
                newBlurDp.coerceIn(
                  LiquidGlassSettings.MIN_GLASS_BLUR_DP,
                  LiquidGlassSettings.MAX_GLASS_BLUR_DP,
                ),
            )
          glassSettings = updated
          glassSettingsStore?.saveSettings(updated)
        },
        onSelectPlaybackMode = { mode ->
          audioPlaybackMode = mode
          playbackModeStore?.saveMode(mode)
          activePlayer?.let { mode.applyTo(it) }
        },
        onResetDefaults = {
          val reset = glassSettingsStore?.resetDefaults() ?: LiquidGlassSettings()
          glassSettings = reset
        },
        onDismiss = { showAudioGlassSettings = false },
      )
    }

    // Bottom VLC controls bar (video mode only; audio mode uses controls inside the Liquid Glass card)
    AnimatedVisibility(
      visible = showOverlayControls && !currentItem.isAudio,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter),
    ) {
      VlcBottomControlsBar(
        positionMs = if (isSeeking) seekingPositionMs else currentPositionMs,
        liveDragSeekMsProvider = {
          if (!isSeeking &&
            gestureOverlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK
          ) {
            gestureOverlayState.horizontalSeekTargetMs
          } else {
            null
          }
        },
        bufferedPositionMs = bufferedPositionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        isAudio = false,
        canSkip = playlist.size > 1,
        onControlsInteracted = bumpControlsTimer,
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
          gestureOverlayState.isDragging = false
          gestureOverlayState.gestureOverlayType = GestureOverlayType.NONE
        },
        onPreviousClick = {
          skipToPreviousTrack()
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
          skipToNextTrack()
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
  bufferedPositionMs: Long,
  durationMs: Long,
  isPlaying: Boolean,
  isAudio: Boolean,
  canSkip: Boolean,
  onControlsInteracted: () -> Unit,
  onSeekChanged: (Long) -> Unit,
  onSeekFinished: () -> Unit,
  onLockClick: () -> Unit,
  onPreviousClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onNextClick: () -> Unit,
  onResizeModeClick: () -> Unit,
  onRotateClick: () -> Unit,
  modifier: Modifier = Modifier,
  liveDragSeekMsProvider: () -> Long? = { null },
) {
  val safeDurationMs = durationMs.coerceAtLeast(0L)
  val livePositionMs = liveDragSeekMsProvider() ?: positionMs
  val clampedPosMs =
    if (safeDurationMs > 0L) livePositionMs.coerceIn(0L, safeDurationMs)
    else livePositionMs.coerceAtLeast(0L)
  var showRemainingTime by rememberSaveable { mutableStateOf(true) }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(
            colors =
              listOf(
                Color.Transparent,
                Color.Black.copy(alpha = 0.62f),
                Color.Black.copy(alpha = 0.90f),
              )
          )
        )
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = MediaFormatting.formatDuration(clampedPosMs),
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Medium,
          ),
        color = Color.White,
        modifier = Modifier.widthIn(min = 48.dp),
      )

      SlimPlayerSeekBar(
        positionMs = clampedPosMs,
        bufferedPositionMs = bufferedPositionMs,
        durationMs = safeDurationMs,
        enabled = safeDurationMs > 0L,
        onSeekChanged = onSeekChanged,
        onSeekFinished = onSeekFinished,
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
      )

      Text(
        text =
          if (showRemainingTime && safeDurationMs > 0L) {
            PlayerGestureUtils.formatRemainingDuration(clampedPosMs, safeDurationMs)
          } else {
            MediaFormatting.formatDuration(safeDurationMs)
          },
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Medium,
          ),
        color = Color.White.copy(alpha = 0.88f),
        textAlign = TextAlign.End,
        modifier =
          Modifier.widthIn(min = 54.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
              enabled = safeDurationMs > 0L,
              onClickLabel = stringResource(R.string.player_toggle_time_mode),
            ) {
              showRemainingTime = !showRemainingTime
              onControlsInteracted()
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
      horizontalArrangement = if (!isAudio) Arrangement.SpaceBetween else Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (!isAudio) {
        GlassPlayerIconButton(
          onClick = onLockClick,
          contentDescription = stringResource(R.string.player_action_lock_screen),
          icon = Icons.Rounded.Lock,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassPlayerIconButton(
          onClick = onPreviousClick,
          enabled = canSkip,
          contentDescription = stringResource(R.string.player_action_previous),
          icon = Icons.Rounded.SkipPrevious,
          iconSize = 24.dp,
        )

        Surface(
          onClick = onPlayPauseClick,
          shape = CircleShape,
          color = VlcAccentOrange,
          border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
          shadowElevation = 6.dp,
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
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

        GlassPlayerIconButton(
          onClick = onNextClick,
          enabled = canSkip,
          contentDescription = stringResource(R.string.player_action_next),
          icon = Icons.Rounded.SkipNext,
          iconSize = 24.dp,
        )
      }

      if (!isAudio) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          GlassPlayerIconButton(
            onClick = onResizeModeClick,
            contentDescription = stringResource(R.string.player_action_resize_mode),
            icon = Icons.Rounded.AspectRatio,
          )
          GlassPlayerIconButton(
            onClick = onRotateClick,
            contentDescription = stringResource(R.string.player_action_rotate_screen),
            icon = Icons.Rounded.ScreenRotation,
          )
        }
      }
    }
  }
}

@Composable
private fun SlimPlayerSeekBar(
  positionMs: Long,
  bufferedPositionMs: Long,
  durationMs: Long,
  enabled: Boolean,
  onSeekChanged: (Long) -> Unit,
  onSeekFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isDragging by remember { mutableStateOf(false) }
  var dragFraction by remember { mutableFloatStateOf(0f) }

  val safeDurationMs = durationMs.coerceAtLeast(0L)
  val rawProgressFraction =
    if (safeDurationMs > 0L) (positionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    else 0f
  val displayFraction = if (isDragging) dragFraction else rawProgressFraction
  val bufferedFraction =
    if (safeDurationMs > 0L) {
      (bufferedPositionMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
      0f
    }

  val thumbDiameter by animateDpAsState(
    targetValue = if (isDragging) 16.dp else 12.dp,
    label = "seekbar_thumb_size",
  )

  fun fractionToPositionMs(fraction: Float): Long {
    if (safeDurationMs <= 0L) return 0L
    return (fraction.coerceIn(0f, 1f) * safeDurationMs.toFloat()).roundToLong()
  }

  Box(
    modifier =
      modifier
        .height(28.dp)
        .then(
          if (enabled && safeDurationMs > 0L) {
            Modifier.pointerInput(safeDurationMs) {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                down.consume()
                val width = size.width.toFloat().coerceAtLeast(1f)
                isDragging = true
                val startFraction = (down.position.x / width).coerceIn(0f, 1f)
                dragFraction = startFraction
                onSeekChanged(fractionToPositionMs(startFraction))

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change =
                      event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if (!change.pressed) {
                      val finalFraction = (change.position.x / width).coerceIn(0f, 1f)
                      dragFraction = finalFraction
                      onSeekChanged(fractionToPositionMs(finalFraction))
                      change.consume()
                      break
                    }
                    if (change.position.x != change.previousPosition.x ||
                      change.position.y != change.previousPosition.y
                    ) {
                      val fraction = (change.position.x / width).coerceIn(0f, 1f)
                      dragFraction = fraction
                      onSeekChanged(fractionToPositionMs(fraction))
                    }
                    change.consume()
                  }
                } finally {
                  if (isDragging) {
                    isDragging = false
                    onSeekFinished()
                  }
                }
              }
            }
          } else {
            Modifier
          }
        ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(28.dp)) {
      val centerY = size.height / 2f
      val horizontalPad = 8.dp.toPx()
      val trackStart = horizontalPad
      val trackEnd = (size.width - horizontalPad).coerceAtLeast(trackStart + 1f)
      val trackSpan = trackEnd - trackStart
      val trackStroke = 3.dp.toPx()

      drawLine(
        color = Color.White.copy(alpha = if (enabled) 0.24f else 0.14f),
        start = Offset(trackStart, centerY),
        end = Offset(trackEnd, centerY),
        strokeWidth = trackStroke,
        cap = StrokeCap.Round,
      )

      if (enabled && bufferedFraction > 0f) {
        val bufferedX = trackStart + trackSpan * bufferedFraction
        drawLine(
          color = Color.White.copy(alpha = 0.42f),
          start = Offset(trackStart, centerY),
          end = Offset(bufferedX, centerY),
          strokeWidth = trackStroke,
          cap = StrokeCap.Round,
        )
      }

      if (enabled && displayFraction > 0f) {
        val activeX = trackStart + trackSpan * displayFraction
        drawLine(
          color = VlcAccentOrange.copy(alpha = 0.34f),
          start = Offset(trackStart, centerY),
          end = Offset(activeX, centerY),
          strokeWidth = 6.dp.toPx(),
          cap = StrokeCap.Round,
        )
        drawLine(
          color = VlcAccentOrange,
          start = Offset(trackStart, centerY),
          end = Offset(activeX, centerY),
          strokeWidth = trackStroke,
          cap = StrokeCap.Round,
        )
      }

      val thumbX = trackStart + trackSpan * displayFraction
      val thumbRadius = thumbDiameter.toPx() / 2f
      if (isDragging && enabled) {
        drawCircle(
          color = VlcAccentOrange.copy(alpha = 0.28f),
          radius = thumbRadius + 4.dp.toPx(),
          center = Offset(thumbX, centerY),
        )
      }
      drawCircle(
        color = if (enabled) VlcAccentOrange else Color.White.copy(alpha = 0.45f),
        radius = thumbRadius,
        center = Offset(thumbX, centerY),
      )
      drawCircle(
        color = Color.White.copy(alpha = if (enabled) 0.90f else 0.55f),
        radius = (thumbRadius * 0.42f).coerceAtLeast(1.5.dp.toPx()),
        center = Offset(thumbX, centerY),
      )
    }
  }
}

@Composable
private fun GlassPlayerIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tint: Color = Color.White,
  buttonSize: Dp = 40.dp,
  iconSize: Dp = 20.dp,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = Color.Black.copy(alpha = if (enabled) 0.48f else 0.28f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.14f else 0.06f)),
    modifier = modifier.size(buttonSize),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (enabled) tint else Color.White.copy(alpha = 0.38f),
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
private fun MxHorizontalSeekOverlay(
  targetPositionMs: Long,
  deltaMs: Long,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Color.Black.copy(alpha = 0.72f))
        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = MediaFormatting.formatDuration(targetPositionMs),
        style =
          MaterialTheme.typography.headlineSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.Bold,
          ),
        color = Color.White,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = PlayerGestureUtils.formatSeekDeltaBadge(deltaMs),
        style =
          MaterialTheme.typography.titleSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold,
          ),
        color = VlcAccentOrange,
      )
    }
  }
}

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

  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(20.dp))
        .background(Color.Black.copy(alpha = 0.72f))
        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp)),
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

private fun resolveInitialBrightness(
  activity: Activity?,
  context: Context,
): Float {
  val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
  if (windowBrightness >= 0f) {
    return PlayerGestureUtils.resolveEffectiveBrightness(windowBrightness, 128)
  }
  val sysBrightness =
    runCatching {
      Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128)
  return PlayerGestureUtils.resolveEffectiveBrightness(windowBrightness, sysBrightness)
}

private fun applyWindowBrightness(
  activity: Activity?,
  brightness: Float,
) {
  activity?.window?.let { win ->
    win.attributes = win.attributes.apply { screenBrightness = brightness }
  }
}

@Composable
private fun VideoGestureTouchSurface(
  enabled: Boolean,
  activePlayer: Player?,
  durationMs: Long,
  audioManager: AudioManager?,
  maxStreamVolume: Int,
  activity: Activity?,
  overlayState: VideoGestureOverlayState,
  onSingleTap: () -> Unit,
  onDoubleTap: (TapZone, Player) -> Unit,
  onSeekCommitted: (Long) -> Unit,
  onHorizontalDragEnded: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val latestPlayer by rememberUpdatedState(activePlayer)
  val latestDurationMs by rememberUpdatedState(durationMs)
  val latestOnSingleTap by rememberUpdatedState(onSingleTap)
  val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)
  val latestOnSeekCommitted by rememberUpdatedState(onSeekCommitted)
  val latestOnHorizontalDragEnded by rememberUpdatedState(onHorizontalDragEnded)

  Box(
    modifier =
      modifier.then(
        if (enabled) {
          Modifier.pointerInput(audioManager, maxStreamVolume, activity, overlayState) {
            val touchSlop = minOf(viewConfiguration.touchSlop, 6.dp.toPx())
            val doubleTapSlop = (viewConfiguration.touchSlop * 4f).coerceAtLeast(48f)
            val doubleTapTimeoutMs = viewConfiguration.doubleTapTimeoutMillis
            coroutineScope {
              var pendingSingleTapJob: Job? = null
              var lastTapUptimeMs = 0L
              var lastTapPosition = Offset.Zero

              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                val downX = down.position.x
                val downY = down.position.y
                var dragMode: GestureDragMode? = null
                var totalDragX = 0f
                var horizontalStartPosMs = 0L
                var dragDurationMs = 0L
                var seekCommitted = false
                var dragBrightness = 0.5f
                var dragVolumeAccumulator = 0f
                var lastAppliedStreamVolume = -1

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change =
                      event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break

                    if (change.isConsumed) {
                      break
                    }

                    if (!change.pressed) {
                      when (dragMode) {
                        GestureDragMode.HORIZONTAL_SEEK -> {
                          val player = latestPlayer
                          if (player != null) {
                            val committedMs = overlayState.horizontalSeekTargetMs
                            player.seekTo(committedMs)
                            latestOnSeekCommitted(committedMs)
                            seekCommitted = true
                          }
                          overlayState.isDragging = false
                          overlayState.gestureOverlayType = GestureOverlayType.NONE
                          latestOnHorizontalDragEnded()
                        }

                        GestureDragMode.LEFT_BRIGHTNESS -> {
                          overlayState.isDragging = false
                          overlayState.hideToken++
                        }

                        GestureDragMode.RIGHT_VOLUME -> {
                          overlayState.isDragging = false
                          overlayState.hideToken++
                        }

                        null -> {
                          val upTime = change.uptimeMillis
                          val isDoubleTap =
                            pendingSingleTapJob?.isActive == true &&
                              (upTime - lastTapUptimeMs) <= doubleTapTimeoutMs &&
                              (change.position - lastTapPosition).getDistance() <= doubleTapSlop
                          if (isDoubleTap) {
                            pendingSingleTapJob?.cancel()
                            pendingSingleTapJob = null
                            lastTapUptimeMs = 0L
                            val player = latestPlayer
                            if (player != null) {
                              val zone =
                                PlayerGestureUtils.determineTapZone(
                                  offsetX = change.position.x,
                                  containerWidth = size.width.toFloat(),
                                )
                              latestOnDoubleTap(zone, player)
                            }
                          } else {
                            pendingSingleTapJob?.cancel()
                            lastTapUptimeMs = upTime
                            lastTapPosition = change.position
                            pendingSingleTapJob =
                              launch {
                                delay(doubleTapTimeoutMs)
                                latestOnSingleTap()
                              }
                          }
                          change.consume()
                        }
                      }
                      break
                    }

                    if (dragMode == null) {
                      val dx = change.position.x - downX
                      val dy = change.position.y - downY
                      val absDx = abs(dx)
                      val absDy = abs(dy)
                      if (absDx > touchSlop || absDy > touchSlop) {
                        pendingSingleTapJob?.cancel()
                        pendingSingleTapJob = null
                        lastTapUptimeMs = 0L

                        if (absDx > absDy) {
                          val player = latestPlayer
                          if (player != null) {
                            dragMode = GestureDragMode.HORIZONTAL_SEEK
                            horizontalStartPosMs = player.currentPosition.coerceAtLeast(0L)
                            dragDurationMs =
                              player.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                                ?: latestDurationMs
                            totalDragX = dx
                            val rawDelta =
                              PlayerGestureUtils.calculateHorizontalSeekDeltaMs(
                                totalDragX = totalDragX,
                                containerWidth = size.width.toFloat(),
                              )
                            val target =
                              PlayerGestureUtils.calculateClampedSeekPosition(
                                currentMs = horizontalStartPosMs,
                                deltaMs = rawDelta,
                                durationMs = dragDurationMs,
                              )
                            overlayState.horizontalSeekTargetMs = target
                            overlayState.horizontalSeekDeltaMs = target - horizontalStartPosMs
                            overlayState.isDragging = true
                            overlayState.gestureOverlayType = GestureOverlayType.HORIZONTAL_SEEK
                            change.consume()
                          }
                        } else {
                          val side =
                            PlayerGestureUtils.determineVerticalDragSide(
                              startX = downX,
                              containerWidth = size.width.toFloat(),
                            )
                          when (side) {
                            VerticalDragSide.LEFT_BRIGHTNESS -> {
                              dragMode = GestureDragMode.LEFT_BRIGHTNESS
                              val initialBrightness =
                                resolveInitialBrightness(activity = activity, context = context)
                              dragBrightness =
                                PlayerGestureUtils.calculateNextBrightness(
                                  currentBrightness = initialBrightness,
                                  dragDeltaY = dy,
                                  dragAreaHeightPx = size.height.toFloat(),
                                )
                              overlayState.activeBrightness = dragBrightness
                              applyWindowBrightness(activity, dragBrightness)
                              overlayState.isDragging = true
                              overlayState.gestureOverlayType = GestureOverlayType.BRIGHTNESS
                              change.consume()
                            }

                            VerticalDragSide.RIGHT_VOLUME -> {
                              if (audioManager != null) {
                                dragMode = GestureDragMode.RIGHT_VOLUME
                                val currentVol =
                                  audioManager
                                    .getStreamVolume(AudioManager.STREAM_MUSIC)
                                    .coerceIn(0, maxStreamVolume)
                                lastAppliedStreamVolume = currentVol
                                dragVolumeAccumulator =
                                  PlayerGestureUtils.calculateNextVolumeAccumulator(
                                    currentAccumulator = currentVol.toFloat(),
                                    dragDeltaY = dy,
                                    dragAreaHeightPx = size.height.toFloat(),
                                    maxVolume = maxStreamVolume,
                                  )
                                overlayState.activeVolume =
                                  (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(
                                    0f,
                                    1f,
                                  )
                                val newIntVolume =
                                  PlayerGestureUtils.resolveVolumeStepIfChanged(
                                    accumulator = dragVolumeAccumulator,
                                    maxVolume = maxStreamVolume,
                                    lastAppliedStep = lastAppliedStreamVolume,
                                  )
                                if (newIntVolume != null) {
                                  audioManager.setStreamVolume(
                                    AudioManager.STREAM_MUSIC,
                                    newIntVolume,
                                    0,
                                  )
                                  lastAppliedStreamVolume = newIntVolume
                                }
                                overlayState.isDragging = true
                                overlayState.gestureOverlayType = GestureOverlayType.VOLUME
                                change.consume()
                              }
                            }

                            null -> Unit
                          }
                        }
                      }
                    } else {
                      val delta = change.positionChange()
                      when (dragMode) {
                        GestureDragMode.HORIZONTAL_SEEK -> {
                          if (delta.x != 0f) {
                            change.consume()
                            totalDragX += delta.x
                            val rawDelta =
                              PlayerGestureUtils.calculateHorizontalSeekDeltaMs(
                                totalDragX = totalDragX,
                                containerWidth = size.width.toFloat(),
                              )
                            val target =
                              PlayerGestureUtils.calculateClampedSeekPosition(
                                currentMs = horizontalStartPosMs,
                                deltaMs = rawDelta,
                                durationMs = dragDurationMs,
                              )
                            overlayState.horizontalSeekTargetMs = target
                            overlayState.horizontalSeekDeltaMs = target - horizontalStartPosMs
                          }
                        }

                        GestureDragMode.LEFT_BRIGHTNESS -> {
                          if (delta.y != 0f) {
                            change.consume()
                            dragBrightness =
                              PlayerGestureUtils.calculateNextBrightness(
                                currentBrightness = dragBrightness,
                                dragDeltaY = delta.y,
                                dragAreaHeightPx = size.height.toFloat(),
                              )
                            overlayState.activeBrightness = dragBrightness
                            applyWindowBrightness(activity, dragBrightness)
                          }
                        }

                        GestureDragMode.RIGHT_VOLUME -> {
                          if (audioManager != null && delta.y != 0f) {
                            change.consume()
                            dragVolumeAccumulator =
                              PlayerGestureUtils.calculateNextVolumeAccumulator(
                                currentAccumulator = dragVolumeAccumulator,
                                dragDeltaY = delta.y,
                                dragAreaHeightPx = size.height.toFloat(),
                                maxVolume = maxStreamVolume,
                              )
                            overlayState.activeVolume =
                              (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(0f, 1f)
                            val newIntVolume =
                              PlayerGestureUtils.resolveVolumeStepIfChanged(
                                accumulator = dragVolumeAccumulator,
                                maxVolume = maxStreamVolume,
                                lastAppliedStep = lastAppliedStreamVolume,
                              )
                            if (newIntVolume != null) {
                              audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                newIntVolume,
                                0,
                              )
                              lastAppliedStreamVolume = newIntVolume
                            }
                          }
                        }
                      }
                    }
                  }
                } finally {
                  when (dragMode) {
                    GestureDragMode.HORIZONTAL_SEEK -> {
                      if (!seekCommitted) {
                        overlayState.isDragging = false
                        if (overlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK) {
                          overlayState.gestureOverlayType = GestureOverlayType.NONE
                        }
                      }
                    }

                    GestureDragMode.LEFT_BRIGHTNESS,
                    GestureDragMode.RIGHT_VOLUME -> {
                      if (overlayState.isDragging) {
                        overlayState.isDragging = false
                        overlayState.hideToken++
                      }
                    }

                    null -> Unit
                  }
                }
              }
            }
          }
        } else {
          Modifier
        }
      )
  )
}

@Composable
private fun VideoGestureOverlays(
  overlayState: VideoGestureOverlayState,
  modifier: Modifier = Modifier,
) {
  LaunchedEffect(overlayState.hideToken, overlayState.isDragging, overlayState.gestureOverlayType) {
    val type = overlayState.gestureOverlayType
    if ((type == GestureOverlayType.BRIGHTNESS || type == GestureOverlayType.VOLUME) &&
      !overlayState.isDragging
    ) {
      delay(900L)
      if (!overlayState.isDragging && overlayState.gestureOverlayType == type) {
        overlayState.gestureOverlayType = GestureOverlayType.NONE
      }
    }
  }

  Box(modifier = modifier) {
    HorizontalSeekOverlaySlot(
      overlayState = overlayState,
      modifier = Modifier.align(Alignment.Center),
    )
    BrightnessOverlaySlot(
      overlayState = overlayState,
      modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
    )
    VolumeOverlaySlot(
      overlayState = overlayState,
      modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp),
    )
  }
}

@Composable
private fun HorizontalSeekOverlaySlot(
  overlayState: VideoGestureOverlayState,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = overlayState.gestureOverlayType == GestureOverlayType.HORIZONTAL_SEEK,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    MxHorizontalSeekOverlay(
      targetPositionMs = overlayState.horizontalSeekTargetMs,
      deltaMs = overlayState.horizontalSeekDeltaMs,
    )
  }
}

@Composable
private fun BrightnessOverlaySlot(
  overlayState: VideoGestureOverlayState,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = overlayState.gestureOverlayType == GestureOverlayType.BRIGHTNESS,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    VlcBrightnessOverlay(brightnessRatioProvider = { overlayState.activeBrightness })
  }
}

@Composable
private fun VolumeOverlaySlot(
  overlayState: VideoGestureOverlayState,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = overlayState.gestureOverlayType == GestureOverlayType.VOLUME,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    VlcVolumeOverlay(volumeRatioProvider = { overlayState.activeVolume })
  }
}

@Composable
private fun VlcBrightnessOverlay(
  brightnessRatioProvider: () -> Float,
  modifier: Modifier = Modifier,
) {
  val clamped = brightnessRatioProvider().coerceIn(0f, 1f)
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
    modifier = modifier.testTag("vlc_brightness_overlay"),
  )
}

@Composable
private fun VlcVolumeOverlay(
  volumeRatioProvider: () -> Float,
  modifier: Modifier = Modifier,
  isGlassStyle: Boolean = false,
) {
  val clamped = volumeRatioProvider().coerceIn(0f, 1f)
  val percent = (clamped * 100f).roundToInt()

  VlcVerticalMeterOverlay(
    fillRatio = clamped,
    percentText = stringResource(R.string.player_volume_percent, percent),
    icon =
      if (percent == 0) Icons.AutoMirrored.Rounded.VolumeOff
      else Icons.AutoMirrored.Rounded.VolumeUp,
    isGlassStyle = isGlassStyle,
    modifier = modifier.testTag("vlc_volume_overlay"),
  )
}

@Composable
private fun VlcVerticalMeterOverlay(
  fillRatio: Float,
  percentText: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  isGlassStyle: Boolean = false,
) {
  val clamped = fillRatio.coerceIn(0f, 1f)
  val shape = RoundedCornerShape(20.dp)
  val containerModifier =
    if (isGlassStyle) {
      modifier
        .clip(shape)
        .background(Color(0xFF10141E).copy(alpha = 0.56f))
        .background(Color.White.copy(alpha = 0.12f))
        .border(
          1.dp,
          Brush.linearGradient(
            listOf(
              Color.White.copy(alpha = 0.45f),
              Color.White.copy(alpha = 0.08f),
              Color.White.copy(alpha = 0.25f),
            )
          ),
          shape,
        )
    } else {
      modifier
        .clip(shape)
        .background(Color.Black.copy(alpha = 0.76f))
        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
    }
  val activeBarColor = if (isGlassStyle) Color(0xFF67E8F9) else VlcAccentOrange

  Box(modifier = containerModifier) {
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

      Canvas(modifier = Modifier.width(8.dp).height(120.dp)) {
        val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        drawRoundRect(
          color = Color.White.copy(alpha = 0.22f),
          cornerRadius = corner,
        )
        val fillHeight = size.height * clamped
        if (fillHeight > 0f) {
          drawRoundRect(
            color = activeBarColor,
            topLeft = Offset(0f, size.height - fillHeight),
            size = Size(size.width, fillHeight),
            cornerRadius = corner,
          )
        }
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
private fun AudioGestureTouchSurface(
  enabled: Boolean,
  audioManager: AudioManager?,
  maxStreamVolume: Int,
  canGoNext: Boolean,
  canGoPrevious: Boolean,
  gestureState: AudioGestureState,
  onSwipeNext: () -> Unit,
  onSwipePrevious: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val latestCanGoNext by rememberUpdatedState(canGoNext)
  val latestCanGoPrevious by rememberUpdatedState(canGoPrevious)
  val latestOnSwipeNext by rememberUpdatedState(onSwipeNext)
  val latestOnSwipePrevious by rememberUpdatedState(onSwipePrevious)

  Box(
    modifier =
      modifier.then(
        if (enabled) {
          Modifier.pointerInput(audioManager, maxStreamVolume, gestureState) {
            val touchSlop = minOf(viewConfiguration.touchSlop, 6.dp.toPx())
            val swipeThresholdPx = 72.dp.toPx()
            val flingVelocityThresholdPx = 550.dp.toPx()
            val maxCardTranslationPx = 140.dp.toPx()

            coroutineScope {
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                val downX = down.position.x
                val downY = down.position.y
                var isHorizontalLocked = false
                var isVerticalLocked = false
                var totalDragX = 0f
                var dragVolumeAccumulator = 0f
                var lastAppliedStreamVolume = -1
                val velocityTracker = VelocityTracker().apply {
                  addPosition(down.uptimeMillis, down.position)
                }

                try {
                  while (true) {
                    val event = awaitPointerEvent()
                    val change =
                      event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break

                    if (change.isConsumed) {
                      break
                    }

                    velocityTracker.addPosition(change.uptimeMillis, change.position)

                    if (!change.pressed) {
                      if (isHorizontalLocked) {
                        val endTranslation = gestureState.dragTranslationX
                        val velocityX = velocityTracker.calculateVelocity().x
                        val direction =
                          PlayerGestureUtils.resolveAudioTrackSwipe(
                            totalDragX = totalDragX,
                            velocityX = velocityX,
                            distanceThresholdPx = swipeThresholdPx,
                            velocityThresholdPxPerSec = flingVelocityThresholdPx,
                            canGoNext = latestCanGoNext,
                            canGoPrevious = latestCanGoPrevious,
                          )
                        when (direction) {
                          AudioSwipeDirection.NEXT -> latestOnSwipeNext()
                          AudioSwipeDirection.PREVIOUS -> latestOnSwipePrevious()
                          null -> Unit
                        }
                        gestureState.swipeHintDirection = null
                        gestureState.isHorizontalDragging = false
                        gestureState.dragTranslationX = 0f
                        launch {
                          gestureState.releaseAnimatable.snapTo(endTranslation)
                          gestureState.releaseAnimatable.animateTo(
                            targetValue = 0f,
                            animationSpec =
                              spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                              ),
                          )
                        }
                        change.consume()
                      } else if (isVerticalLocked) {
                        gestureState.isVolumeDragging = false
                        gestureState.volumeHideToken++
                        change.consume()
                      }
                      break
                    }

                    if (!isHorizontalLocked && !isVerticalLocked) {
                      val dx = change.position.x - downX
                      val dy = change.position.y - downY
                      val absDx = abs(dx)
                      val absDy = abs(dy)
                      if (absDx > touchSlop || absDy > touchSlop) {
                        if (absDx > absDy) {
                          isHorizontalLocked = true
                          totalDragX = dx
                          launch { gestureState.releaseAnimatable.stop() }
                          gestureState.isHorizontalDragging = true
                          gestureState.dragTranslationX =
                            PlayerGestureUtils.calculateAudioCardTranslationX(
                              totalDragX = totalDragX,
                              canGoNext = latestCanGoNext,
                              canGoPrevious = latestCanGoPrevious,
                              maxTranslationPx = maxCardTranslationPx,
                            )
                          gestureState.swipeHintDirection =
                            when {
                              totalDragX < -12f && latestCanGoNext -> AudioSwipeDirection.NEXT
                              totalDragX > 12f && latestCanGoPrevious -> AudioSwipeDirection.PREVIOUS
                              else -> null
                            }
                          change.consume()
                        } else if (audioManager != null) {
                          isVerticalLocked = true
                          val currentVol =
                            audioManager
                              .getStreamVolume(AudioManager.STREAM_MUSIC)
                              .coerceIn(0, maxStreamVolume)
                          lastAppliedStreamVolume = currentVol
                          dragVolumeAccumulator =
                            PlayerGestureUtils.calculateNextVolumeAccumulator(
                              currentAccumulator = currentVol.toFloat(),
                              dragDeltaY = dy,
                              dragAreaHeightPx = size.height.toFloat(),
                              maxVolume = maxStreamVolume,
                            )
                          gestureState.activeVolume =
                            (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(0f, 1f)
                          val newIntVolume =
                            PlayerGestureUtils.resolveVolumeStepIfChanged(
                              accumulator = dragVolumeAccumulator,
                              maxVolume = maxStreamVolume,
                              lastAppliedStep = lastAppliedStreamVolume,
                            )
                          if (newIntVolume != null) {
                            audioManager.setStreamVolume(
                              AudioManager.STREAM_MUSIC,
                              newIntVolume,
                              0,
                            )
                            lastAppliedStreamVolume = newIntVolume
                          }
                          gestureState.isVolumeDragging = true
                          gestureState.isVolumeVisible = true
                          change.consume()
                        }
                      }
                    } else if (isHorizontalLocked) {
                      val delta = change.positionChange()
                      if (delta.x != 0f) {
                        change.consume()
                        totalDragX += delta.x
                        gestureState.dragTranslationX =
                          PlayerGestureUtils.calculateAudioCardTranslationX(
                            totalDragX = totalDragX,
                            canGoNext = latestCanGoNext,
                            canGoPrevious = latestCanGoPrevious,
                            maxTranslationPx = maxCardTranslationPx,
                          )
                        gestureState.swipeHintDirection =
                          when {
                            totalDragX < -12f && latestCanGoNext -> AudioSwipeDirection.NEXT
                            totalDragX > 12f && latestCanGoPrevious -> AudioSwipeDirection.PREVIOUS
                            else -> null
                          }
                      }
                    } else if (isVerticalLocked && audioManager != null) {
                      val delta = change.positionChange()
                      if (delta.y != 0f) {
                        change.consume()
                        dragVolumeAccumulator =
                          PlayerGestureUtils.calculateNextVolumeAccumulator(
                            currentAccumulator = dragVolumeAccumulator,
                            dragDeltaY = delta.y,
                            dragAreaHeightPx = size.height.toFloat(),
                            maxVolume = maxStreamVolume,
                          )
                        gestureState.activeVolume =
                          (dragVolumeAccumulator / maxStreamVolume.toFloat()).coerceIn(0f, 1f)
                        val newIntVolume =
                          PlayerGestureUtils.resolveVolumeStepIfChanged(
                            accumulator = dragVolumeAccumulator,
                            maxVolume = maxStreamVolume,
                            lastAppliedStep = lastAppliedStreamVolume,
                          )
                        if (newIntVolume != null) {
                          audioManager.setStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            newIntVolume,
                            0,
                          )
                          lastAppliedStreamVolume = newIntVolume
                        }
                      }
                    }
                  }
                } finally {
                  if (isHorizontalLocked && gestureState.isHorizontalDragging) {
                    gestureState.isHorizontalDragging = false
                    gestureState.swipeHintDirection = null
                    gestureState.dragTranslationX = 0f
                    launch { gestureState.releaseAnimatable.animateTo(0f) }
                  }
                  if (isVerticalLocked && gestureState.isVolumeDragging) {
                    gestureState.isVolumeDragging = false
                    gestureState.volumeHideToken++
                  }
                }
              }
            }
          }
        } else {
          Modifier
        }
      ),
  ) {
    content()
  }
}

@Composable
private fun AudioGestureOverlays(
  gestureState: AudioGestureState,
  modifier: Modifier = Modifier,
) {
  LaunchedEffect(
    gestureState.volumeHideToken,
    gestureState.isVolumeDragging,
    gestureState.isVolumeVisible,
  ) {
    if (gestureState.isVolumeVisible && !gestureState.isVolumeDragging) {
      delay(900L)
      if (!gestureState.isVolumeDragging) {
        gestureState.isVolumeVisible = false
      }
    }
  }

  Box(modifier = modifier) {
    AudioSwipeHintSlot(
      gestureState = gestureState,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 28.dp),
    )
    AudioVolumeOverlaySlot(
      gestureState = gestureState,
      modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp),
    )
  }
}

@Composable
private fun AudioSwipeHintSlot(
  gestureState: AudioGestureState,
  modifier: Modifier = Modifier,
) {
  val direction = gestureState.swipeHintDirection
  AnimatedVisibility(
    visible = direction != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    direction?.let { activeDir ->
      val shape = RoundedCornerShape(20.dp)
      val isNext = activeDir == AudioSwipeDirection.NEXT
      Box(
        modifier =
          Modifier.testTag("audio_swipe_hint")
            .clip(shape)
            .background(Color(0xFF10141E).copy(alpha = 0.62f))
            .background(Color.White.copy(alpha = 0.14f))
            .border(
              1.dp,
              Brush.linearGradient(
                listOf(
                  Color.White.copy(alpha = 0.48f),
                  Color.White.copy(alpha = 0.10f),
                  Color.White.copy(alpha = 0.28f),
                )
              ),
              shape,
            ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (!isNext) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = null,
              tint = Color(0xFF67E8F9),
              modifier = Modifier.size(20.dp),
            )
          }
          Text(
            text =
              stringResource(
                if (isNext) R.string.player_action_next else R.string.player_action_previous
              ),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
          )
          if (isNext) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = null,
              tint = Color(0xFF67E8F9),
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AudioVolumeOverlaySlot(
  gestureState: AudioGestureState,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = gestureState.isVolumeVisible,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier,
  ) {
    VlcVolumeOverlay(
      volumeRatioProvider = { gestureState.activeVolume },
      isGlassStyle = true,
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
  isGlassStyle: Boolean = false,
  onMoreClick: (() -> Unit)? = null,
) {
  val pillBorder =
    if (isGlassStyle) {
      BorderStroke(
        1.dp,
        Brush.linearGradient(
          listOf(
            Color.White.copy(alpha = 0.42f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.24f),
          )
        ),
      )
    } else {
      BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    }
  val pillColor =
    if (isGlassStyle) Color(0xFF10141E).copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.45f)

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .then(
          if (isGlassStyle) {
            Modifier
          } else {
            Modifier.background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Black.copy(alpha = 0.80f),
                    Color.Black.copy(alpha = 0.36f),
                    Color.Transparent,
                  )
              )
            )
          }
        )
        .statusBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (isGlassStyle) {
      LiquidGlassIconButton(
        onClick = onBack,
        contentDescription = stringResource(R.string.action_back),
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        buttonSize = 42.dp,
      )
    } else {
      GlassPlayerIconButton(
        onClick = onBack,
        contentDescription = stringResource(R.string.action_back),
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
      )
    }

    Spacer(modifier = Modifier.width(10.dp))

    Surface(
      shape = RoundedCornerShape(20.dp),
      color = pillColor,
      border = pillBorder,
      modifier = Modifier.weight(1f),
    ) {
      Box(
        modifier =
          if (isGlassStyle) Modifier.background(Color.White.copy(alpha = 0.12f)) else Modifier
      ) {
        Text(
          text = displayName,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
      }
    }

    if (totalTracks > 1) {
      Spacer(modifier = Modifier.width(8.dp))
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = pillColor,
        border = pillBorder,
      ) {
        Box(
          modifier =
            if (isGlassStyle) Modifier.background(Color.White.copy(alpha = 0.12f)) else Modifier
        ) {
          Text(
            text = stringResource(R.string.player_track_counter, trackNumber, totalTracks),
            style =
              MaterialTheme.typography.labelMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
              ),
            color = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
          )
        }
      }
    }

    if (onMoreClick != null) {
      Spacer(modifier = Modifier.width(8.dp))
      if (isGlassStyle) {
        LiquidGlassIconButton(
          onClick = onMoreClick,
          contentDescription = stringResource(R.string.player_action_audio_settings),
          icon = Icons.Default.MoreVert,
          buttonSize = 42.dp,
          modifier = Modifier.testTag("audio_more_options_button"),
        )
      } else {
        GlassPlayerIconButton(
          onClick = onMoreClick,
          contentDescription = stringResource(R.string.player_action_audio_settings),
          icon = Icons.Default.MoreVert,
          modifier = Modifier.testTag("audio_more_options_button"),
        )
      }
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
private fun AnimatedLiquidMeshBackdrop(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "liquid_mesh_backdrop")
  val driftX by
    transition.animateFloat(
      initialValue = 0.15f,
      targetValue = 0.85f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 12_000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "driftX",
    )
  val driftY by
    transition.animateFloat(
      initialValue = 0.20f,
      targetValue = 0.80f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9_500, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "driftY",
    )
  val orbitPhase by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 15_000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "orbitPhase",
    )

  Canvas(modifier = modifier.background(Color(0xFF0A0F1F))) {
    val w = size.width
    val h = size.height
    val radiusMain = maxOf(w, h) * 0.72f

    // Cyan aura
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFF06B6D4).copy(alpha = 0.48f), Color.Transparent),
          center = Offset(w * driftX, h * (0.25f + 0.18f * orbitPhase)),
          radius = radiusMain,
        ),
      radius = radiusMain,
      center = Offset(w * driftX, h * (0.25f + 0.18f * orbitPhase)),
    )

    // Deep violet aura
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFF7C3AED).copy(alpha = 0.52f), Color.Transparent),
          center = Offset(w * (1f - driftX * 0.75f), h * driftY),
          radius = radiusMain * 0.92f,
        ),
      radius = radiusMain * 0.92f,
      center = Offset(w * (1f - driftX * 0.75f), h * driftY),
    )

    // Warm amber highlight
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(Color(0xFFF59E0B).copy(alpha = 0.36f), Color.Transparent),
          center = Offset(w * (0.22f + 0.55f * orbitPhase), h * (0.82f - 0.24f * driftY)),
          radius = radiusMain * 0.78f,
        ),
      radius = radiusMain * 0.78f,
      center = Offset(w * (0.22f + 0.55f * orbitPhase), h * (0.82f - 0.24f * driftY)),
    )
  }
}

@Composable
private fun LiquidGlassIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  buttonSize: Dp = 44.dp,
  iconSize: Dp = 22.dp,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    shape = CircleShape,
    color = Color(0xFF10141E).copy(alpha = if (enabled) 0.45f else 0.26f),
    border =
      BorderStroke(
        1.dp,
        Brush.linearGradient(
          listOf(
            Color.White.copy(alpha = if (enabled) 0.45f else 0.16f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = if (enabled) 0.25f else 0.10f),
          )
        ),
      ),
    modifier = modifier.size(buttonSize),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.White.copy(alpha = if (enabled) 0.12f else 0.05f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
        modifier = Modifier.size(iconSize),
      )
    }
  }
}

@Composable
private fun AudioLiquidGlassCard(
  displayName: String,
  subtitle: String?,
  trackPosition: Int,
  totalTracks: Int,
  positionMs: Long,
  bufferedPositionMs: Long,
  durationMs: Long,
  isPlaying: Boolean,
  canSkip: Boolean,
  playbackMode: AudioPlaybackMode,
  glassTransparency: Float,
  onCyclePlaybackMode: () -> Unit,
  onSeekChanged: (Long) -> Unit,
  onSeekFinished: () -> Unit,
  onPreviousClick: () -> Unit,
  onPlayPauseClick: () -> Unit,
  onNextClick: () -> Unit,
  modifier: Modifier = Modifier,
  cardTranslationXProvider: () -> Float = { 0f },
) {
  val safeDurationMs = durationMs.coerceAtLeast(0L)
  val clampedPosMs =
    if (safeDurationMs > 0L) positionMs.coerceIn(0L, safeDurationMs) else positionMs.coerceAtLeast(0L)
  var showRemainingTime by rememberSaveable { mutableStateOf(true) }
  val scrollState = rememberScrollState()
  val clampedGlassTintAlpha =
    glassTransparency.coerceIn(
      LiquidGlassSettings.MIN_GLASS_TRANSPARENCY,
      LiquidGlassSettings.MAX_GLASS_TRANSPARENCY,
    )
  val cardBaseSurfaceAlpha = LiquidGlassSettings.resolveGlassCardBaseAlpha(clampedGlassTintAlpha)

  val glassBorderBrush =
    Brush.linearGradient(
      colors =
        listOf(
          Color.White.copy(alpha = 0.45f),
          Color.White.copy(alpha = 0.08f),
          Color.White.copy(alpha = 0.25f),
        )
    )

  BoxWithConstraints(modifier = modifier.navigationBarsPadding()) {
    val viewportHeight = maxHeight
    val allowVerticalScroll = viewportHeight < 340.dp
    Box(
      modifier =
        Modifier.fillMaxSize()
          .then(
            if (allowVerticalScroll) {
              Modifier.verticalScroll(scrollState)
            } else {
              Modifier
            }
          )
          .heightIn(min = viewportHeight)
          .padding(horizontal = 24.dp, vertical = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 380.dp)
            .graphicsLayer { translationX = cardTranslationXProvider() }
            .testTag("audio_liquid_glass_card"),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF10141E).copy(alpha = cardBaseSurfaceAlpha),
        border = BorderStroke(1.dp, glassBorderBrush),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(Color.White.copy(alpha = clampedGlassTintAlpha))
              .padding(horizontal = 20.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          // Translucent waveform + badge pill
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Color(0xFF67E8F9),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stringResource(R.string.player_audio_now_playing),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Glowing frosted emblem
          Surface(
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF10141E).copy(alpha = 0.42f),
            border = BorderStroke(1.dp, glassBorderBrush),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.radialGradient(
                      colors =
                        listOf(
                          Color(0xFF22D3EE).copy(alpha = 0.28f),
                          Color.White.copy(alpha = 0.08f),
                        )
                    )
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = displayName,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.76f),
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (totalTracks > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = stringResource(R.string.player_track_counter, trackPosition, totalTracks),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = FontFamily.Monospace,
                  fontFeatureSettings = "tnum",
                ),
              color = Color.White.copy(alpha = 0.68f),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Slim MX-style seekbar with elapsed & tappable remaining/total time
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = MediaFormatting.formatDuration(clampedPosMs),
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = FontFamily.Monospace,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Medium,
                ),
              color = Color.White,
              modifier = Modifier.widthIn(min = 46.dp),
            )

            SlimPlayerSeekBar(
              positionMs = clampedPosMs,
              bufferedPositionMs = bufferedPositionMs,
              durationMs = safeDurationMs,
              enabled = safeDurationMs > 0L,
              onSeekChanged = onSeekChanged,
              onSeekFinished = onSeekFinished,
              modifier = Modifier.weight(1f).padding(horizontal = 6.dp).testTag("audio_seek_bar"),
            )

            Text(
              text =
                if (showRemainingTime && safeDurationMs > 0L) {
                  PlayerGestureUtils.formatRemainingDuration(clampedPosMs, safeDurationMs)
                } else {
                  MediaFormatting.formatDuration(safeDurationMs)
                },
              style =
                MaterialTheme.typography.labelMedium.copy(
                  fontFamily = FontFamily.Monospace,
                  fontFeatureSettings = "tnum",
                  fontWeight = FontWeight.Medium,
                ),
              color = Color.White.copy(alpha = 0.88f),
              textAlign = TextAlign.End,
              modifier =
                Modifier.widthIn(min = 52.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(
                    enabled = safeDurationMs > 0L,
                    onClickLabel = stringResource(R.string.player_toggle_time_mode),
                  ) {
                    showRemainingTime = !showRemainingTime
                  }
                  .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Glass pill transport controls + quick-tap playback mode pill
          Box(
            modifier =
              Modifier.pointerInput(Unit) {
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  down.consume()
                }
              },
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                LiquidGlassIconButton(
                  onClick = onPreviousClick,
                  enabled = canSkip,
                  contentDescription = stringResource(R.string.player_action_previous),
                  icon = Icons.Rounded.SkipPrevious,
                  buttonSize = 44.dp,
                  iconSize = 22.dp,
                )

                Surface(
                  onClick = onPlayPauseClick,
                  shape = CircleShape,
                  color = Color.White.copy(alpha = 0.24f),
                  border =
                    BorderStroke(
                      1.5.dp,
                      Brush.linearGradient(
                        listOf(
                          Color.White.copy(alpha = 0.72f),
                          Color(0xFF67E8F9).copy(alpha = 0.45f),
                          Color.White.copy(alpha = 0.40f),
                        )
                      ),
                    ),
                  shadowElevation = 10.dp,
                  modifier = Modifier.size(54.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .background(
                          Brush.radialGradient(
                            colors =
                              listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color(0xFF06B6D4).copy(alpha = 0.22f),
                              )
                          )
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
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

                LiquidGlassIconButton(
                  onClick = onNextClick,
                  enabled = canSkip,
                  contentDescription = stringResource(R.string.player_action_next),
                  icon = Icons.Rounded.SkipNext,
                  buttonSize = 44.dp,
                  iconSize = 22.dp,
                )
              }

              val modeLabel = stringResource(playbackMode.labelRes)
              val modeIcon =
                when (playbackMode) {
                  AudioPlaybackMode.SERIES -> Icons.AutoMirrored.Rounded.PlaylistPlay
                  AudioPlaybackMode.LOOP_ALL -> Icons.Rounded.Repeat
                  AudioPlaybackMode.LOOP_ONE -> Icons.Rounded.RepeatOne
                  AudioPlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
                }
              val isSpecialMode = playbackMode != AudioPlaybackMode.SERIES
              Surface(
                onClick = onCyclePlaybackMode,
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF10141E).copy(alpha = 0.45f),
                border =
                  BorderStroke(
                    1.dp,
                    if (isSpecialMode) {
                      Brush.linearGradient(
                        listOf(
                          Color(0xFF67E8F9).copy(alpha = 0.72f),
                          Color.White.copy(alpha = 0.22f),
                          Color(0xFF67E8F9).copy(alpha = 0.42f),
                        )
                      )
                    } else {
                      glassBorderBrush
                    },
                  ),
                modifier = Modifier.testTag("audio_playback_mode_button"),
              ) {
                Row(
                  modifier =
                    Modifier.background(
                        Color.White.copy(alpha = if (isSpecialMode) 0.16f else 0.10f)
                      )
                      .padding(horizontal = 14.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = modeIcon,
                    contentDescription = stringResource(R.string.player_action_playback_mode, modeLabel),
                    tint = if (isSpecialMode) Color(0xFF67E8F9) else Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.94f),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AudioGlassSettingsSheet(
  settings: LiquidGlassSettings,
  playbackMode: AudioPlaybackMode,
  onTransparencyChange: (Float) -> Unit,
  onBlurChange: (Float) -> Unit,
  onSelectPlaybackMode: (AudioPlaybackMode) -> Unit,
  onResetDefaults: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val sliderColors =
    SliderDefaults.colors(
      thumbColor = Color(0xFF67E8F9),
      activeTrackColor = Color(0xFF06B6D4),
      inactiveTrackColor = Color.White.copy(alpha = 0.20f),
    )

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = Color(0xFF10141E).copy(alpha = 0.92f),
    contentColor = Color.White,
    scrimColor = Color.Black.copy(alpha = 0.28f),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .testTag("audio_glass_settings_sheet"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.audio_glass_sheet_title),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        color = Color.White,
      )

      HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.audio_glass_transparency_label),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.92f),
          )
          Text(
            text = stringResource(R.string.audio_glass_transparency_percent, settings.transparencyPercent),
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
              ),
            color = Color(0xFF67E8F9),
            modifier = Modifier.testTag("glass_transparency_value"),
          )
        }
        Slider(
          value = settings.clampedTransparency,
          onValueChange = onTransparencyChange,
          valueRange =
            LiquidGlassSettings.MIN_GLASS_TRANSPARENCY..LiquidGlassSettings.MAX_GLASS_TRANSPARENCY,
          colors = sliderColors,
          modifier = Modifier.fillMaxWidth().testTag("glass_transparency_slider"),
        )
      }

      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.audio_glass_blur_label),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.92f),
          )
          Text(
            text = stringResource(R.string.audio_glass_blur_dp_value, settings.blurDpRounded),
            style =
              MaterialTheme.typography.labelLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontFeatureSettings = "tnum",
              ),
            color = Color(0xFF67E8F9),
            modifier = Modifier.testTag("glass_blur_value"),
          )
        }
        Slider(
          value = settings.clampedBlurDp,
          onValueChange = onBlurChange,
          valueRange = LiquidGlassSettings.MIN_GLASS_BLUR_DP..LiquidGlassSettings.MAX_GLASS_BLUR_DP,
          colors = sliderColors,
          modifier = Modifier.fillMaxWidth().testTag("glass_blur_slider"),
        )
      }

      HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.audio_glass_playback_mode_label),
          style = MaterialTheme.typography.labelLarge,
          color = Color.White.copy(alpha = 0.92f),
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AudioPlaybackMode.entries.forEach { mode ->
            val selected = playbackMode == mode
            val modeIcon =
              when (mode) {
                AudioPlaybackMode.SERIES -> Icons.AutoMirrored.Rounded.PlaylistPlay
                AudioPlaybackMode.LOOP_ALL -> Icons.Rounded.Repeat
                AudioPlaybackMode.LOOP_ONE -> Icons.Rounded.RepeatOne
                AudioPlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
              }
            FilterChip(
              selected = selected,
              onClick = { onSelectPlaybackMode(mode) },
              label = {
                Text(
                  text = stringResource(mode.labelRes),
                  maxLines = 1,
                )
              },
              leadingIcon = {
                Icon(
                  imageVector = modeIcon,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = Color.White.copy(alpha = 0.08f),
                  labelColor = Color.White.copy(alpha = 0.88f),
                  iconColor = Color.White.copy(alpha = 0.84f),
                  selectedContainerColor = Color(0xFF06B6D4).copy(alpha = 0.28f),
                  selectedLabelColor = Color(0xFF67E8F9),
                  selectedLeadingIconColor = Color(0xFF67E8F9),
                ),
              border =
                FilterChipDefaults.filterChipBorder(
                  enabled = true,
                  selected = selected,
                  borderColor = Color.White.copy(alpha = 0.22f),
                  selectedBorderColor = Color(0xFF67E8F9).copy(alpha = 0.72f),
                ),
              modifier = Modifier.testTag("sheet_playback_mode_${mode.name}"),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = onResetDefaults,
          modifier = Modifier.testTag("reset_glass_defaults_button"),
        ) {
          Text(
            text = stringResource(R.string.audio_glass_reset_defaults),
            color = Color(0xFF67E8F9),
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
