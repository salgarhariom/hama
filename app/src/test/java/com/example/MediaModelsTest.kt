package com.example

import com.example.media.MediaFormatting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaModelsTest {

  @Test
  fun `formatDuration formats seconds minutes and hours cleanly`() {
    assertEquals("00:00", MediaFormatting.formatDuration(0L))
    assertEquals("00:00", MediaFormatting.formatDuration(-500L))
    assertEquals("00:09", MediaFormatting.formatDuration(9_000L))
    assertEquals("04:12", MediaFormatting.formatDuration(252_000L))
    assertEquals("1:02:03", MediaFormatting.formatDuration(3_723_000L))
  }

  @Test
  fun `isSupportedMusicTrack accepts MP3 M4A AAC WAV FLAC and OGG`() {
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/mpeg", "song.mp3"))
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/mp4", "track.m4a"))
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/aac", "voice.aac"))
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/x-wav", "sample.wav"))
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/flac", "studio.flac"))
    assertTrue(MediaFormatting.isSupportedMusicTrack("audio/ogg", "loop.ogg"))
    // Extension fallback when MIME is missing or generic
    assertTrue(MediaFormatting.isSupportedMusicTrack("", "LIVE_SET.FLAC"))
    assertTrue(MediaFormatting.isSupportedMusicTrack(null, "demo.m4a"))
    // Non-music formats rejected
    assertFalse(MediaFormatting.isSupportedMusicTrack("video/mp4", "clip.mp4"))
    assertFalse(MediaFormatting.isSupportedMusicTrack("application/pdf", "notes.pdf"))
  }

  @Test
  fun `stripExtension removes file extension only when present`() {
    assertEquals("vacation_clip", MediaFormatting.stripExtension("vacation_clip.mp4"))
    assertEquals("my.song.v2", MediaFormatting.stripExtension("my.song.v2.flac"))
    assertEquals("README", MediaFormatting.stripExtension("README"))
  }
}
