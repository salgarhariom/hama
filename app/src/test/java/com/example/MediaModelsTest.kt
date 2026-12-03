package com.example

import android.net.Uri
import com.example.media.AudioItem
import com.example.media.MediaFormatting
import com.example.media.MusicFolderUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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

  @Test
  fun `extractFolderPath normalizes RELATIVE_PATH and legacy DATA paths`() {
    assertEquals("Music/Rock", MusicFolderUtils.extractFolderPath("Music/Rock/", null))
    assertEquals(
      "MIUI/sound_recorder",
      MusicFolderUtils.extractFolderPath(null, "/storage/emulated/0/MIUI/sound_recorder/rec.mp3"),
    )
    assertEquals(
      "Downloads/Audio",
      MusicFolderUtils.extractFolderPath("", "/sdcard/Downloads/Audio/track.mp3"),
    )
    assertEquals("", MusicFolderUtils.extractFolderPath("/", "/storage/emulated/0/song.mp3"))
  }

  @Test
  fun `isRecordingFolder excludes common recording directories case-insensitively`() {
    assertTrue(MusicFolderUtils.isRecordingFolder("Call"))
    assertTrue(MusicFolderUtils.isRecordingFolder("Music/Call Recordings"))
    assertTrue(MusicFolderUtils.isRecordingFolder("Recordings/2026"))
    assertTrue(MusicFolderUtils.isRecordingFolder("Voice Recorder"))
    assertTrue(MusicFolderUtils.isRecordingFolder("Audio/sound_recorder"))
    assertTrue(MusicFolderUtils.isRecordingFolder("MIUI/sound_recorder/call_rec"))
    assertTrue(MusicFolderUtils.isRecordingFolder("Record"))

    assertFalse(MusicFolderUtils.isRecordingFolder("Music/Synthwave"))
    assertFalse(MusicFolderUtils.isRecordingFolder("Music/Classic Records"))
    assertFalse(MusicFolderUtils.isRecordingFolder("Downloads"))
    assertFalse(MusicFolderUtils.isRecordingFolder(""))
  }

  @Test
  fun `summarizeFolders and filterMusicTracks enforce recording exclusion and selected folders`() {
    val tracks =
      listOf(
        AudioItem(1L, Uri.EMPTY, "Track A", "Artist", durationMs = 1000L, folderPath = "Music/Pop"),
        AudioItem(2L, Uri.EMPTY, "Track B", "Artist", durationMs = 1000L, folderPath = "Music/Pop"),
        AudioItem(3L, Uri.EMPTY, "Track C", "Artist", durationMs = 1000L, folderPath = "Downloads"),
        AudioItem(4L, Uri.EMPTY, "Rec 1", "Artist", durationMs = 1000L, folderPath = "Recordings"),
      )

    // Default (no selected folders): excludes recording folders
    val defaultFiltered = MusicFolderUtils.filterMusicTracks(tracks, emptySet())
    assertEquals(listOf("Track A", "Track B", "Track C"), defaultFiltered.map { it.title })

    // Folder summaries hide recording folders unless explicitly included
    val nonRecordingFolders = MusicFolderUtils.summarizeFolders(tracks, includeRecordingFolders = false)
    assertEquals(2, nonRecordingFolders.size)
    assertEquals(2, nonRecordingFolders.first { it.folderPath == "Music/Pop" }.trackCount)

    val allFolders = MusicFolderUtils.summarizeFolders(tracks, includeRecordingFolders = true)
    assertEquals(3, allFolders.size)
    assertTrue(allFolders.any { it.folderPath == "Recordings" && it.isRecordingFolder })

    // Specific selected folder restricts strictly to that folder
    val popOnly = MusicFolderUtils.filterMusicTracks(tracks, setOf("Music/Pop"))
    assertEquals(listOf("Track A", "Track B"), popOnly.map { it.title })
  }
}
