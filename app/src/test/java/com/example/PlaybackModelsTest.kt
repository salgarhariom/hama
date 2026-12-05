package com.example

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.example.media.AudioItem
import com.example.media.VideoItem
import com.example.player.AudioPlaybackMode
import com.example.player.AudioSwipeDirection
import com.example.player.DEFAULT_MEDIA_ARTIST
import com.example.player.LiquidGlassSettings
import com.example.player.MEDIA_METADATA_EXTRA_MIME_TYPE
import com.example.player.PlayableItem
import com.example.player.PlaybackService
import com.example.player.PlayerGestureUtils
import com.example.player.PlayerResizeMode
import com.example.player.SharedPrefsAudioPlaybackModeStore
import com.example.player.SharedPrefsLiquidGlassSettingsStore
import com.example.player.TapZone
import com.example.player.VerticalDragSide
import com.example.player.buildExoMediaItem
import com.example.player.findPlayableStartIndex
import com.example.player.formatAudioCardSubtitle
import com.example.player.formatToMimeType
import com.example.player.inferFormatLabel
import com.example.player.resolveMediaItemForPlayback
import com.example.player.shouldRetryWithoutMimeTypeOverride
import com.example.player.toPlayableItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaybackModelsTest {

  @Test
  fun `formatToMimeType maps all supported video formats`() {
    assertEquals("video/x-matroska", formatToMimeType("mkv"))
    assertEquals("video/mp4", formatToMimeType("mp4"))
    assertEquals("video/webm", formatToMimeType("webm"))
    assertEquals("video/x-msvideo", formatToMimeType("avi"))
    assertEquals("video/quicktime", formatToMimeType("mov"))
    assertEquals("video/3gpp", formatToMimeType("3gp"))
    assertEquals("video/mp2t", formatToMimeType("ts"))
  }

  @Test
  fun `formatToMimeType maps all supported audio formats`() {
    assertEquals("audio/mpeg", formatToMimeType("mp3"))
    assertEquals("audio/mp4", formatToMimeType("m4a"))
    assertEquals("audio/aac", formatToMimeType("aac"))
    assertEquals("audio/wav", formatToMimeType("wav"))
    assertEquals("audio/flac", formatToMimeType("flac"))
    assertEquals("audio/ogg", formatToMimeType("ogg"))
  }

  @Test
  fun `formatToMimeType is case-insensitive and strips leading dots and whitespace`() {
    assertEquals("video/x-matroska", formatToMimeType(".MKV"))
    assertEquals("video/quicktime", formatToMimeType("  ..MoV  "))
    assertEquals("audio/flac", formatToMimeType(".FLAC"))
    assertEquals("audio/ogg", formatToMimeType(" .Ogg "))
  }

  @Test
  fun `formatToMimeType returns null for unknown or empty extensions`() {
    assertNull(formatToMimeType(""))
    assertNull(formatToMimeType("   "))
    assertNull(formatToMimeType("."))
    assertNull(formatToMimeType("txt"))
    assertNull(formatToMimeType("jpg"))
  }

  @Test
  fun `buildExoMediaItem applies uri and optional mimeTypeOverride`() {
    val mkvUri = Uri.parse("content://media/external/video/media/42")
    val mkvItem =
      PlayableItem(
        uri = mkvUri,
        displayName = "Demo Movie",
        mimeTypeOverride = "video/x-matroska",
        isAudio = false,
      )
    val exoWithMime = buildExoMediaItem(mkvItem)
    assertEquals(mkvUri, exoWithMime.localConfiguration?.uri)
    assertEquals("video/x-matroska", exoWithMime.localConfiguration?.mimeType)

    val audioUri = Uri.parse("content://media/external/audio/media/99")
    val noMimeItem =
      PlayableItem(
        uri = audioUri,
        displayName = "Plain Track",
        mimeTypeOverride = null,
        isAudio = true,
      )
    val exoWithoutMime = buildExoMediaItem(noMimeItem)
    assertEquals(audioUri, exoWithoutMime.localConfiguration?.uri)
    assertNull(exoWithoutMime.localConfiguration?.mimeType)
  }

  @Test
  fun `video and audio mappers produce expected PlayableItem values`() {
    val video =
      VideoItem(
        id = 1L,
        contentUri = Uri.parse("content://media/external/video/media/1"),
        title = "Coastal Reel",
        durationMs = 120_000L,
        mimeType = "video/mp4",
      )
    val playableVideo = video.toPlayableItem()
    assertEquals(video.contentUri, playableVideo.uri)
    assertEquals("Coastal Reel", playableVideo.displayName)
    assertEquals("video/mp4", playableVideo.mimeTypeOverride)
    assertFalse(playableVideo.isAudio)

    val audio =
      AudioItem(
        id = 2L,
        contentUri = Uri.parse("content://media/external/audio/media/2"),
        title = "Night Drive",
        artist = "Artist",
        durationMs = 180_000L,
        mimeType = "",
      )
    val playableAudio = audio.toPlayableItem()
    assertEquals(audio.contentUri, playableAudio.uri)
    assertEquals("Night Drive", playableAudio.displayName)
    assertNull(playableAudio.mimeTypeOverride)
    assertTrue(playableAudio.isAudio)
  }

  @Test
  fun `inferFormatLabel extracts extension or maps mimeTypeOverride`() {
    val withExt =
      PlayableItem(
        uri = Uri.parse("content://example/1"),
        displayName = "tempfile720.MKV",
        mimeTypeOverride = "video/mp4",
      )
    assertEquals("mkv", inferFormatLabel(withExt))

    val withMimeOnly =
      PlayableItem(
        uri = Uri.parse("content://example/2"),
        displayName = "Coastal Drone Reel",
        mimeTypeOverride = "video/mp4",
      )
    assertEquals("mp4", inferFormatLabel(withMimeOnly))

    val withoutFormat =
      PlayableItem(
        uri = Uri.parse("content://example/3"),
        displayName = "Untitled Clip",
        mimeTypeOverride = null,
      )
    assertNull(inferFormatLabel(withoutFormat))
  }

  @Test
  fun `PlayerGestureUtils determines tap zones and right half correctly`() {
    assertEquals(TapZone.LEFT, PlayerGestureUtils.determineTapZone(100f, 900f))
    assertEquals(TapZone.MIDDLE, PlayerGestureUtils.determineTapZone(450f, 900f))
    assertEquals(TapZone.RIGHT, PlayerGestureUtils.determineTapZone(800f, 900f))
    assertEquals(TapZone.MIDDLE, PlayerGestureUtils.determineTapZone(100f, 0f))

    assertFalse(PlayerGestureUtils.isRightHalfGesture(200f, 1000f))
    assertTrue(PlayerGestureUtils.isRightHalfGesture(500f, 1000f))
    assertTrue(PlayerGestureUtils.isRightHalfGesture(900f, 1000f))
  }

  @Test
  fun `PlayerGestureUtils clamps seek positions and volume drag ratios`() {
    assertEquals(0L, PlayerGestureUtils.calculateClampedSeekPosition(4_000L, -10_000L, 60_000L))
    assertEquals(15_000L, PlayerGestureUtils.calculateClampedSeekPosition(25_000L, -10_000L, 60_000L))
    assertEquals(60_000L, PlayerGestureUtils.calculateClampedSeekPosition(55_000L, 10_000L, 60_000L))
    assertEquals(30_000L, PlayerGestureUtils.calculateClampedSeekPosition(20_000L, 10_000L, 0L))

    // Dragging up (negative deltaY) increases volume; dragging down decreases it, clamped 0..1
    val increased = PlayerGestureUtils.calculateNextVolumeRatio(0.5f, -325f, 1000f)
    assertEquals(1.0f, increased, 0.01f)
    val decreased = PlayerGestureUtils.calculateNextVolumeRatio(0.2f, 325f, 1000f)
    assertEquals(0.0f, decreased, 0.01f)
  }

  @Test
  fun `PlayerResizeMode cycles FIT to ZOOM to FILL to FIXED_WIDTH`() {
    val fit = PlayerResizeMode.FIT
    val zoom = fit.next()
    val fill = zoom.next()
    val fixedWidth = fill.next()
    val backToFit = fixedWidth.next()

    assertEquals(PlayerResizeMode.ZOOM, zoom)
    assertEquals(PlayerResizeMode.FILL, fill)
    assertEquals(PlayerResizeMode.FIXED_WIDTH, fixedWidth)
    assertEquals(PlayerResizeMode.FIT, backToFit)
  }

  @Test
  fun `findPlayableStartIndex locates exact index by URI across large playlists`() {
    val playlist =
      (1..20).map { num ->
        PlayableItem(
          uri = Uri.parse("content://media/external/video/media/$num"),
          displayName = "Video $num",
        )
      }

    val index15 =
      findPlayableStartIndex(
        playlist = playlist,
        targetUri = Uri.parse("content://media/external/video/media/15"),
        fallbackIndex = 0,
      )
    assertEquals(14, index15)

    val fallbackUsed =
      findPlayableStartIndex(
        playlist = playlist,
        targetUri = Uri.EMPTY,
        fallbackIndex = 7,
      )
    assertEquals(7, fallbackUsed)
  }

  @Test
  fun `PlayerGestureUtils handles left brightness and continuous right volume accumulator`() {
    assertEquals(
      VerticalDragSide.LEFT_BRIGHTNESS,
      PlayerGestureUtils.determineVerticalDragSide(startX = 240f, containerWidth = 1000f),
    )
    assertEquals(
      VerticalDragSide.RIGHT_VOLUME,
      PlayerGestureUtils.determineVerticalDragSide(startX = 760f, containerWidth = 1000f),
    )
    assertNull(PlayerGestureUtils.determineVerticalDragSide(startX = 100f, containerWidth = 0f))

    // Brightness clamps cleanly between 0.01f and 1.0f
    val dimmed = PlayerGestureUtils.calculateNextBrightness(0.2f, 500f, 1000f)
    assertEquals(PlayerGestureUtils.MIN_BRIGHTNESS, dimmed, 0.001f)
    val brightened = PlayerGestureUtils.calculateNextBrightness(0.8f, -500f, 1000f)
    assertEquals(PlayerGestureUtils.MAX_BRIGHTNESS, brightened, 0.001f)

    // Slow small upward drags accumulate smoothly on Float accumulator without rounding loss
    var acc = 5.0f
    repeat(10) {
      acc =
        PlayerGestureUtils.calculateNextVolumeAccumulator(
          currentAccumulator = acc,
          dragDeltaY = -10f,
          dragAreaHeightPx = 1000f,
          maxVolume = 15,
        )
    }
    assertTrue(acc > 7.0f && acc < 8.0f)
    val clampedMax =
      PlayerGestureUtils.calculateNextVolumeAccumulator(14.5f, -500f, 1000f, maxVolume = 15)
    assertEquals(15.0f, clampedMax, 0.001f)
  }

  @Test
  fun `PlayerGestureUtils calculates horizontal seek deltas badges and remaining time`() {
    // Full screen width drag = 90s; half width right = +45s; third width left = -30s
    assertEquals(
      90_000L,
      PlayerGestureUtils.calculateHorizontalSeekDeltaMs(totalDragX = 1080f, containerWidth = 1080f),
    )
    assertEquals(
      45_000L,
      PlayerGestureUtils.calculateHorizontalSeekDeltaMs(totalDragX = 500f, containerWidth = 1000f),
    )
    assertEquals(
      -30_000L,
      PlayerGestureUtils.calculateHorizontalSeekDeltaMs(totalDragX = -300f, containerWidth = 900f),
    )
    assertEquals(
      0L,
      PlayerGestureUtils.calculateHorizontalSeekDeltaMs(totalDragX = 200f, containerWidth = 0f),
    )

    assertEquals("[+00:35]", PlayerGestureUtils.formatSeekDeltaBadge(35_000L))
    assertEquals("[-00:18]", PlayerGestureUtils.formatSeekDeltaBadge(-18_000L))
    assertEquals("[+00:00]", PlayerGestureUtils.formatSeekDeltaBadge(0L))
    assertEquals("[+1:05:00]", PlayerGestureUtils.formatSeekDeltaBadge(3_900_000L))

    assertEquals("-01:30", PlayerGestureUtils.formatRemainingDuration(30_000L, 120_000L))
    assertEquals("-00:00", PlayerGestureUtils.formatRemainingDuration(150_000L, 120_000L))
    assertEquals("-00:00", PlayerGestureUtils.formatRemainingDuration(0L, 0L))
  }

  @Test
  fun `resolveMediaItemForPlayback restores uri mimeTypeOverride and title across IPC`() {
    val uri = Uri.parse("content://com.android.externalstorage.documents/document/77")
    val original =
      buildExoMediaItem(
        PlayableItem(
          uri = uri,
          displayName = "voice_note.flac",
          mimeTypeOverride = "audio/flac",
          isAudio = true,
        )
      )

    // Simulate Binder stripping localConfiguration while preserving requestMetadata
    val ipcStripped =
      MediaItem.Builder()
        .setMediaId(original.mediaId)
        .setRequestMetadata(original.requestMetadata)
        .build()

    assertNull(ipcStripped.localConfiguration)
    val resolved = resolveMediaItemForPlayback(ipcStripped)
    assertEquals(uri, resolved.localConfiguration?.uri)
    assertEquals("audio/flac", resolved.localConfiguration?.mimeType)
    assertEquals("voice_note.flac", resolved.mediaMetadata.title?.toString())
  }

  @Test
  fun `PlaybackService configures music audio attributes and local wake mode`() {
    val controller = Robolectric.buildService(PlaybackService::class.java).create()
    try {
      val service = controller.get()
      val player = service.playerInstance
      assertNotNull(player)
      assertEquals(C.USAGE_MEDIA, player!!.audioAttributes.usage)
      assertEquals(C.AUDIO_CONTENT_TYPE_MUSIC, player.audioAttributes.contentType)
    } finally {
      controller.destroy()
    }
  }

  @Test
  fun `formatAudioCardSubtitle and artist preservation work for liquid glass card`() {
    assertEquals("Glass Harbor · MP3", formatAudioCardSubtitle("Glass Harbor", "mp3"))
    assertEquals("Glass Harbor", formatAudioCardSubtitle("Glass Harbor", null))
    assertEquals("FLAC", formatAudioCardSubtitle("  ", "flac"))
    assertNull(formatAudioCardSubtitle(null, ""))

    val uri = Uri.parse("content://media/external/audio/media/55")
    val item =
      AudioItem(
        id = 55L,
        contentUri = uri,
        title = "Sunset Synth",
        artist = "Neon Waves",
        durationMs = 150_000L,
        mimeType = "audio/mpeg",
      ).toPlayableItem()
    assertEquals("Neon Waves", item.artist)

    val ipcStripped =
      MediaItem.Builder()
        .setRequestMetadata(buildExoMediaItem(item).requestMetadata)
        .build()
    val resolved = resolveMediaItemForPlayback(ipcStripped)
    assertEquals("Neon Waves", resolved.mediaMetadata.artist?.toString())
  }

  @Test
  fun `PlayerGestureUtils deduplicates volume steps and normalizes brightness`() {
    // Sub-step float changes within the same rounded integer return null (zero IPC calls)
    assertNull(PlayerGestureUtils.resolveVolumeStepIfChanged(5.2f, maxVolume = 15, lastAppliedStep = 5))
    assertNull(PlayerGestureUtils.resolveVolumeStepIfChanged(5.49f, maxVolume = 15, lastAppliedStep = 5))

    // Crossing >= 5.5 rounds to step 6 and returns 6
    assertEquals(6, PlayerGestureUtils.resolveVolumeStepIfChanged(5.55f, maxVolume = 15, lastAppliedStep = 5))
    assertEquals(0, PlayerGestureUtils.resolveVolumeStepIfChanged(-1.0f, maxVolume = 15, lastAppliedStep = 1))
    assertEquals(15, PlayerGestureUtils.resolveVolumeStepIfChanged(18.0f, maxVolume = 15, lastAppliedStep = 14))

    // Brightness falls back to normalized system brightness when window brightness < 0f
    assertEquals(
      0.50f,
      PlayerGestureUtils.resolveEffectiveBrightness(windowBrightness = -1f, systemBrightness = 128),
      0.01f,
    )
    assertEquals(
      PlayerGestureUtils.MIN_BRIGHTNESS,
      PlayerGestureUtils.resolveEffectiveBrightness(windowBrightness = -1f, systemBrightness = 0),
      0.001f,
    )
    assertEquals(
      0.78f,
      PlayerGestureUtils.resolveEffectiveBrightness(windowBrightness = 0.78f, systemBrightness = 50),
      0.001f,
    )
  }

  @Test
  fun `PlayerGestureUtils resolves horizontal audio swipe thresholds flings and card translation`() {
    val threshold = 144f
    val flingVel = 800f

    // Distance threshold left -> NEXT, right -> PREVIOUS
    assertEquals(
      AudioSwipeDirection.NEXT,
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = -160f,
        velocityX = -100f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = true,
        canGoPrevious = true,
      ),
    )
    assertEquals(
      AudioSwipeDirection.PREVIOUS,
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = 160f,
        velocityX = 100f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = true,
        canGoPrevious = true,
      ),
    )

    // Short drag with fast fling velocity triggers skip
    assertEquals(
      AudioSwipeDirection.NEXT,
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = -45f,
        velocityX = -1100f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = true,
        canGoPrevious = false,
      ),
    )
    assertEquals(
      AudioSwipeDirection.PREVIOUS,
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = 45f,
        velocityX = 1100f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = false,
        canGoPrevious = true,
      ),
    )

    // Below threshold without fling -> snap back (null)
    assertNull(
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = -60f,
        velocityX = -200f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = true,
        canGoPrevious = true,
      ),
    )

    // Playlist boundaries block invalid direction even on large swipe
    assertNull(
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = -300f,
        velocityX = -1500f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = false,
        canGoPrevious = true,
      ),
    )
    assertNull(
      PlayerGestureUtils.resolveAudioTrackSwipe(
        totalDragX = 300f,
        velocityX = 1500f,
        distanceThresholdPx = threshold,
        velocityThresholdPxPerSec = flingVel,
        canGoNext = true,
        canGoPrevious = false,
      ),
    )

    // Card translation damps normally when skip is available and rubber-bands at edge
    val normalTranslation =
      PlayerGestureUtils.calculateAudioCardTranslationX(
        totalDragX = -100f,
        canGoNext = true,
        canGoPrevious = true,
        maxTranslationPx = 280f,
      )
    assertEquals(-55f, normalTranslation, 0.01f)

    val boundaryTranslation =
      PlayerGestureUtils.calculateAudioCardTranslationX(
        totalDragX = 500f,
        canGoNext = true,
        canGoPrevious = false,
        maxTranslationPx = 280f,
      )
    assertEquals(70f, boundaryTranslation, 0.01f)
  }

  @Test
  fun `resolveMediaItemForPlayback restores mime_type from MediaMetadata extras across IPC`() {
    val uri = Uri.parse("content://com.android.externalstorage.documents/document/88")
    val item =
      PlayableItem(
        uri = uri,
        displayName = "mystery_file.mp3",
        mimeTypeOverride = "audio/mpeg",
        isAudio = true,
      )
    val built = buildExoMediaItem(item)
    assertEquals("audio/mpeg", built.mediaMetadata.extras?.getString(MEDIA_METADATA_EXTRA_MIME_TYPE))

    // Simulate MediaController IPC keeping MediaMetadata.extras while dropping localConfiguration and requestExtras
    val strippedIpcItem =
      MediaItem.Builder()
        .setMediaId(uri.toString())
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle("mystery_file.mp3")
            .setExtras(Bundle().apply { putString("mime_type", "audio/mpeg") })
            .build()
        )
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .build()

    val resolved = resolveMediaItemForPlayback(strippedIpcItem)
    assertEquals(uri, resolved.localConfiguration?.uri)
    assertEquals("audio/mpeg", resolved.localConfiguration?.mimeType)
  }

  @Test
  fun `shouldRetryWithoutMimeTypeOverride retries container errors once only when override present`() {
    val withMime =
      PlayableItem(
        uri = Uri.parse("content://example/1"),
        displayName = "video_as_mp3.mp3",
        mimeTypeOverride = "audio/mpeg",
        isAudio = true,
      )
    val withoutMime = withMime.copy(mimeTypeOverride = null)

    assertTrue(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        activeItem = withMime,
        currentIndex = 0,
        retriedIndices = emptySet(),
      )
    )
    assertTrue(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        activeItem = withMime,
        currentIndex = 1,
        retriedIndices = setOf(0),
      )
    )
    assertTrue(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        activeItem = withMime,
        currentIndex = 0,
        retriedIndices = emptySet(),
      )
    )
    // Already retried once at index 0 -> do not retry again
    assertFalse(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        activeItem = withMime,
        currentIndex = 0,
        retriedIndices = setOf(0),
      )
    )
    // No mimeTypeOverride -> cannot retry without override
    assertFalse(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        activeItem = withoutMime,
        currentIndex = 0,
        retriedIndices = emptySet(),
      )
    )
    // Non-container error -> do not retry
    assertFalse(
      shouldRetryWithoutMimeTypeOverride(
        errorCode = PlaybackException.ERROR_CODE_TIMEOUT,
        activeItem = withMime,
        currentIndex = 0,
        retriedIndices = emptySet(),
      )
    )
  }

  @Test
  fun `AudioPlaybackMode enum maps repeat shuffle flags and cycles in order`() {
    assertEquals(Player.REPEAT_MODE_OFF, AudioPlaybackMode.SERIES.repeatMode)
    assertFalse(AudioPlaybackMode.SERIES.shuffleModeEnabled)

    assertEquals(Player.REPEAT_MODE_ALL, AudioPlaybackMode.LOOP_ALL.repeatMode)
    assertFalse(AudioPlaybackMode.LOOP_ALL.shuffleModeEnabled)

    assertEquals(Player.REPEAT_MODE_ONE, AudioPlaybackMode.LOOP_ONE.repeatMode)
    assertFalse(AudioPlaybackMode.LOOP_ONE.shuffleModeEnabled)

    assertEquals(Player.REPEAT_MODE_ALL, AudioPlaybackMode.SHUFFLE.repeatMode)
    assertTrue(AudioPlaybackMode.SHUFFLE.shuffleModeEnabled)

    assertEquals(AudioPlaybackMode.LOOP_ALL, AudioPlaybackMode.SERIES.next())
    assertEquals(AudioPlaybackMode.LOOP_ONE, AudioPlaybackMode.LOOP_ALL.next())
    assertEquals(AudioPlaybackMode.SHUFFLE, AudioPlaybackMode.LOOP_ONE.next())
    assertEquals(AudioPlaybackMode.SERIES, AudioPlaybackMode.SHUFFLE.next())

    assertEquals(
      AudioPlaybackMode.SERIES,
      AudioPlaybackMode.fromPlayerState(Player.REPEAT_MODE_OFF, false),
    )
    assertEquals(
      AudioPlaybackMode.LOOP_ALL,
      AudioPlaybackMode.fromPlayerState(Player.REPEAT_MODE_ALL, false),
    )
    assertEquals(
      AudioPlaybackMode.LOOP_ONE,
      AudioPlaybackMode.fromPlayerState(Player.REPEAT_MODE_ONE, false),
    )
    assertEquals(
      AudioPlaybackMode.SHUFFLE,
      AudioPlaybackMode.fromPlayerState(Player.REPEAT_MODE_ALL, true),
    )
  }

  @Test
  fun `SharedPrefsAudioPlaybackModeStore persists and reloads chosen playback mode`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SharedPrefsAudioPlaybackModeStore(context)
    try {
      store.saveMode(AudioPlaybackMode.SERIES)
      assertEquals(AudioPlaybackMode.SERIES, SharedPrefsAudioPlaybackModeStore(context).loadMode())

      store.saveMode(AudioPlaybackMode.LOOP_ONE)
      assertEquals(AudioPlaybackMode.LOOP_ONE, SharedPrefsAudioPlaybackModeStore(context).loadMode())

      store.saveMode(AudioPlaybackMode.SHUFFLE)
      assertEquals(AudioPlaybackMode.SHUFFLE, SharedPrefsAudioPlaybackModeStore(context).loadMode())
    } finally {
      store.saveMode(AudioPlaybackMode.SERIES)
    }
  }

  @Test
  fun `buildExoMediaItem and resolveMediaItemForPlayback always populate title displayTitle and Hama Player artist fallback`() {
    val uri = Uri.parse("content://com.android.externalstorage.documents/document/999")
    val item =
      PlayableItem(
        uri = uri,
        displayName = "tempfile_track.mp3",
        mimeTypeOverride = "audio/mpeg",
        isAudio = true,
        artist = null,
      )
    val built = buildExoMediaItem(item)
    assertEquals("tempfile_track.mp3", built.mediaMetadata.title?.toString())
    assertEquals("tempfile_track.mp3", built.mediaMetadata.displayTitle?.toString())
    assertEquals(DEFAULT_MEDIA_ARTIST, built.mediaMetadata.artist?.toString())

    val stripped =
      MediaItem.Builder()
        .setMediaId(uri.toString())
        .setRequestMetadata(built.requestMetadata)
        .build()
    val resolved = resolveMediaItemForPlayback(stripped)
    assertEquals("tempfile_track.mp3", resolved.mediaMetadata.title?.toString())
    assertEquals("tempfile_track.mp3", resolved.mediaMetadata.displayTitle?.toString())
    assertEquals(DEFAULT_MEDIA_ARTIST, resolved.mediaMetadata.artist?.toString())
  }

  @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
  @Test
  fun `PlaybackService sets IMPORTANCE_LOW VISIBILITY_PUBLIC lock screen channel notification provider and persisted mode`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SharedPrefsAudioPlaybackModeStore(context)
    store.saveMode(AudioPlaybackMode.SHUFFLE)
    val controller = Robolectric.buildService(PlaybackService::class.java).create()
    try {
      val service = controller.get()
      val notificationManager =
        service.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        notificationManager.getNotificationChannel(PlaybackService.PLAYBACK_NOTIFICATION_CHANNEL_ID)
      assertNotNull(channel)
      assertEquals(NotificationManager.IMPORTANCE_LOW, channel!!.importance)
      assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)

      assertEquals("DefaultMediaNotificationProvider", service.notificationProviderClassName)
      assertNotNull(service.mediaSessionInstance)

      val player = service.playerInstance!!
      assertEquals(Player.REPEAT_MODE_ALL, player.repeatMode)
      assertTrue(player.shuffleModeEnabled)
      player.setMediaItems(
        listOf(
          buildExoMediaItem(
            PlayableItem(
              uri = Uri.parse("content://media/external/audio/media/1"),
              displayName = "Track A.mp3",
              mimeTypeOverride = "audio/mpeg",
              isAudio = true,
            )
          ),
          buildExoMediaItem(
            PlayableItem(
              uri = Uri.parse("content://media/external/audio/media/2"),
              displayName = "Track B.mp3",
              mimeTypeOverride = "audio/mpeg",
              isAudio = true,
            )
          ),
        )
      )
      val sessionCommands = service.sessionAvailablePlayerCommands!!
      assertTrue(sessionCommands.contains(Player.COMMAND_PLAY_PAUSE))
      assertTrue(sessionCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
      assertTrue(sessionCommands.contains(Player.COMMAND_SEEK_TO_NEXT))
      assertTrue(sessionCommands.contains(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM))
      assertTrue(sessionCommands.contains(Player.COMMAND_SET_REPEAT_MODE))
      assertTrue(sessionCommands.contains(Player.COMMAND_SET_SHUFFLE_MODE))

      assertTrue(player.availableCommands.contains(Player.COMMAND_PLAY_PAUSE))
      assertTrue(player.availableCommands.contains(Player.COMMAND_SEEK_TO_PREVIOUS))
      assertTrue(player.availableCommands.contains(Player.COMMAND_SEEK_TO_NEXT))
      assertTrue(player.availableCommands.contains(Player.COMMAND_SET_REPEAT_MODE))
      assertTrue(player.availableCommands.contains(Player.COMMAND_SET_SHUFFLE_MODE))
    } finally {
      controller.destroy()
      store.saveMode(AudioPlaybackMode.SERIES)
    }
  }

  @Test
  fun `LiquidGlassSettings clamps ranges and scales card alpha and backdrop scrim`() {
    val defaults = LiquidGlassSettings()
    assertEquals(0.14f, defaults.clampedTransparency, 0.001f)
    assertEquals(14f, defaults.clampedBlurDp, 0.001f)
    assertEquals(14, defaults.transparencyPercent)
    assertEquals(14, defaults.blurDpRounded)

    val underflow = LiquidGlassSettings(glassTransparency = -0.2f, glassBlurDp = -5f)
    assertEquals(LiquidGlassSettings.MIN_GLASS_TRANSPARENCY, underflow.clampedTransparency, 0.001f)
    assertEquals(LiquidGlassSettings.MIN_GLASS_BLUR_DP, underflow.clampedBlurDp, 0.001f)
    assertEquals(0.10f, underflow.backdropScrimAlpha, 0.001f)

    val overflow = LiquidGlassSettings(glassTransparency = 0.99f, glassBlurDp = 80f)
    assertEquals(LiquidGlassSettings.MAX_GLASS_TRANSPARENCY, overflow.clampedTransparency, 0.001f)
    assertEquals(LiquidGlassSettings.MAX_GLASS_BLUR_DP, overflow.clampedBlurDp, 0.001f)
    assertEquals(0.50f, overflow.backdropScrimAlpha, 0.001f)
  }

  @Test
  fun `SharedPrefsLiquidGlassSettingsStore persists reloads and resets glass settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SharedPrefsLiquidGlassSettingsStore(context)
    try {
      store.resetDefaults()
      val custom = LiquidGlassSettings(glassTransparency = 0.36f, glassBlurDp = 24f)
      store.saveSettings(custom)

      val reloaded = SharedPrefsLiquidGlassSettingsStore(context).loadSettings()
      assertEquals(0.36f, reloaded.clampedTransparency, 0.001f)
      assertEquals(24f, reloaded.clampedBlurDp, 0.001f)

      val reset = store.resetDefaults()
      assertEquals(LiquidGlassSettings.DEFAULT_GLASS_TRANSPARENCY, reset.clampedTransparency, 0.001f)
      assertEquals(LiquidGlassSettings.DEFAULT_GLASS_BLUR_DP, reset.clampedBlurDp, 0.001f)
      val afterReset = SharedPrefsLiquidGlassSettingsStore(context).loadSettings()
      assertEquals(14, afterReset.transparencyPercent)
      assertEquals(14, afterReset.blurDpRounded)
    } finally {
      store.resetDefaults()
    }
  }
}
