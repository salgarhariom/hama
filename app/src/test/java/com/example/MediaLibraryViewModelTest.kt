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

  private class FakeMediaRepository(
    private val videosResult: suspend () -> List<VideoItem>,
    private val musicResult: suspend () -> List<AudioItem>,
  ) : MediaRepository {
    override suspend fun queryVideos(): List<VideoItem> = videosResult()

    override suspend fun queryMusic(): List<AudioItem> = musicResult()
  }
}
