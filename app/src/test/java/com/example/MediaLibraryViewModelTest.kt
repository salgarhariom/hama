package com.example

import android.net.Uri
import com.example.media.AudioItem
import com.example.media.MediaRepository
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

  private class FakeMediaRepository(
    private val videosResult: suspend () -> List<VideoItem>,
    private val musicResult: suspend () -> List<AudioItem>,
  ) : MediaRepository {
    override suspend fun queryVideos(): List<VideoItem> = videosResult()

    override suspend fun queryMusic(): List<AudioItem> = musicResult()
  }
}
