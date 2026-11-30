package com.example

import android.content.Context
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.media.AudioItem
import com.example.media.MediaRepository
import com.example.media.VideoItem
import com.example.other.ExtensionlessFileItem
import com.example.other.OtherFolderScanResult
import com.example.other.OtherFolderScanner
import com.example.permissions.MediaPermissionStatus
import com.example.player.PlayableItem
import com.example.ui.SimpleMediaPlayerApp
import com.example.ui.screens.PlayerScreen
import com.example.ui.theme.SimpleMediaPlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app name string is YOUR_APP_NAME`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("YOUR_APP_NAME", appName)
  }

  @Test
  fun `main activity launches without crashing`() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        assertEquals("YOUR_APP_NAME", activity.title.toString())
      }
    }
  }

  @Test
  fun `shows friendly permission prompt when permissions are not granted`() {
    val deniedStatus =
      MediaPermissionStatus(
        hasVideoPermission = false,
        hasAudioPermission = false,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )

    composeTestRule.setContent {
      SimpleMediaPlayerTheme(darkTheme = true) {
        SimpleMediaPlayerApp(permissionStatusOverride = deniedStatus)
      }
    }

    composeTestRule.onNodeWithText("YOUR_APP_NAME").assertIsDisplayed()
    composeTestRule.onNodeWithText("Media access needed").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Grant Media Permission").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Music").assertIsDisplayed()
    composeTestRule.onNodeWithText("Other").assertIsDisplayed()
  }

  @Test
  fun `renders Videos grid Music list and Other placeholder when granted`() {
    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val fakeRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> =
          listOf(
            VideoItem(
              id = 1L,
              contentUri = Uri.EMPTY,
              title = "Coastal Drone Reel",
              durationMs = 252_000L,
            ),
            VideoItem(
              id = 2L,
              contentUri = Uri.EMPTY,
              title = "Studio Session",
              durationMs = 95_000L,
            ),
          )

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 10L,
              contentUri = Uri.EMPTY,
              title = "Midnight Skyline",
              artist = "Glass Harbor",
              durationMs = 225_000L,
            )
          )
      }

    composeTestRule.setContent {
      SimpleMediaPlayerTheme(darkTheme = true) {
        SimpleMediaPlayerApp(
          permissionStatusOverride = grantedStatus,
          repositoryOverride = fakeRepository,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Coastal Drone Reel").assertIsDisplayed()
    composeTestRule.onNodeWithText("04:12").assertIsDisplayed()
    composeTestRule.onNodeWithText("Studio Session").assertIsDisplayed()
    composeTestRule.onNodeWithText("01:35").assertIsDisplayed()

    // Switch to Music tab
    composeTestRule.onNodeWithText("Music").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Midnight Skyline").assertIsDisplayed()
    composeTestRule.onNodeWithText("Glass Harbor").assertIsDisplayed()
    composeTestRule.onNodeWithText("03:45").assertIsDisplayed()

    // Switch to Other tab session-only folder prompt
    composeTestRule.onNodeWithText("Other").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Session-Only Folder").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Select Folder").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `renders clean empty states and supports refresh when no media exists`() {
    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    var refreshCalls = 0
    val emptyRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> {
          refreshCalls++
          return emptyList()
        }

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }

    composeTestRule.setContent {
      SimpleMediaPlayerTheme(darkTheme = true) {
        SimpleMediaPlayerApp(
          permissionStatusOverride = grantedStatus,
          repositoryOverride = emptyRepository,
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No videos found").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithContentDescription("Refresh").performClick()
    composeTestRule.waitForIdle()
    assertEquals(2, refreshCalls)

    composeTestRule.onNodeWithText("Music").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("No music found").performScrollTo().assertIsDisplayed()
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `tapping video or music item opens PlayerScreen and back returns to tab`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var currentIndex = 0
    val noOpPreparePlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          currentIndex = startIndex
        }

        override fun getCurrentMediaItemIndex(): Int = currentIndex

        override fun prepare() = Unit

        override fun pause() = Unit
      }

    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val fakeRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> =
          listOf(
            VideoItem(
              id = 1L,
              contentUri = Uri.parse("content://media/external/video/media/1"),
              title = "Coastal Drone Reel",
              durationMs = 252_000L,
              mimeType = "video/mp4",
            ),
            VideoItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/video/media/2"),
              title = "Studio Session",
              durationMs = 95_000L,
              mimeType = "video/mp4",
            ),
          )

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 10L,
              contentUri = Uri.parse("content://media/external/audio/media/10"),
              title = "Midnight Skyline",
              artist = "Glass Harbor",
              durationMs = 225_000L,
              mimeType = "audio/mpeg",
            ),
            AudioItem(
              id = 11L,
              contentUri = Uri.parse("content://media/external/audio/media/11"),
              title = "Dawn Echoes",
              artist = "Glass Harbor",
              durationMs = 190_000L,
              mimeType = "audio/flac",
            ),
          )
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { noOpPreparePlayer },
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Studio Session").performClick()
      composeTestRule.waitForIdle()

      // Player top overlay displays tapped video name, counter, and Back button
      composeTestRule.onNodeWithText("Studio Session").assertIsDisplayed()
      composeTestRule.onNodeWithText("2 / 2").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()

      // Returns to Videos tab
      composeTestRule.onNodeWithText("Coastal Drone Reel").assertIsDisplayed()

      // Switch to Music tab and tap track
      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Midnight Skyline").performClick()
      composeTestRule.waitForIdle()

      // Audio player renders artwork card and top bar
      composeTestRule.onNodeWithText("Audio Playback").assertIsDisplayed()
      assertEquals(
        2,
        composeTestRule.onAllNodesWithText("Midnight Skyline").fetchSemanticsNodes().size,
      )
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()

      // Returns to Music tab
      composeTestRule.onNodeWithText("Dawn Echoes").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
    }
  }

  @Test
  fun `other tab supports virtual format playback and resets state when switching tabs`() {
    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val fakeRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }
    val fakeTreeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ATemp")
    val fakeScanner = OtherFolderScanner {
      OtherFolderScanResult(
        folderName = "TempCache",
        files =
          listOf(
            ExtensionlessFileItem(
              uri = Uri.parse("content://com.android.externalstorage.documents/document/1"),
              originalName = "tempfile720",
              sizeBytes = 420L * 1024L * 1024L,
            ),
            ExtensionlessFileItem(
              uri = Uri.parse("content://com.android.externalstorage.documents/document/2"),
              originalName = "tempfile1080",
              sizeBytes = 840L * 1024L * 1024L,
            ),
          ),
      )
    }

    composeTestRule.setContent {
      SimpleMediaPlayerTheme(darkTheme = true) {
        SimpleMediaPlayerApp(
          permissionStatusOverride = grantedStatus,
          repositoryOverride = fakeRepository,
          otherFolderScannerOverride = fakeScanner,
          otherFolderPickerOverride = { onPicked -> onPicked(fakeTreeUri) },
        )
      }
    }

    composeTestRule.onNodeWithText("Other").performClick()
    composeTestRule.waitForIdle()

    // Step A: Select Folder
    composeTestRule.onNodeWithText("Select Folder").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("TempCache"))
    composeTestRule.onNodeWithText("TempCache").assertIsDisplayed()
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("tempfile720"))
    composeTestRule.onNodeWithText("tempfile720").assertIsDisplayed()

    // Unsupported format inline error blocks playback
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Virtual format"))
    composeTestRule.onNodeWithText("Virtual format").performTextReplacement("xyz")
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("tempfile720.xyz"))
    composeTestRule.onNodeWithText("tempfile720.xyz").performClick()
    composeTestRule.waitForIdle()
    val unsupportedError =
      "Unsupported format \".xyz\". Try mkv, mp4, webm, avi, mov, 3gp, ts, mp3, m4a, aac, wav, flac, or ogg."
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(unsupportedError))
    composeTestRule.onNodeWithText(unsupportedError).assertIsDisplayed()

    // Quick-tap chip sets format cleanly and updates virtual names
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("mkv"))
    composeTestRule.onNodeWithText("mkv").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("tempfile720.mkv"))
    composeTestRule.onNodeWithText("tempfile720.mkv").assertIsDisplayed()
    composeTestRule.onNodeWithText("420.0 MB").assertIsDisplayed()

    // Tapping opens PlayerScreen with virtual displayName and playlist counter
    composeTestRule.onNodeWithText("tempfile720.mkv").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("tempfile720.mkv").assertIsDisplayed()
    composeTestRule.onNodeWithText("1 / 2").assertIsDisplayed()

    // Returning via Back preserves active session while still on Other tab
    composeTestRule.onNodeWithContentDescription("Back").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("TempCache"))
    composeTestRule.onNodeWithText("TempCache").assertIsDisplayed()

    // Privacy reset: switching away from Other tab wipes folder, format, and list
    composeTestRule.onNodeWithText("Videos").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Other").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Select Folder").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `other tab shows empty state when folder has no extensionless files`() {
    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val emptyRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }
    val fakeTreeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3AEmpty")
    val emptyScanner = OtherFolderScanner {
      OtherFolderScanResult(folderName = "EmptyDir", files = emptyList())
    }

    composeTestRule.setContent {
      SimpleMediaPlayerTheme(darkTheme = true) {
        SimpleMediaPlayerApp(
          permissionStatusOverride = grantedStatus,
          repositoryOverride = emptyRepository,
          otherFolderScannerOverride = emptyScanner,
          otherFolderPickerOverride = { onPicked -> onPicked(fakeTreeUri) },
        )
      }
    }

    composeTestRule.onNodeWithText("Other").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Select Folder").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    val emptyMessage = "No extensionless files found in this folder"
    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(emptyMessage))
    composeTestRule.onNodeWithText(emptyMessage).assertIsDisplayed()
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `player screen shows friendly format error overlay with Go Back on player error`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    val listeners = mutableListOf<Player.Listener>()
    val testPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun addListener(listener: Player.Listener) {
          super.addListener(listener)
          listeners.add(listener)
        }

        override fun removeListener(listener: Player.Listener) {
          super.removeListener(listener)
          listeners.remove(listener)
        }
      }
    var backClicked = false

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          PlayerScreen(
            playlist =
              listOf(
                PlayableItem(
                  uri = Uri.parse("content://com.android.externalstorage.documents/document/1"),
                  displayName = "tempfile720.mkv",
                  mimeTypeOverride = "video/x-matroska",
                  isAudio = false,
                )
              ),
            startIndex = 0,
            onBack = { backClicked = true },
            playerOverride = testPlayer,
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.runOnUiThread {
        val error =
          PlaybackException(
            "Malformed container",
            null,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
          )
        listeners.toList().forEach { it.onPlayerError(error) }
      }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithText("Playback Error").performScrollTo().assertIsDisplayed()
      composeTestRule
        .onNodeWithText("Could not play this file as .mkv. Try another format.")
        .performScrollTo()
        .assertIsDisplayed()
      composeTestRule.onNodeWithText("Go Back").performScrollTo().performClick()
      assertTrue(backClicked)
    } finally {
      underlyingPlayer.release()
    }
  }

  @Test
  fun `other tab resets folder format and files when app goes to background ON_STOP`() {
    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val emptyRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }
    val fakeTreeUri = Uri.parse("content://com.android.externalstorage.documents/tree/primary%3ATemp")
    val fakeScanner = OtherFolderScanner {
      OtherFolderScanResult(
        folderName = "TempCache",
        files =
          listOf(
            ExtensionlessFileItem(
              uri = Uri.parse("content://com.android.externalstorage.documents/document/1"),
              originalName = "tempfile720",
              sizeBytes = 1024L,
            )
          ),
      )
    }
    val lifecycleOwner =
      object : LifecycleOwner {
        val registry =
          LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle
          get() = registry
      }

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = emptyRepository,
            otherFolderScannerOverride = fakeScanner,
            otherFolderPickerOverride = { onPicked -> onPicked(fakeTreeUri) },
          )
        }
      }
    }

    composeTestRule.onNodeWithText("Other").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Select Folder").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("TempCache"))
    composeTestRule.onNodeWithText("TempCache").assertIsDisplayed()

    // Simulate app moving to background (ON_STOP) then reopening later (ON_RESUME)
    composeTestRule.runOnUiThread {
      lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }
    composeTestRule.waitForIdle()
    composeTestRule.runOnUiThread {
      lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Select Folder").performScrollTo().assertIsDisplayed()
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `vlc controls support lock unlock resize cycling and orientation toggle`() {
    val activityController = Robolectric.buildActivity(MainActivity::class.java).setup()
    val hostActivity = activityController.get()
    val underlyingPlayer = ExoPlayer.Builder(hostActivity).build()
    val testPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun prepare() = Unit

        override fun pause() = Unit

        override fun getDuration(): Long = 120_000L

        override fun getCurrentPosition(): Long = 30_000L
      }
    var showPlayer by mutableStateOf(true)

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(
          androidx.compose.ui.platform.LocalContext provides hostActivity
        ) {
          SimpleMediaPlayerTheme(darkTheme = true) {
            if (showPlayer) {
              PlayerScreen(
                playlist =
                  listOf(
                    PlayableItem(
                      uri = Uri.parse("content://media/external/video/media/1"),
                      displayName = "VLC Demo Clip.mkv",
                      mimeTypeOverride = "video/x-matroska",
                      isAudio = false,
                    ),
                    PlayableItem(
                      uri = Uri.parse("content://media/external/video/media/2"),
                      displayName = "Second Clip.mkv",
                      mimeTypeOverride = "video/x-matroska",
                      isAudio = false,
                    ),
                  ),
                startIndex = 0,
                onBack = { showPlayer = false },
                playerOverride = testPlayer,
              )
            }
          }
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("VLC Demo Clip.mkv").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Lock Screen").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Previous").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Next").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Resize Mode").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Rotate Screen").assertIsDisplayed()

      // Cycle resize mode FIT -> ZOOM -> FILL -> FIXED_WIDTH -> FIT
      composeTestRule.onNodeWithContentDescription("Resize Mode").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Zoom").assertIsDisplayed()

      composeTestRule.onNodeWithContentDescription("Resize Mode").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Fill").assertIsDisplayed()

      // Lock screen hides controls and leaves Unlock button
      composeTestRule.onNodeWithContentDescription("Lock Screen").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithContentDescription("Unlock Screen").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Resize Mode").assertDoesNotExist()

      // Unlock restores controls
      composeTestRule.onNodeWithContentDescription("Unlock Screen").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithContentDescription("Lock Screen").assertIsDisplayed()

      // Rotate toggles landscape then portrait, and exiting restores unspecified
      composeTestRule.onNodeWithContentDescription("Rotate Screen").performClick()
      composeTestRule.waitForIdle()
      assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, hostActivity.requestedOrientation)

      composeTestRule.onNodeWithContentDescription("Rotate Screen").performClick()
      composeTestRule.waitForIdle()
      assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, hostActivity.requestedOrientation)

      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, hostActivity.requestedOrientation)
    } finally {
      underlyingPlayer.release()
      activityController.pause().stop().destroy()
    }
  }
}
