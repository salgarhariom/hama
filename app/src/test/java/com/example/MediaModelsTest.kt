package com.example

import android.net.Uri
import com.example.media.AudioItem
import com.example.media.HiddenFolderUtils
import com.example.media.MediaFormatting
import com.example.media.MusicFolderUtils
import com.example.media.VideoFolderUtils
import com.example.media.VideoItem
import com.example.media.isHiddenPath
import java.io.File
import java.nio.file.Files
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

  @Test
  fun `groupVideoFolders groups by bucketId or path sums duration and excludes empty groups`() {
    val camUri1 = Uri.parse("content://media/external/video/media/1")
    val camUri2 = Uri.parse("content://media/external/video/media/2")
    val dlUri = Uri.parse("content://media/external/video/media/3")
    val rootUri = Uri.parse("content://media/external/video/media/4")

    val videos =
      listOf(
        VideoItem(
          id = 1L,
          contentUri = camUri1,
          title = "Hike Clip",
          durationMs = 40_000L,
          bucketId = "b_cam",
          bucketDisplayName = "Camera",
          folderPath = "DCIM/Camera",
        ),
        VideoItem(
          id = 2L,
          contentUri = camUri2,
          title = "Beach Clip",
          durationMs = 25_000L,
          bucketId = "b_cam",
          bucketDisplayName = "Camera",
          folderPath = "DCIM/Camera",
        ),
        VideoItem(
          id = 3L,
          contentUri = dlUri,
          title = "Tutorial",
          durationMs = 120_000L,
          bucketId = "",
          bucketDisplayName = "",
          folderPath = "Downloads/Courses",
        ),
        VideoItem(
          id = 4L,
          contentUri = rootUri,
          title = "Root Video",
          durationMs = 10_000L,
          bucketId = "",
          bucketDisplayName = "",
          folderPath = "",
        ),
      )

    assertTrue(VideoFolderUtils.groupVideoFolders(emptyList()).isEmpty())

    val folders = VideoFolderUtils.groupVideoFolders(videos)
    assertEquals(3, folders.size)
    assertEquals(listOf("Camera", "Courses", "Device Storage"), folders.map { it.name })

    val camera = folders[0]
    assertEquals("b_cam", camera.id)
    assertEquals("DCIM/Camera", camera.path)
    assertEquals(2, camera.itemCount)
    assertEquals(65_000L, camera.totalDurationMs)
    assertEquals(camUri1, camera.previewUri)
    assertEquals(1L, camera.previewVideoId)

    val courses = folders[1]
    assertEquals("Downloads/Courses", courses.id)
    assertEquals(1, courses.itemCount)

    val root = folders[2]
    assertEquals(VideoFolderUtils.ROOT_FOLDER_ID, root.id)
    assertEquals(1, root.itemCount)

    assertEquals(
      listOf("Hike Clip", "Beach Clip"),
      VideoFolderUtils.videosInFolder(videos, "b_cam").map { it.title },
    )
    assertTrue(VideoFolderUtils.videosInFolder(videos, "missing_id").isEmpty())
  }

  @Test
  fun `groupAudioFolders groups filtered music by bucketId or path and skips empty folders`() {
    val popUri1 = Uri.parse("content://media/external/audio/media/1")
    val popUri2 = Uri.parse("content://media/external/audio/media/2")
    val indieUri = Uri.parse("content://media/external/audio/media/3")
    val recUri = Uri.parse("content://media/external/audio/media/4")

    val allTracks =
      listOf(
        AudioItem(
          id = 1L,
          contentUri = popUri1,
          title = "Pop One",
          artist = "A",
          durationMs = 120_000L,
          bucketId = "b_pop",
          bucketDisplayName = "Pop",
          folderPath = "Music/Pop",
        ),
        AudioItem(
          id = 2L,
          contentUri = popUri2,
          title = "Pop Two",
          artist = "A",
          durationMs = 80_000L,
          bucketId = "b_pop",
          bucketDisplayName = "Pop",
          folderPath = "Music/Pop",
        ),
        AudioItem(
          id = 3L,
          contentUri = indieUri,
          title = "Indie Track",
          artist = "B",
          durationMs = 95_000L,
          folderPath = "Downloads/Indie",
        ),
        AudioItem(
          id = 4L,
          contentUri = recUri,
          title = "Voice Note",
          artist = "Unknown",
          durationMs = 15_000L,
          bucketId = "b_rec",
          bucketDisplayName = "Voice Recorder",
          folderPath = "Voice Recorder",
        ),
      )

    assertTrue(MusicFolderUtils.groupAudioFolders(emptyList()).isEmpty())

    // Default filtered tracks exclude recording folders before grouping
    val allowed = MusicFolderUtils.filterMusicTracks(allTracks, emptySet())
    val folders = MusicFolderUtils.groupAudioFolders(allowed)
    assertEquals(2, folders.size)
    assertEquals(listOf("Indie", "Pop"), folders.map { it.name })

    val popFolder = folders[1]
    assertEquals("b_pop", popFolder.id)
    assertEquals("Music/Pop", popFolder.path)
    assertEquals(2, popFolder.itemCount)
    assertEquals(200_000L, popFolder.totalDurationMs)
    assertEquals(popUri1, popFolder.previewUri)

    assertEquals(
      listOf("Pop One", "Pop Two"),
      MusicFolderUtils.tracksInFolder(allowed, "b_pop").map { it.title },
    )
    assertTrue(MusicFolderUtils.tracksInFolder(allowed, "b_rec").isEmpty())
  }

  @Test
  fun `isHiddenPath detects leading dot in folderName or any relativePath segment`() {
    assertTrue(isHiddenPath(".secret", "Movies/.secret/"))
    assertTrue(isHiddenPath("Secret", "Movies/.secret/"))
    assertTrue(isHiddenPath("Sub", ".vault/nested/Sub/"))
    assertTrue(isHiddenPath(".dotfolder", null))

    assertFalse(isHiddenPath("Camera", "DCIM/Camera/"))
    assertFalse(isHiddenPath("Music", "Music/Classic.Hits/"))
    assertFalse(isHiddenPath("Downloads", null))
    assertFalse(isHiddenPath("", ""))
  }

  @Test
  fun `filterVisibleVideos and scanHidden folders exclude dots by default and merge without duplicates`() {
    val visibleVideo =
      VideoItem(
        id = 1L,
        contentUri = Uri.parse("content://media/external/video/media/1"),
        title = "Normal Clip",
        durationMs = 10_000L,
        bucketId = "b_norm",
        bucketDisplayName = "Movies",
        folderPath = "Movies",
        fileName = "Normal Clip.mp4",
      )
    val hiddenFolderVideo =
      VideoItem(
        id = 2L,
        contentUri = Uri.parse("content://media/external/video/media/2"),
        title = "Hidden Folder Clip",
        durationMs = 15_000L,
        bucketId = "b_sec",
        bucketDisplayName = ".secret",
        folderPath = "Movies/.secret",
        fileName = "Hidden Folder Clip.mp4",
      )
    val dotFileVideo =
      VideoItem(
        id = 3L,
        contentUri = Uri.parse("content://media/external/video/media/3"),
        title = ".hidden_file",
        durationMs = 5_000L,
        bucketId = "b_norm",
        bucketDisplayName = "Movies",
        folderPath = "Movies",
        fileName = ".hidden_file.mp4",
      )

    assertEquals(
      listOf("Normal Clip"),
      HiddenFolderUtils.filterVisibleVideos(
        listOf(visibleVideo, hiddenFolderVideo, dotFileVideo),
        showHiddenFolders = false,
      ).map { it.title },
    )
    assertEquals(
      3,
      HiddenFolderUtils.filterVisibleVideos(
        listOf(visibleVideo, hiddenFolderVideo, dotFileVideo),
        showHiddenFolders = true,
      ).size,
    )

    // Filesystem scanner discovers dot folders cleanly and deduplicates existing MediaStore entries
    val tempRoot = Files.createTempDirectory("hama_hidden_scan").toFile()
    try {
      val normalDir = File(tempRoot, "Movies").apply { mkdirs() }
      File(normalDir, "Normal Clip.mp4").writeText("v")

      val secretDir = File(tempRoot, "Movies/.secret").apply { mkdirs() }
      File(secretDir, "Hidden Folder Clip.mp4").writeText("dup")
      File(secretDir, "VaultReel.mkv").writeText("new_hidden_video")
      File(secretDir, ".nomedia").writeText("")

      val hiddenAudioDir = File(tempRoot, ".vault").apply { mkdirs() }
      File(hiddenAudioDir, "MidnightTape.mp3").writeText("audio")
      File(hiddenAudioDir, "readme.txt").writeText("ignored")

      val scannedVideos =
        HiddenFolderUtils.scanHiddenVideos(
          rootDir = tempRoot,
          existingVideos = listOf(visibleVideo, hiddenFolderVideo),
        )
      assertEquals(listOf("VaultReel"), scannedVideos.map { it.title })
      assertEquals("Movies/.secret", scannedVideos.first().folderPath)
      assertEquals(".secret", scannedVideos.first().bucketDisplayName)

      val scannedAudio = HiddenFolderUtils.scanHiddenAudio(rootDir = tempRoot, existingTracks = emptyList())
      assertEquals(listOf("MidnightTape"), scannedAudio.map { it.title })
      assertEquals(".vault", scannedAudio.first().folderPath)
      assertEquals(".vault", scannedAudio.first().bucketDisplayName)
    } finally {
      tempRoot.deleteRecursively()
    }
  }
}
