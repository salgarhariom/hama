package com.example

import android.net.Uri
import com.example.media.AudioItem
import com.example.media.MediaRepository
import com.example.media.MusicFolderPrefsStore
import com.example.media.VideoItem
import com.example.permissions.MediaPermissionStatus
import com.example.ui.MediaLibraryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MediaLibraryViewModelTest {

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `syncPermissionsAndPrefetch loads videos and music when granted`() = runTest {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val fakeRepo =
      FakeMediaRepository(
        videosResult = {
          listOf(VideoItem(id = 1L, contentUri = Uri.EMPTY, title = "Clip 1", durationMs = 252_000L))
        },
        musicResult = {
          listOf(
            AudioItem(
              id = 2L,
              contentUri = Uri.EMPTY,
              title = "Track 1",
              artist = "Artist A",
              durationMs = 180_000L,
            )
          )
        },
      )
    val viewModel = MediaLibraryViewModel(fakeRepo)

    viewModel.syncPermissionsAndPrefetch(
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    )
    advanceUntilIdle()

    val state = viewModel.uiState.value
    assertTrue(state.hasLoadedVideos)
    assertTrue(state.hasLoadedMusic)
    assertEquals(1, state.videos.size)
    assertEquals("Clip 1", state.videos.first().title)
    assertEquals(1, state.music.size)
    assertEquals("Track 1", state.music.first().title)
    assertNull(state.videosError)
    assertNull(state.musicError)
  }

  @Test
  fun `refreshVideos and refreshMusic update items and handle errors`() = runTest {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    var videoCalls = 0
    val fakeRepo =
      FakeMediaRepository(
        videosResult = {
          videoCalls++
          if (videoCalls == 1) emptyList()
          else listOf(VideoItem(id = 9L, contentUri = Uri.EMPTY, title = "New Video", durationMs = 60_000L))
        },
        musicResult = { error("MediaStore read failure") },
      )
    val viewModel = MediaLibraryViewModel(fakeRepo)

    viewModel.syncPermissionsAndPrefetch(
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    )
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.videos.isEmpty())
    assertEquals("MediaStore read failure", viewModel.uiState.value.musicError)

    viewModel.refreshVideos()
    advanceUntilIdle()

    assertEquals(1, viewModel.uiState.value.videos.size)
    assertEquals("New Video", viewModel.uiState.value.videos.first().title)
  }

  @Test
  fun `revoking permissions clears loaded lists`() = runTest {
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val fakeRepo =
      FakeMediaRepository(
        videosResult = {
          listOf(VideoItem(id = 1L, contentUri = Uri.EMPTY, title = "Clip", durationMs = 10_000L))
        },
        musicResult = { emptyList() },
      )
    val viewModel = MediaLibraryViewModel(fakeRepo)

    viewModel.syncPermissionsAndPrefetch(
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    )
    advanceUntilIdle()
    assertEquals(1, viewModel.uiState.value.videos.size)

    viewModel.syncPermissionsAndPrefetch(
      MediaPermissionStatus(
        hasVideoPermission = false,
        hasAudioPermission = false,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    )
    advanceUntilIdle()

    assertTrue(viewModel.uiState.value.videos.isEmpty())
    assertFalse(viewModel.uiState.value.hasLoadedVideos)
  }

  @Test
  fun `music folder filtering excludes recordings by default and persists selected folders`() =
    runTest {
      Dispatchers.setMain(StandardTestDispatcher(testScheduler))
      val inMemoryStore =
        object : MusicFolderPrefsStore {
          var folders: Set<String> = emptySet()
          var showRecordings: Boolean = false

          override fun loadSelectedFolders(): Set<String> = folders

          override fun saveSelectedFolders(folders: Set<String>) {
            this.folders = folders
          }

          override fun loadShowRecordingFolders(): Boolean = showRecordings

          override fun saveShowRecordingFolders(show: Boolean) {
            this.showRecordings = show
          }
        }
      val fakeRepo =
        FakeMediaRepository(
          videosResult = { emptyList() },
          musicResult = {
            listOf(
              AudioItem(1L, Uri.EMPTY, "Pop Hit", "A", durationMs = 120_000L, folderPath = "Music/Pop"),
              AudioItem(2L, Uri.EMPTY, "Jazz Tune", "B", durationMs = 150_000L, folderPath = "Music/Jazz"),
              AudioItem(3L, Uri.EMPTY, "Call 001", "Phone", durationMs = 30_000L, folderPath = "MIUI/sound_recorder"),
            )
          },
        )
      val viewModel = MediaLibraryViewModel(fakeRepo, folderPrefsStore = inMemoryStore)

      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()

      // Default: recording excluded, both music folders shown
      assertEquals(listOf("Pop Hit", "Jazz Tune"), viewModel.uiState.value.music.map { it.title })
      assertEquals(listOf("Music/Jazz", "Music/Pop"), viewModel.uiState.value.musicFolders.map { it.folderPath })

      // Select only Music/Pop and persist
      viewModel.toggleMusicFolder("Music/Pop")
      assertEquals(setOf("Music/Pop"), inMemoryStore.folders)
      assertEquals(listOf("Pop Hit"), viewModel.uiState.value.music.map { it.title })

      // Toggle recording folders visibility for the picker
      viewModel.setShowRecordingFolders(true)
      assertTrue(inMemoryStore.showRecordings)
      assertTrue(viewModel.uiState.value.musicFolders.any { it.folderPath == "MIUI/sound_recorder" })

      // Recreating ViewModel restores persisted selection
      val restoredVm = MediaLibraryViewModel(fakeRepo, folderPrefsStore = inMemoryStore)
      restoredVm.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()
      assertEquals(listOf("Pop Hit"), restoredVm.uiState.value.music.map { it.title })
    }

  @Test
  fun `video folders group videos open close preserve on refresh and clear deleted or revoked`() =
    runTest {
      Dispatchers.setMain(StandardTestDispatcher(testScheduler))
      var includeMovies = true
      val fakeRepo =
        FakeMediaRepository(
          videosResult = {
            buildList {
              add(
                VideoItem(
                  id = 1L,
                  contentUri = Uri.parse("content://media/external/video/media/1"),
                  title = "Cam 1",
                  durationMs = 15_000L,
                  bucketId = "b_cam",
                  bucketDisplayName = "Camera",
                  folderPath = "DCIM/Camera",
                )
              )
              add(
                VideoItem(
                  id = 2L,
                  contentUri = Uri.parse("content://media/external/video/media/2"),
                  title = "Cam 2",
                  durationMs = 25_000L,
                  bucketId = "b_cam",
                  bucketDisplayName = "Camera",
                  folderPath = "DCIM/Camera",
                )
              )
              if (includeMovies) {
                add(
                  VideoItem(
                    id = 3L,
                    contentUri = Uri.parse("content://media/external/video/media/3"),
                    title = "Trailer",
                    durationMs = 90_000L,
                    bucketId = "b_mov",
                    bucketDisplayName = "Movies",
                    folderPath = "Movies",
                  )
                )
              }
            }
          },
          musicResult = { emptyList() },
        )
      val viewModel = MediaLibraryViewModel(fakeRepo)

      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = true,
          hasAudioPermission = false,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()

      assertEquals(listOf("Camera", "Movies"), viewModel.uiState.value.videoFolders.map { it.name })
      assertNull(viewModel.uiState.value.selectedVideoFolderId)

      viewModel.openVideoFolder("b_mov")
      assertEquals("Movies", viewModel.uiState.value.selectedVideoFolder?.name)
      assertEquals(listOf("Trailer"), viewModel.uiState.value.videosInSelectedFolder.map { it.title })

      // Refresh while folder still exists retains selection
      viewModel.refreshVideos()
      advanceUntilIdle()
      assertEquals("b_mov", viewModel.uiState.value.selectedVideoFolderId)

      // Refresh after folder becomes empty clears selection so user isn't stuck in empty folder
      includeMovies = false
      viewModel.refreshVideos()
      advanceUntilIdle()
      assertNull(viewModel.uiState.value.selectedVideoFolderId)
      assertEquals(listOf("Camera"), viewModel.uiState.value.videoFolders.map { it.name })

      // Open Camera then close cleanly
      viewModel.openVideoFolder("b_cam")
      assertEquals(2, viewModel.uiState.value.videosInSelectedFolder.size)
      viewModel.closeVideoFolder()
      assertNull(viewModel.uiState.value.selectedVideoFolderId)

      // Revoking permission clears folders and active selection
      viewModel.openVideoFolder("b_cam")
      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = false,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()
      assertTrue(viewModel.uiState.value.videoFolders.isEmpty())
      assertNull(viewModel.uiState.value.selectedVideoFolderId)
    }

  @Test
  fun `music folder navigation opens closes clears deselected folder and clears on revocation`() =
    runTest {
      Dispatchers.setMain(StandardTestDispatcher(testScheduler))
      val fakeRepo =
        FakeMediaRepository(
          videosResult = { emptyList() },
          musicResult = {
            listOf(
              AudioItem(
                id = 1L,
                contentUri = Uri.parse("content://media/external/audio/media/1"),
                title = "Pop Song",
                artist = "Artist 1",
                durationMs = 100_000L,
                bucketId = "b_pop",
                bucketDisplayName = "Pop",
                folderPath = "Music/Pop",
              ),
              AudioItem(
                id = 2L,
                contentUri = Uri.parse("content://media/external/audio/media/2"),
                title = "Jazz Song",
                artist = "Artist 2",
                durationMs = 140_000L,
                bucketId = "b_jazz",
                bucketDisplayName = "Jazz",
                folderPath = "Music/Jazz",
              ),
              AudioItem(
                id = 3L,
                contentUri = Uri.parse("content://media/external/audio/media/3"),
                title = "Call Rec 1",
                artist = "Phone",
                durationMs = 30_000L,
                bucketId = "b_rec",
                bucketDisplayName = "Recordings",
                folderPath = "Recordings",
              ),
            )
          },
        )
      val viewModel = MediaLibraryViewModel(fakeRepo)

      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()

      // Allowed audio folders omit "Recordings" by default
      assertEquals(listOf("Jazz", "Pop"), viewModel.uiState.value.audioFolders.map { it.name })
      assertNull(viewModel.uiState.value.selectedMusicFolderId)

      viewModel.openMusicFolder("b_jazz")
      assertEquals("Jazz", viewModel.uiState.value.selectedMusicFolder?.name)
      assertEquals(listOf("Jazz Song"), viewModel.uiState.value.tracksInSelectedMusicFolder.map { it.title })

      // Filtering strictly to Music/Pop clears selectedMusicFolderId for b_jazz since it is no longer allowed
      viewModel.toggleMusicFolder("Music/Pop")
      assertNull(viewModel.uiState.value.selectedMusicFolderId)
      assertEquals(listOf("Pop"), viewModel.uiState.value.audioFolders.map { it.name })

      // Opening Pop and closing returns cleanly
      viewModel.openMusicFolder("b_pop")
      assertEquals(listOf("Pop Song"), viewModel.uiState.value.tracksInSelectedMusicFolder.map { it.title })
      viewModel.closeMusicFolder()
      assertNull(viewModel.uiState.value.selectedMusicFolderId)

      // Revoking audio permission clears audioFolders and selectedMusicFolderId
      viewModel.openMusicFolder("b_pop")
      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = false,
          hasAudioPermission = false,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()
      assertTrue(viewModel.uiState.value.audioFolders.isEmpty())
      assertNull(viewModel.uiState.value.selectedMusicFolderId)
    }

  @Test
  fun `showHiddenFolders excludes dot folders when OFF and live-refreshes Videos and Music when toggled`() =
    runTest {
      Dispatchers.setMain(StandardTestDispatcher(testScheduler))
      var videoQueries = 0
      var musicQueries = 0
      val fakeRepo =
        object : MediaRepository {
          override suspend fun queryVideos(): List<VideoItem> = queryVideos(includeHiddenFolders = false)

          override suspend fun queryMusic(): List<AudioItem> = queryMusic(includeHiddenFolders = false)

          override suspend fun queryVideos(includeHiddenFolders: Boolean): List<VideoItem> {
            videoQueries++
            return buildList {
              add(
                VideoItem(
                  id = 1L,
                  contentUri = Uri.parse("content://media/external/video/media/1"),
                  title = "Public Reel",
                  durationMs = 20_000L,
                  bucketId = "b_pub",
                  bucketDisplayName = "Movies",
                  folderPath = "Movies",
                )
              )
              if (includeHiddenFolders) {
                add(
                  VideoItem(
                    id = -101L,
                    contentUri = Uri.parse("file:///storage/emulated/0/Movies/.secret/SecretReel.mp4"),
                    title = "Secret Reel",
                    durationMs = 30_000L,
                    bucketId = "Movies/.secret",
                    bucketDisplayName = ".secret",
                    folderPath = "Movies/.secret",
                  )
                )
              }
            }
          }

          override suspend fun queryMusic(includeHiddenFolders: Boolean): List<AudioItem> {
            musicQueries++
            return buildList {
              add(
                AudioItem(
                  id = 10L,
                  contentUri = Uri.parse("content://media/external/audio/media/10"),
                  title = "Public Song",
                  artist = "Artist",
                  durationMs = 100_000L,
                  bucketId = "b_music",
                  bucketDisplayName = "Pop",
                  folderPath = "Music/Pop",
                )
              )
              if (includeHiddenFolders) {
                add(
                  AudioItem(
                    id = -201L,
                    contentUri = Uri.parse("file:///storage/emulated/0/.vault/HiddenSong.mp3"),
                    title = "Hidden Song",
                    artist = "Unknown",
                    durationMs = 90_000L,
                    bucketId = ".vault",
                    bucketDisplayName = ".vault",
                    folderPath = ".vault",
                  )
                )
              }
            }
          }
        }

      val viewModel = MediaLibraryViewModel(fakeRepo, initialShowHiddenFolders = false)
      viewModel.syncPermissionsAndPrefetch(
        MediaPermissionStatus(
          hasVideoPermission = true,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        )
      )
      advanceUntilIdle()

      // Default OFF: hidden folders excluded
      assertEquals(listOf("Movies"), viewModel.uiState.value.videoFolders.map { it.name })
      assertEquals(listOf("Pop"), viewModel.uiState.value.audioFolders.map { it.name })
      assertEquals(1, videoQueries)
      assertEquals(1, musicQueries)

      // Toggle ON -> triggers live refresh & includes hidden folders
      viewModel.setShowHiddenFolders(true)
      advanceUntilIdle()

      assertEquals(2, videoQueries)
      assertEquals(2, musicQueries)
      assertEquals(listOf(".secret", "Movies"), viewModel.uiState.value.videoFolders.map { it.name })
      assertEquals(listOf(".vault", "Pop"), viewModel.uiState.value.audioFolders.map { it.name })

      // Open hidden folder, then toggle OFF -> closes hidden folder and excludes it
      viewModel.openVideoFolder("Movies/.secret")
      viewModel.openMusicFolder(".vault")
      assertEquals(".secret", viewModel.uiState.value.selectedVideoFolder?.name)
      assertEquals(".vault", viewModel.uiState.value.selectedMusicFolder?.name)

      viewModel.setShowHiddenFolders(false)
      advanceUntilIdle()

      assertNull(viewModel.uiState.value.selectedVideoFolderId)
      assertNull(viewModel.uiState.value.selectedMusicFolderId)
      assertEquals(listOf("Movies"), viewModel.uiState.value.videoFolders.map { it.name })
      assertEquals(listOf("Pop"), viewModel.uiState.value.audioFolders.map { it.name })
    }

  private class FakeMediaRepository(
    private val videosResult: suspend () -> List<VideoItem>,
    private val musicResult: suspend () -> List<AudioItem>,
  ) : MediaRepository {
    override suspend fun queryVideos(): List<VideoItem> = videosResult()

    override suspend fun queryMusic(): List<AudioItem> = musicResult()
  }
}
