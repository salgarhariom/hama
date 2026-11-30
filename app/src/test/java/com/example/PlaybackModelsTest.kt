package com.example

import android.net.Uri
import com.example.media.AudioItem
import com.example.media.VideoItem
import com.example.player.PlayableItem
import com.example.player.buildExoMediaItem
import com.example.player.formatToMimeType
import com.example.player.inferFormatLabel
import com.example.player.toPlayableItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
}
