package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.media.AudioItem
import com.example.media.MediaRepository
import com.example.media.SharedPrefsMusicFolderPrefsStore
import com.example.media.VideoItem
import com.example.other.ExtensionlessFileItem
import com.example.other.OtherFolderScanResult
import com.example.other.OtherFolderScanner
import com.example.permissions.MediaPermissionStatus
import com.example.player.AudioPlaybackMode
import com.example.player.LiquidGlassSettings
import com.example.player.PlayableItem
import com.example.player.SharedPrefsAudioPlaybackModeStore
import com.example.player.SharedPrefsLiquidGlassSettingsStore
import com.example.settings.LauncherIconPreset
import com.example.settings.SharedPrefsDeveloperSettingsStore
import com.example.ui.SimpleMediaPlayerApp
import com.example.ui.screens.PlayerScreen
import com.example.ui.theme.SimpleMediaPlayerTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
  fun `app name string is Hama Player`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Hama Player", appName)
  }

  @Test
  fun `main activity launches without crashing`() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        assertEquals("Hama Player", activity.title.toString())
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

    composeTestRule.onNodeWithText("Hama Player").assertIsDisplayed()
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
    composeTestRule.onNodeWithText("Device Storage").assertIsDisplayed()
    composeTestRule.onNodeWithText("2 videos", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Coastal Drone Reel").assertDoesNotExist()

    composeTestRule.onNodeWithText("Device Storage").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Coastal Drone Reel").assertIsDisplayed()
    composeTestRule.onNodeWithText("04:12").assertIsDisplayed()
    composeTestRule.onNodeWithText("Studio Session").assertIsDisplayed()
    composeTestRule.onNodeWithText("01:35").assertIsDisplayed()

    // Switch to Music tab (folder-first)
    composeTestRule.onNodeWithText("Music").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Device Storage").assertIsDisplayed()
    composeTestRule.onNodeWithText("1 song", substring = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("Midnight Skyline").assertDoesNotExist()

    composeTestRule.onNodeWithText("Device Storage").performClick()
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
      composeTestRule.onNodeWithText("Device Storage").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Studio Session").performClick()
      composeTestRule.waitForIdle()

      // Player top overlay displays tapped video name, counter, and Back button
      composeTestRule.onNodeWithText("Studio Session").assertIsDisplayed()
      composeTestRule.onNodeWithText("2 / 2").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()

      // Returns to Videos folder view
      composeTestRule.onNodeWithText("Coastal Drone Reel").assertIsDisplayed()

      // Switch to Music tab, open folder, and tap track
      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Device Storage").performClick()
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

      // Returns to Music folder view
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
        // First failure triggers automatic container-sniff retry; second failure shows error overlay
        listeners.toList().forEach { it.onPlayerError(error) }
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

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `scrolling to video 15 and tapping starts PlayerScreen at index 14 not first video`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var recordedStartIndex = -1
    var recordedSeekDefaultIndex = -1
    var preparedCount = 0
    val trackingPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          recordedStartIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) {
          recordedSeekDefaultIndex = mediaItemIndex
        }

        override fun getCurrentMediaItemIndex(): Int = recordedStartIndex.coerceAtLeast(0)

        override fun prepare() {
          preparedCount++
        }

        override fun pause() = Unit
      }

    val grantedStatus =
      MediaPermissionStatus(
        hasVideoPermission = true,
        hasAudioPermission = true,
        isPartialVideoOnly = false,
        isAndroid13Plus = true,
      )
    val twentyVideos =
      (1..20).map { num ->
        VideoItem(
          id = num.toLong(),
          contentUri = Uri.parse("content://media/external/video/media/$num"),
          title = "Clip Number $num",
          durationMs = num * 10_000L,
          mimeType = "video/mp4",
        )
      }
    val fakeRepository =
      object : MediaRepository {
        override suspend fun queryVideos(): List<VideoItem> = twentyVideos

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { trackingPlayer },
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Device Storage").assertIsDisplayed()
      composeTestRule.onNodeWithText("20 videos", substring = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Device Storage").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Clip Number 15"))
      composeTestRule.onNodeWithText("Clip Number 15").performClick()
      composeTestRule.waitForIdle()

      assertEquals(14, recordedStartIndex)
      assertEquals(14, recordedSeekDefaultIndex)
      assertTrue(preparedCount >= 1)
      composeTestRule.onNodeWithText("Clip Number 15").assertIsDisplayed()
      composeTestRule.onNodeWithText("15 / 20").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
    }
  }

  @Test
  fun `developer settings edits title picks logo switches launcher preset and resets defaults`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = SharedPrefsDeveloperSettingsStore(context)
    store.resetToDefaults()

    // Create a tiny real PNG file in cache to test gallery logo picking + internal copy
    val tempImageFile = File(context.cacheDir, "test_picked_logo.png")
    val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
    FileOutputStream(tempImageFile).use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    bitmap.recycle()
    val pickedImageUri = Uri.fromFile(tempImageFile)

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

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = emptyRepository,
            developerSettingsStoreOverride = store,
            logoPickerOverride = { onPicked -> onPicked(pickedImageUri) },
          )
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Hama Player").assertIsDisplayed()

      // Open Developer Settings via top-bar gear icon
      composeTestRule.onNodeWithContentDescription("Developer Settings").performClick()
      composeTestRule.waitForIdle()

      // Edit and save custom App Title
      composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("App Title"))
      composeTestRule.onNodeWithText("App Title").performTextReplacement("Studio Deck")
      composeTestRule.onNodeWithText("Save Title").performClick()
      composeTestRule.waitForIdle()
      assertEquals("Studio Deck", store.loadState().customAppTitle)

      // Pick custom In-App Logo
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Pick Image from Gallery"))
      composeTestRule.onNodeWithText("Pick Image from Gallery").performClick()
      composeTestRule.waitForIdle()
      assertNotNull(store.loadState().customLogoPath)

      // Switch Launcher Icon Preset via PackageManager
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Simple Gallery"))
      composeTestRule.onNodeWithText("Simple Gallery").performClick()
      composeTestRule.waitForIdle()
      assertEquals(LauncherIconPreset.SIMPLE_GALLERY, store.loadState().launcherPreset)
      val pm = context.packageManager
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        pm.getComponentEnabledSetting(
          ComponentName(context.packageName, LauncherIconPreset.SIMPLE_GALLERY.aliasClassName)
        ),
      )
      assertEquals(
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        pm.getComponentEnabledSetting(
          ComponentName(context.packageName, LauncherIconPreset.DEFAULT.aliasClassName)
        ),
      )

      // Return to home screen and verify custom title appears in top bar
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Studio Deck").assertIsDisplayed()

      // Re-open Developer Settings and Reset to Defaults
      composeTestRule.onNodeWithContentDescription("Developer Settings").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Reset to Defaults"))
      composeTestRule.onNodeWithText("Reset to Defaults").performClick()
      composeTestRule.waitForIdle()

      val resetState = store.loadState()
      assertEquals("", resetState.customAppTitle)
      assertNull(resetState.customLogoPath)
      assertEquals(LauncherIconPreset.DEFAULT, resetState.launcherPreset)

      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Hama Player").assertIsDisplayed()
    } finally {
      tempImageFile.delete()
      store.resetToDefaults()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `music tab excludes recording folders by default and filters playback to selected folders`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val folderPrefs = SharedPrefsMusicFolderPrefsStore(context)
    folderPrefs.saveSelectedFolders(emptySet())
    folderPrefs.saveShowRecordingFolders(false)

    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var lastPlaylistCount = -1
    var lastStartIndex = -1
    val trackingPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          lastPlaylistCount = mediaItems.size
          lastStartIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun getCurrentMediaItemIndex(): Int = lastStartIndex.coerceAtLeast(0)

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
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 1L,
              contentUri = Uri.parse("content://media/external/audio/media/1"),
              title = "Midnight Skyline",
              artist = "Glass Harbor",
              durationMs = 225_000L,
              mimeType = "audio/mpeg",
              folderPath = "Music/Pop",
            ),
            AudioItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/audio/media/2"),
              title = "Dawn Echoes",
              artist = "Glass Harbor",
              durationMs = 190_000L,
              mimeType = "audio/flac",
              folderPath = "Downloads/Indie",
            ),
            AudioItem(
              id = 3L,
              contentUri = Uri.parse("content://media/external/audio/media/3"),
              title = "Call_2026_1201",
              artist = "Unknown",
              durationMs = 45_000L,
              mimeType = "audio/m4a",
              folderPath = "MIUI/sound_recorder",
            ),
          )
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { trackingPlayer },
            musicFolderPrefsStoreOverride = folderPrefs,
          )
        }
      }

      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()

      // Non-recording music folders shown; recording folder and flat songs excluded by default
      composeTestRule.onNodeWithText("Pop").assertIsDisplayed()
      composeTestRule.onNodeWithText("Indie").assertIsDisplayed()
      composeTestRule.onNodeWithText("sound_recorder").assertDoesNotExist()
      composeTestRule.onNodeWithText("Call_2026_1201").assertDoesNotExist()
      composeTestRule.onNodeWithText("Choose Music Folders").assertIsDisplayed()

      // Open Folders filter bottom sheet via top bar icon
      composeTestRule.onNodeWithContentDescription("Folders").performClick()
      composeTestRule.waitForIdle()

      val inMusicSheet = hasAnyAncestor(hasTestTag("music_folders_sheet"))
      composeTestRule.onNodeWithText("Music Folders").assertIsDisplayed()
      composeTestRule.onNode(inMusicSheet and hasText("Pop")).assertIsDisplayed()
      composeTestRule.onNode(inMusicSheet and hasText("Indie")).assertIsDisplayed()
      composeTestRule.onNode(inMusicSheet and hasText("sound_recorder")).assertDoesNotExist()

      // Toggle "Show recording folders" reveals MIUI/sound_recorder
      composeTestRule.onNodeWithText("Show recording folders").performClick()
      composeTestRule.waitForIdle()
      val sheetListMatcher =
        inMusicSheet and
          hasScrollToIndexAction() and
          (hasAnyDescendant(hasText("Pop")) or
            hasAnyDescendant(hasText("Indie")) or
            hasAnyDescendant(hasText("sound_recorder")))
      composeTestRule.onNode(sheetListMatcher).performScrollToNode(hasText("sound_recorder"))
      composeTestRule.onNode(inMusicSheet and hasText("sound_recorder")).assertIsDisplayed()

      // Select only Music/Pop and close sheet
      composeTestRule.onNode(sheetListMatcher).performScrollToNode(hasText("Pop"))
      composeTestRule.onNode(inMusicSheet and hasText("Pop")).performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Done").performClick()
      composeTestRule.waitForIdle()

      // Music tab now shows ONLY Music/Pop folder and persists selection
      assertEquals(setOf("Music/Pop"), folderPrefs.loadSelectedFolders())
      composeTestRule.onNodeWithText("1 folder(s) selected").assertIsDisplayed()
      composeTestRule.onNodeWithText("Pop").assertIsDisplayed()
      composeTestRule.onNodeWithText("Indie").assertDoesNotExist()

      // Open Pop folder and play the track -> passes only the filtered 1-item playlist
      composeTestRule.onNodeWithText("Pop").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Midnight Skyline").assertIsDisplayed()
      composeTestRule.onNodeWithText("Midnight Skyline").performClick()
      composeTestRule.waitForIdle()
      assertEquals(1, lastPlaylistCount)
      assertEquals(0, lastStartIndex)
    } finally {
      underlyingPlayer.release()
      folderPrefs.saveSelectedFolders(emptySet())
      folderPrefs.saveShowRecordingFolders(false)
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 7 slim time bar toggles remaining time and horizontal swipe seeks with mx pill`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var lastSeekToMs = -1L
    val testPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun prepare() = Unit

        override fun pause() = Unit

        override fun getDuration(): Long = 120_000L

        override fun getCurrentPosition(): Long = 30_000L

        override fun seekTo(positionMs: Long) {
          lastSeekToMs = positionMs
        }
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          PlayerScreen(
            playlist =
              listOf(
                PlayableItem(
                  uri = Uri.parse("content://media/external/video/media/1"),
                  displayName = "MX Gesture Clip.mkv",
                  mimeTypeOverride = "video/x-matroska",
                  isAudio = false,
                )
              ),
            startIndex = 0,
            onBack = {},
            playerOverride = testPlayer,
          )
        }
      }

      composeTestRule.waitForIdle()

      // Slim bar renders elapsed time (00:30) and remaining time (-01:30) by default
      composeTestRule.onNodeWithText("00:30").assertIsDisplayed()
      composeTestRule.onNodeWithText("-01:30").assertIsDisplayed()

      // Tapping remaining time toggles to total duration (02:00) and back
      composeTestRule.onNodeWithText("-01:30").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("02:00").assertIsDisplayed()

      composeTestRule.onNodeWithText("02:00").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("-01:30").assertIsDisplayed()

      // Horizontal swipe across video shows live MX pill with delta badge and seeks on release
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput {
        down(center)
        moveBy(Offset(x = width * 0.25f, y = 0f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNode(hasText("[+", substring = true)).assertIsDisplayed()

      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()
      assertTrue(lastSeekToMs > 30_000L)
    } finally {
      underlyingPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 9 folder-first videos tab opens folder handles system back and scopes playlist to folder`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var lastPlaylistCount = -1
    var lastStartIndex = -1
    val trackingPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          lastPlaylistCount = mediaItems.size
          lastStartIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun getCurrentMediaItemIndex(): Int = lastStartIndex.coerceAtLeast(0)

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
              title = "Camera Walk",
              durationMs = 45_000L,
              mimeType = "video/mp4",
              bucketId = "bucket_camera",
              bucketDisplayName = "Camera",
              folderPath = "DCIM/Camera",
            ),
            VideoItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/video/media/2"),
              title = "Camera Sunset",
              durationMs = 80_000L,
              mimeType = "video/mp4",
              bucketId = "bucket_camera",
              bucketDisplayName = "Camera",
              folderPath = "DCIM/Camera",
            ),
            VideoItem(
              id = 3L,
              contentUri = Uri.parse("content://media/external/video/media/3"),
              title = "Cinema Feature",
              durationMs = 150_000L,
              mimeType = "video/x-matroska",
              bucketId = "bucket_movies",
              bucketDisplayName = "Movies",
              folderPath = "Movies",
            ),
          )

        override suspend fun queryMusic(): List<AudioItem> = emptyList()
      }

    var backDispatcher: OnBackPressedDispatcher? = null

    try {
      composeTestRule.setContent {
        backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { trackingPlayer },
          )
        }
      }

      composeTestRule.waitForIdle()

      // Folder list is shown first; individual video titles are hidden until a folder is opened
      composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
      composeTestRule.onNodeWithText("2 videos", substring = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Movies").assertIsDisplayed()
      composeTestRule.onNodeWithText("1 video", substring = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Camera Walk").assertDoesNotExist()
      composeTestRule.onNodeWithText("Cinema Feature").assertDoesNotExist()

      // Tap "Camera" folder -> top bar updates and only Camera videos render
      composeTestRule.onNodeWithText("Camera").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
      composeTestRule.onNodeWithText("Camera Walk").assertIsDisplayed()
      composeTestRule.onNodeWithText("Camera Sunset").assertIsDisplayed()
      composeTestRule.onNodeWithText("Cinema Feature").assertDoesNotExist()

      // System Back inside folder returns to folder list
      composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Movies").assertIsDisplayed()
      composeTestRule.onNodeWithText("Camera Walk").assertDoesNotExist()

      // Re-open Camera, play second video -> playlist contains ONLY the 2 Camera videos starting at index 1
      composeTestRule.onNodeWithText("Camera").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Camera Sunset").performClick()
      composeTestRule.waitForIdle()

      assertEquals(2, lastPlaylistCount)
      assertEquals(1, lastStartIndex)
      composeTestRule.onNodeWithText("Camera Sunset").assertIsDisplayed()
      composeTestRule.onNodeWithText("2 / 2").assertIsDisplayed()

      // Back from player returns to Camera folder; top-bar Back returns to folder list
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Camera Walk").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Movies").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 10 folder-first music tab excludes recordings handles system back and scopes playlist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val folderPrefs = SharedPrefsMusicFolderPrefsStore(context)
    folderPrefs.saveSelectedFolders(emptySet())
    folderPrefs.saveShowRecordingFolders(false)

    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var lastPlaylistCount = -1
    var lastStartIndex = -1
    val trackingPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          lastPlaylistCount = mediaItems.size
          lastStartIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun getCurrentMediaItemIndex(): Int = lastStartIndex.coerceAtLeast(0)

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
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 1L,
              contentUri = Uri.parse("content://media/external/audio/media/1"),
              title = "Neon Drive",
              artist = "Artist One",
              durationMs = 195_000L,
              mimeType = "audio/mpeg",
              bucketId = "b_synth",
              bucketDisplayName = "Synthwave",
              folderPath = "Music/Synthwave",
            ),
            AudioItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/audio/media/2"),
              title = "City Lights",
              artist = "Artist Two",
              durationMs = 210_000L,
              mimeType = "audio/flac",
              bucketId = "b_synth",
              bucketDisplayName = "Synthwave",
              folderPath = "Music/Synthwave",
            ),
            AudioItem(
              id = 3L,
              contentUri = Uri.parse("content://media/external/audio/media/3"),
              title = "Blue Note",
              artist = "Quartet",
              durationMs = 240_000L,
              mimeType = "audio/ogg",
              bucketId = "b_jazz",
              bucketDisplayName = "Jazz",
              folderPath = "Music/Jazz",
            ),
            AudioItem(
              id = 4L,
              contentUri = Uri.parse("content://media/external/audio/media/4"),
              title = "Call_Rec_09",
              artist = "Unknown",
              durationMs = 42_000L,
              mimeType = "audio/m4a",
              bucketId = "b_call",
              bucketDisplayName = "Call Recordings",
              folderPath = "Recordings/Call Recordings",
            ),
          )
      }

    var backDispatcher: OnBackPressedDispatcher? = null

    try {
      composeTestRule.setContent {
        backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { trackingPlayer },
            musicFolderPrefsStoreOverride = folderPrefs,
          )
        }
      }

      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()

      // Music folder list shown first; recording folder & individual songs hidden by default
      composeTestRule.onNodeWithText("Synthwave").assertIsDisplayed()
      composeTestRule.onNodeWithText("2 songs", substring = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Jazz").assertIsDisplayed()
      composeTestRule.onNodeWithText("1 song", substring = true).assertIsDisplayed()
      composeTestRule.onNodeWithText("Call Recordings").assertDoesNotExist()
      composeTestRule.onNodeWithText("Neon Drive").assertDoesNotExist()
      composeTestRule.onNodeWithText("Blue Note").assertDoesNotExist()
      composeTestRule.onNodeWithContentDescription("Folders").assertIsDisplayed()

      // Tap Synthwave -> top bar shows folder name + Back + Folders icon; only Synthwave songs show
      composeTestRule.onNodeWithText("Synthwave").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Synthwave").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Folders").assertIsDisplayed()
      composeTestRule.onNodeWithText("Neon Drive").assertIsDisplayed()
      composeTestRule.onNodeWithText("City Lights").assertIsDisplayed()
      composeTestRule.onNodeWithText("Blue Note").assertDoesNotExist()

      // System Back inside Music folder returns to Music folder list
      composeTestRule.runOnUiThread { backDispatcher?.onBackPressed() }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Jazz").assertIsDisplayed()
      composeTestRule.onNodeWithText("Neon Drive").assertDoesNotExist()

      // Re-open Synthwave and tap 2nd song -> playlist contains ONLY the 2 Synthwave songs starting at index 1
      composeTestRule.onNodeWithText("Synthwave").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("City Lights").performClick()
      composeTestRule.waitForIdle()

      assertEquals(2, lastPlaylistCount)
      assertEquals(1, lastStartIndex)
      composeTestRule.onNodeWithText("Audio Playback").assertIsDisplayed()
      assertEquals(
        2,
        composeTestRule.onAllNodesWithText("2 / 2").fetchSemanticsNodes().size,
      )

      // Back from PlayerScreen returns to Synthwave folder; top-bar Back returns to Music folder list
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Neon Drive").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Jazz").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
      folderPrefs.saveSelectedFolders(emptySet())
      folderPrefs.saveShowRecordingFolders(false)
    }
  }

  @Test
  fun `stage 11 show hidden folders toggle in developer settings persists and live refreshes tabs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val devStore = SharedPrefsDeveloperSettingsStore(context)
    devStore.resetToDefaults()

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
              title = "Park Walk",
              durationMs = 45_000L,
              bucketId = "b_cam",
              bucketDisplayName = "Camera",
              folderPath = "DCIM/Camera",
            ),
            VideoItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/video/media/2"),
              title = "Secret Clip",
              durationMs = 30_000L,
              bucketId = "b_priv",
              bucketDisplayName = ".Private",
              folderPath = "Movies/.Private",
            ),
          )

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 10L,
              contentUri = Uri.parse("content://media/external/audio/media/10"),
              title = "Skyline",
              artist = "Glass Harbor",
              durationMs = 180_000L,
              bucketId = "b_pop",
              bucketDisplayName = "Pop",
              folderPath = "Music/Pop",
            ),
            AudioItem(
              id = 11L,
              contentUri = Uri.parse("content://media/external/audio/media/11"),
              title = "Hidden Track",
              artist = "Unknown",
              durationMs = 90_000L,
              bucketId = "b_vault",
              bucketDisplayName = ".Vault",
              folderPath = ".Vault",
            ),
          )
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            developerSettingsStoreOverride = devStore,
            hasAllFilesAccessOverride = false,
          )
        }
      }

      composeTestRule.waitForIdle()

      // Default OFF: hidden video & music folders excluded
      composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
      composeTestRule.onNodeWithText(".Private").assertDoesNotExist()
      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Pop").assertIsDisplayed()
      composeTestRule.onNodeWithText(".Vault").assertDoesNotExist()

      // Open Developer Settings and verify Show hidden folders is OFF by default + helper text
      composeTestRule.onNodeWithContentDescription("Developer Settings").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Show hidden folders"))
      composeTestRule.onNodeWithText("Show hidden folders").assertIsDisplayed()
      composeTestRule
        .onNodeWithText("Include folders starting with '.' (dot) in Videos and Music.")
        .assertIsDisplayed()
      composeTestRule
        .onNodeWithTag("show_hidden_folders_switch", useUnmergedTree = true)
        .assertIsOff()
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Allow All Files Access for '.' folders"))
      composeTestRule
        .onNodeWithText("Allow All Files Access for '.' folders")
        .assertIsDisplayed()

      // Toggle ON and verify persistence
      composeTestRule.onNodeWithText("Show hidden folders").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNodeWithTag("show_hidden_folders_switch", useUnmergedTree = true)
        .assertIsOn()
      assertTrue(devStore.loadState().showHiddenFolders)

      // Return -> both Music and Videos show hidden dot folders after live refresh
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText(".Vault").assertIsDisplayed()
      composeTestRule.onNodeWithText("Pop").assertIsDisplayed()

      composeTestRule.onNodeWithText("Videos").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText(".Private").assertIsDisplayed()
      composeTestRule.onNodeWithText("Camera").assertIsDisplayed()

      // Toggle OFF again -> hidden folders disappear live
      composeTestRule.onNodeWithContentDescription("Developer Settings").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNode(hasScrollToIndexAction())
        .performScrollToNode(hasText("Show hidden folders"))
      composeTestRule.onNodeWithText("Show hidden folders").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNodeWithTag("show_hidden_folders_switch", useUnmergedTree = true)
        .assertIsOff()

      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText(".Private").assertDoesNotExist()
      composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
    } finally {
      devStore.resetToDefaults()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 12 audio does not pause on ON_STOP while video pauses on ON_STOP`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingAudioPlayer = ExoPlayer.Builder(context).build()
    val underlyingVideoPlayer = ExoPlayer.Builder(context).build()
    var audioPauseCount = 0
    var videoPauseCount = 0

    val audioPlayer =
      object : ForwardingPlayer(underlyingAudioPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun prepare() = Unit

        override fun pause() {
          audioPauseCount++
        }
      }

    val videoPlayer =
      object : ForwardingPlayer(underlyingVideoPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun prepare() = Unit

        override fun pause() {
          videoPauseCount++
        }
      }

    val lifecycleOwner =
      object : LifecycleOwner {
        val registry =
          LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle
          get() = registry
      }
    var showVideo by mutableStateOf(false)

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(LocalLifecycleOwner provides lifecycleOwner) {
          SimpleMediaPlayerTheme(darkTheme = true) {
            if (!showVideo) {
              PlayerScreen(
                playlist =
                  listOf(
                    PlayableItem(
                      uri = Uri.parse("content://media/external/audio/media/5"),
                      displayName = "Night Horizon.mp3",
                      mimeTypeOverride = "audio/mpeg",
                      isAudio = true,
                    )
                  ),
                startIndex = 0,
                onBack = {},
                playerOverride = audioPlayer,
              )
            } else {
              PlayerScreen(
                playlist =
                  listOf(
                    PlayableItem(
                      uri = Uri.parse("content://media/external/video/media/6"),
                      displayName = "Ocean Clip.mp4",
                      mimeTypeOverride = "video/mp4",
                      isAudio = false,
                    )
                  ),
                startIndex = 0,
                onBack = {},
                playerOverride = videoPlayer,
              )
            }
          }
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.runOnUiThread {
        lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
      }
      composeTestRule.waitForIdle()
      assertEquals(0, audioPauseCount)

      composeTestRule.runOnUiThread {
        lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        showVideo = true
      }
      composeTestRule.waitForIdle()
      composeTestRule.runOnUiThread {
        lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleOwner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
      }
      composeTestRule.waitForIdle()
      assertTrue(videoPauseCount >= 1)
    } finally {
      underlyingAudioPlayer.release()
      underlyingVideoPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 12 background audio shows mini player bar with controls and reopens without restart`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val folderPrefs = SharedPrefsMusicFolderPrefsStore(context)
    folderPrefs.saveSelectedFolders(emptySet())
    folderPrefs.saveShowRecordingFolders(false)

    val underlyingPlayer = ExoPlayer.Builder(context).build()
    var setMediaItemsCalls = 0
    var fakeCurrentIndex = 0
    var fakePlaying = false
    var fakePlayCalls = 0
    var fakePauseCalls = 0
    var fakeStopCalls = 0

    val persistentFakeAudioPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          setMediaItemsCalls++
          fakeCurrentIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) {
          fakeCurrentIndex = mediaItemIndex
        }

        override fun seekTo(mediaItemIndex: Int, positionMs: Long) {
          fakeCurrentIndex = mediaItemIndex
        }

        override fun seekToNextMediaItem() {
          fakeCurrentIndex += 1
        }

        override fun hasNextMediaItem(): Boolean = fakeCurrentIndex == 0

        override fun prepare() = Unit

        override fun setPlayWhenReady(playWhenReady: Boolean) {
          fakePlaying = playWhenReady
        }

        override fun play() {
          fakePlayCalls++
          fakePlaying = true
        }

        override fun pause() {
          fakePauseCalls++
          fakePlaying = false
        }

        override fun stop() {
          fakeStopCalls++
          fakePlaying = false
        }

        override fun clearMediaItems() = Unit

        override fun isPlaying(): Boolean = fakePlaying

        override fun getCurrentMediaItemIndex(): Int = fakeCurrentIndex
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
        override suspend fun queryVideos(): List<VideoItem> = emptyList()

        override suspend fun queryMusic(): List<AudioItem> =
          listOf(
            AudioItem(
              id = 1L,
              contentUri = Uri.parse("content://media/external/audio/media/1"),
              title = "Neon Drive",
              artist = "Synth Lab",
              durationMs = 200_000L,
              mimeType = "audio/mpeg",
              bucketId = "b_synth",
              bucketDisplayName = "Synthwave",
              folderPath = "Music/Synthwave",
            ),
            AudioItem(
              id = 2L,
              contentUri = Uri.parse("content://media/external/audio/media/2"),
              title = "Midnight Rain",
              artist = "Synth Lab",
              durationMs = 180_000L,
              mimeType = "audio/mpeg",
              bucketId = "b_synth",
              bucketDisplayName = "Synthwave",
              folderPath = "Music/Synthwave",
            ),
          )
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          SimpleMediaPlayerApp(
            permissionStatusOverride = grantedStatus,
            repositoryOverride = fakeRepository,
            playerFactoryOverride = { persistentFakeAudioPlayer },
            musicFolderPrefsStoreOverride = folderPrefs,
          )
        }
      }

      composeTestRule.onNodeWithText("Music").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Synthwave").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Neon Drive").performClick()
      composeTestRule.waitForIdle()

      assertEquals(1, setMediaItemsCalls)
      assertTrue(fakePlaying)
      composeTestRule.onNodeWithText("Audio Playback").assertIsDisplayed()

      // Back to Home shows mini-player bar
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("audio_mini_player").assertIsDisplayed()
      composeTestRule.onNodeWithText("Playing in background").assertIsDisplayed()

      // Pause & Resume via mini-player controls
      composeTestRule.onNodeWithContentDescription("Pause").performClick()
      composeTestRule.waitForIdle()
      assertEquals(1, fakePauseCalls)
      assertFalse(fakePlaying)
      composeTestRule.onNodeWithText("Paused").assertIsDisplayed()

      composeTestRule.onNodeWithContentDescription("Play").performClick()
      composeTestRule.waitForIdle()
      assertEquals(1, fakePlayCalls)
      assertTrue(fakePlaying)
      composeTestRule.onNodeWithText("Playing in background").assertIsDisplayed()

      // Tap mini-player Next advances track title to Midnight Rain inside the mini-player
      composeTestRule.onNodeWithContentDescription("Next").performClick()
      composeTestRule.waitForIdle()
      composeTestRule
        .onNode(
          hasAnyAncestor(hasTestTag("audio_mini_player")) and hasText("Midnight Rain"),
          useUnmergedTree = true,
        )
        .assertIsDisplayed()

      // Tap mini-player body -> returns to PlayerScreen without re-calling setMediaItems
      composeTestRule.onNodeWithTag("audio_mini_player").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Audio Playback").assertIsDisplayed()
      assertEquals(1, setMediaItemsCalls)

      // Back to Home -> close mini-player stops audio and hides mini-player
      composeTestRule.onNodeWithContentDescription("Back").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithContentDescription("Close mini player").performClick()
      composeTestRule.waitForIdle()

      assertTrue(fakeStopCalls >= 1)
      composeTestRule.onNodeWithTag("audio_mini_player").assertDoesNotExist()
    } finally {
      underlyingPlayer.release()
      folderPrefs.saveSelectedFolders(emptySet())
      folderPrefs.saveShowRecordingFolders(false)
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 13 liquid glass audio card shows seekbar transport controls and video-behind-glass scrim`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    val listeners = mutableListOf<Player.Listener>()
    var fakeNextClicks = 0
    val testAudioPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun addListener(listener: Player.Listener) {
          super.addListener(listener)
          listeners.add(listener)
        }

        override fun removeListener(listener: Player.Listener) {
          super.removeListener(listener)
          listeners.remove(listener)
        }

        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun prepare() = Unit

        override fun pause() = Unit

        override fun getDuration(): Long = 120_000L

        override fun getCurrentPosition(): Long = 30_000L

        override fun hasNextMediaItem(): Boolean = true

        override fun seekToNextMediaItem() {
          fakeNextClicks++
        }
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          PlayerScreen(
            playlist =
              listOf(
                PlayableItem(
                  uri = Uri.parse("content://media/external/audio/media/21"),
                  displayName = "Midnight Skyline",
                  mimeTypeOverride = "audio/mpeg",
                  isAudio = true,
                  artist = "Glass Harbor",
                ),
                PlayableItem(
                  uri = Uri.parse("content://media/external/audio/media/22"),
                  displayName = "Dawn Echoes",
                  mimeTypeOverride = "audio/flac",
                  isAudio = true,
                  artist = "Glass Harbor",
                ),
              ),
            startIndex = 0,
            onBack = {},
            playerOverride = testAudioPlayer,
          )
        }
      }

      composeTestRule.waitForIdle()

      // Liquid backdrop + Liquid Glass card + badge + artist/format subtitle
      composeTestRule.onNodeWithTag("audio_liquid_backdrop").assertIsDisplayed()
      composeTestRule.onNodeWithTag("audio_liquid_glass_card").assertIsDisplayed()
      composeTestRule.onNodeWithText("Audio Playback").assertIsDisplayed()
      composeTestRule.onNodeWithText("Glass Harbor · MP3").assertIsDisplayed()

      // Seekbar elapsed & remaining time toggle inside Liquid Glass card
      composeTestRule.onNodeWithText("00:30").assertIsDisplayed()
      composeTestRule.onNodeWithText("-01:30").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("02:00").assertIsDisplayed()

      // Glass transport controls inside card
      composeTestRule.onNodeWithContentDescription("Previous").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Play").assertIsDisplayed()
      composeTestRule.onNodeWithContentDescription("Next").performClick()
      assertEquals(1, fakeNextClicks)

      // Pure audio has no video scrim yet; when video frames arrive, dark scrim appears behind glass
      composeTestRule.onNodeWithTag("audio_video_scrim").assertDoesNotExist()
      composeTestRule.runOnUiThread {
        listeners.toList().forEach { it.onVideoSizeChanged(VideoSize(1280, 720)) }
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("audio_video_scrim").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 14 zero-delay left brightness and right volume drags update smoothly without tap interference`() {
    val activityController = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup()
    val hostActivity = activityController.get()
    val audioManager = hostActivity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol / 2).coerceAtLeast(1), 0)
    val initialVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    hostActivity.window.attributes =
      hostActivity.window.attributes.apply { screenBrightness = 0.40f }

    val underlyingPlayer = ExoPlayer.Builder(hostActivity).build()
    var lastSeekMs = -1L
    val testPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) = Unit

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun prepare() = Unit

        override fun pause() = Unit

        override fun getDuration(): Long = 120_000L

        override fun getCurrentPosition(): Long = 30_000L

        override fun seekTo(positionMs: Long) {
          lastSeekMs = positionMs
        }
      }

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(
          androidx.compose.ui.platform.LocalContext provides hostActivity
        ) {
          SimpleMediaPlayerTheme(darkTheme = true) {
            PlayerScreen(
              playlist =
                listOf(
                  PlayableItem(
                    uri = Uri.parse("content://media/external/video/media/90"),
                    displayName = "Smooth Gesture Video.mkv",
                    mimeTypeOverride = "video/x-matroska",
                    isAudio = false,
                  )
                ),
              startIndex = 0,
              onBack = {},
              playerOverride = testPlayer,
            )
          }
        }
      }

      composeTestRule.waitForIdle()

      // Left-half vertical upward drag immediately reveals brightness overlay and updates window brightness
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput {
        val leftStart = Offset(x = width * 0.2f, y = height * 0.65f)
        down(leftStart)
        moveBy(Offset(x = 0f, y = -height * 0.25f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("vlc_brightness_overlay").assertIsDisplayed()
      assertTrue(hostActivity.window.attributes.screenBrightness > 0.45f)
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()

      // Right-half vertical upward drag immediately reveals volume overlay and increments MUSIC volume
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput {
        val rightStart = Offset(x = width * 0.8f, y = height * 0.65f)
        down(rightStart)
        moveBy(Offset(x = 0f, y = -height * 0.25f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("vlc_volume_overlay").assertIsDisplayed()
      assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) >= initialVol)
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()

      // Double-tap on right side still seeks forward +10s
      composeTestRule.onNodeWithTag("player_video_gesture_surface").performTouchInput {
        doubleClick(Offset(x = width * 0.85f, y = height * 0.5f))
      }
      composeTestRule.waitForIdle()
      assertEquals(40_000L, lastSeekMs)
    } finally {
      underlyingPlayer.release()
      activityController.pause().stop().destroy()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 15 audio screen supports horizontal track swipe vertical volume scroll and isolated seekbar drag`() {
    val activityController = Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup()
    val hostActivity = activityController.get()
    val audioManager = hostActivity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol / 2).coerceAtLeast(1), 0)
    val initialVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    val underlyingPlayer = ExoPlayer.Builder(hostActivity).build()
    var fakeIndex = 0
    var nextCalls = 0
    var prevCalls = 0
    var lastSeekMs = -1L

    val testAudioPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun setMediaItems(
          mediaItems: MutableList<androidx.media3.common.MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          fakeIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) {
          fakeIndex = mediaItemIndex
        }

        override fun prepare() = Unit

        override fun pause() = Unit

        override fun getDuration(): Long = 120_000L

        override fun getCurrentPosition(): Long = 20_000L

        override fun getCurrentMediaItemIndex(): Int = fakeIndex

        override fun hasNextMediaItem(): Boolean = fakeIndex < 1

        override fun hasPreviousMediaItem(): Boolean = fakeIndex > 0

        override fun seekToNextMediaItem() {
          nextCalls++
          if (fakeIndex < 1) fakeIndex++
        }

        override fun seekToPreviousMediaItem() {
          prevCalls++
          if (fakeIndex > 0) fakeIndex--
        }

        override fun seekTo(positionMs: Long) {
          lastSeekMs = positionMs
        }
      }

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(
          androidx.compose.ui.platform.LocalContext provides hostActivity
        ) {
          SimpleMediaPlayerTheme(darkTheme = true) {
            PlayerScreen(
              playlist =
                listOf(
                  PlayableItem(
                    uri = Uri.parse("content://media/external/audio/media/501"),
                    displayName = "Track One.mp3",
                    mimeTypeOverride = "audio/mpeg",
                    isAudio = true,
                    artist = "Synth Lab",
                  ),
                  PlayableItem(
                    uri = Uri.parse("content://media/external/audio/media/502"),
                    displayName = "Track Two.mp3",
                    mimeTypeOverride = "audio/mpeg",
                    isAudio = true,
                    artist = "Synth Lab",
                  ),
                ),
              startIndex = 0,
              onBack = {},
              playerOverride = testAudioPlayer,
            )
          }
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule
        .onNode(hasAnyAncestor(hasTestTag("audio_liquid_glass_card")) and hasText("1 / 2"))
        .assertIsDisplayed()

      // 1) Dragging horizontally on the seekbar seeks playback and NEVER triggers a track swipe
      composeTestRule.onNodeWithTag("audio_seek_bar").performTouchInput {
        down(Offset(x = width * 0.25f, y = height * 0.5f))
        moveBy(Offset(x = width * 0.45f, y = 0f))
        up()
      }
      composeTestRule.waitForIdle()
      assertTrue(lastSeekMs > 0L)
      assertEquals(0, nextCalls)
      assertEquals(0, prevCalls)
      composeTestRule.onNodeWithTag("audio_swipe_hint").assertDoesNotExist()

      // 2) Horizontal left drag shows "Next" hint and switches to Track Two on release
      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput {
        down(Offset(x = width * 0.75f, y = height * 0.25f))
        moveBy(Offset(x = -width * 0.5f, y = 0f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("audio_swipe_hint").assertIsDisplayed()
      composeTestRule.onNodeWithText("Next").assertIsDisplayed()

      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()
      assertEquals(1, nextCalls)
      assertEquals(1, fakeIndex)
      composeTestRule
        .onNode(hasAnyAncestor(hasTestTag("audio_liquid_glass_card")) and hasText("2 / 2"))
        .assertIsDisplayed()

      // 3) Horizontal right drag shows "Previous" hint and switches back to Track One on release
      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput {
        down(Offset(x = width * 0.25f, y = height * 0.25f))
        moveBy(Offset(x = width * 0.5f, y = 0f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("audio_swipe_hint").assertIsDisplayed()
      composeTestRule.onNodeWithText("Previous").assertIsDisplayed()

      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()
      assertEquals(1, prevCalls)
      assertEquals(0, fakeIndex)
      composeTestRule
        .onNode(hasAnyAncestor(hasTestTag("audio_liquid_glass_card")) and hasText("1 / 2"))
        .assertIsDisplayed()

      // 4) Vertical upward drag anywhere on the audio screen (even left half) updates volume and shows glass volume pill
      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput {
        down(Offset(x = width * 0.2f, y = height * 0.7f))
        moveBy(Offset(x = 0f, y = -height * 0.28f))
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("vlc_volume_overlay").assertIsDisplayed()
      assertTrue(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) >= initialVol)

      composeTestRule.onNodeWithTag("player_audio_gesture_surface").performTouchInput { up() }
      composeTestRule.waitForIdle()
    } finally {
      underlyingPlayer.release()
      activityController.pause().stop().destroy()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 16 container sniff fallback retries once without mimeTypeOverride and shows error only if retry fails`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    val listeners = mutableListOf<Player.Listener>()
    val submittedMimeTypes = mutableListOf<String?>()
    var prepareCount = 0
    var playCount = 0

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

        override fun setMediaItems(
          mediaItems: MutableList<MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          submittedMimeTypes.add(mediaItems.getOrNull(startIndex)?.localConfiguration?.mimeType)
        }

        override fun replaceMediaItem(index: Int, mediaItem: MediaItem) {
          submittedMimeTypes.add(mediaItem.localConfiguration?.mimeType)
        }

        override fun getMediaItemCount(): Int = 1

        override fun getCurrentMediaItemIndex(): Int = 0

        override fun seekToDefaultPosition(mediaItemIndex: Int) = Unit

        override fun seekTo(mediaItemIndex: Int, positionMs: Long) = Unit

        override fun prepare() {
          prepareCount++
        }

        override fun play() {
          playCount++
        }

        override fun pause() = Unit
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          PlayerScreen(
            playlist =
              listOf(
                PlayableItem(
                  uri = Uri.parse("content://com.android.externalstorage.documents/document/701"),
                  displayName = "video_played_as_mp3.mp3",
                  mimeTypeOverride = "audio/mpeg",
                  isAudio = true,
                )
              ),
            startIndex = 0,
            onBack = {},
            playerOverride = testPlayer,
          )
        }
      }

      composeTestRule.waitForIdle()
      assertEquals(listOf("audio/mpeg"), submittedMimeTypes)
      val initialPrepares = prepareCount

      // First container error triggers automatic sniff retry without mimeTypeOverride (mimeType == null)
      composeTestRule.runOnUiThread {
        val error =
          PlaybackException(
            "Unsupported container",
            null,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
          )
        listeners.toList().forEach { it.onPlayerError(error) }
      }
      composeTestRule.waitForIdle()

      assertEquals(listOf("audio/mpeg", null), submittedMimeTypes)
      assertTrue(prepareCount > initialPrepares)
      assertTrue(playCount >= 1)
      composeTestRule.onNodeWithText("Playback Error").assertDoesNotExist()

      // If retry also fails, error overlay appears
      composeTestRule.runOnUiThread {
        val retryError =
          PlaybackException(
            "Still unsupported",
            null,
            PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
          )
        listeners.toList().forEach { it.onPlayerError(retryError) }
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Playback Error").performScrollTo().assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 16 audio mode updates delayed timeline duration resets on transition and recovers from idle on next`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val underlyingPlayer = ExoPlayer.Builder(context).build()
    val listeners = mutableListOf<Player.Listener>()
    var fakeIndex = 0
    var fakeDuration = C.TIME_UNSET
    var fakePosition = 0L
    var fakeState = Player.STATE_IDLE
    var prepareCount = 0

    val testAudioPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun addListener(listener: Player.Listener) {
          super.addListener(listener)
          listeners.add(listener)
        }

        override fun removeListener(listener: Player.Listener) {
          super.removeListener(listener)
          listeners.remove(listener)
        }

        override fun setMediaItems(
          mediaItems: MutableList<MediaItem>,
          startIndex: Int,
          startPositionMs: Long,
        ) {
          fakeIndex = startIndex
        }

        override fun seekToDefaultPosition(mediaItemIndex: Int) {
          fakeIndex = mediaItemIndex
        }

        override fun getMediaItemCount(): Int = 2

        override fun getCurrentMediaItemIndex(): Int = fakeIndex

        override fun hasNextMediaItem(): Boolean = fakeIndex < 1

        override fun seekToNextMediaItem() {
          if (fakeIndex < 1) fakeIndex++
        }

        override fun getPlaybackState(): Int = fakeState

        override fun getDuration(): Long = fakeDuration

        override fun getCurrentPosition(): Long = fakePosition

        override fun prepare() {
          prepareCount++
        }

        override fun pause() = Unit
      }

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          PlayerScreen(
            playlist =
              listOf(
                PlayableItem(
                  uri = Uri.parse("content://com.android.externalstorage.documents/document/801"),
                  displayName = "Clip A.mp3",
                  mimeTypeOverride = "audio/mpeg",
                  isAudio = true,
                ),
                PlayableItem(
                  uri = Uri.parse("content://com.android.externalstorage.documents/document/802"),
                  displayName = "Clip B.mp3",
                  mimeTypeOverride = "audio/mpeg",
                  isAudio = true,
                ),
              ),
            startIndex = 0,
            onBack = {},
            playerOverride = testAudioPlayer,
          )
        }
      }

      composeTestRule.waitForIdle()
      // Initially duration is TIME_UNSET -> shows 00:00
      assertEquals(2, composeTestRule.onAllNodesWithText("00:00").fetchSemanticsNodes().size)

      // Timeline resolves duration (2m15s) and position advances to 00:35 -> remaining -01:40
      composeTestRule.runOnUiThread {
        fakeState = Player.STATE_READY
        fakeDuration = 135_000L
        fakePosition = 35_000L
        listeners.toList().forEach {
          it.onTimelineChanged(Timeline.EMPTY, Player.TIMELINE_CHANGE_REASON_SOURCE_UPDATE)
        }
      }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("00:35").assertIsDisplayed()
      composeTestRule.onNodeWithText("-01:40").assertIsDisplayed()

      // Transition to next item when player was IDLE resets duration to 00:00 and re-calls prepare()
      val preparesBeforeNext = prepareCount
      composeTestRule.runOnUiThread {
        fakeState = Player.STATE_IDLE
        fakeDuration = C.TIME_UNSET
        fakePosition = 0L
      }
      composeTestRule.onNodeWithContentDescription("Next").performClick()
      composeTestRule.waitForIdle()
      assertTrue(prepareCount > preparesBeforeNext)
      composeTestRule.runOnUiThread {
        listeners.toList().forEach {
          it.onMediaItemTransition(null, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        }
      }
      composeTestRule.waitForIdle()
      assertEquals(2, composeTestRule.onAllNodesWithText("00:00").fetchSemanticsNodes().size)
    } finally {
      underlyingPlayer.release()
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 17 liquid glass playback mode button cycles modes persists and reapplies on reconnect`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val modeStore = SharedPrefsAudioPlaybackModeStore(context)
    modeStore.saveMode(AudioPlaybackMode.SERIES)

    val playerOne = ExoPlayer.Builder(context).build()
    val playerTwo = ExoPlayer.Builder(context).build()
    val wrappingPlayerOne =
      object : ForwardingPlayer(playerOne) {
        override fun prepare() = Unit

        override fun pause() = Unit
      }
    val wrappingPlayerTwo =
      object : ForwardingPlayer(playerTwo) {
        override fun prepare() = Unit

        override fun pause() = Unit
      }

    val playlist =
      listOf(
        PlayableItem(
          uri = Uri.parse("content://media/external/audio/media/901"),
          displayName = "Ocean Glass.mp3",
          mimeTypeOverride = "audio/mpeg",
          isAudio = true,
          artist = "Synth Lab",
        ),
        PlayableItem(
          uri = Uri.parse("content://media/external/audio/media/902"),
          displayName = "Aurora Pulse.mp3",
          mimeTypeOverride = "audio/mpeg",
          isAudio = true,
          artist = "Synth Lab",
        ),
      )

    var useSecondSession by mutableStateOf(false)

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          if (!useSecondSession) {
            PlayerScreen(
              playlist = playlist,
              startIndex = 0,
              onBack = {},
              playerOverride = wrappingPlayerOne,
              audioPlaybackModeStoreOverride = modeStore,
            )
          } else {
            PlayerScreen(
              playlist = playlist,
              startIndex = 0,
              onBack = {},
              playerOverride = wrappingPlayerTwo,
              audioPlaybackModeStoreOverride = modeStore,
            )
          }
        }
      }

      composeTestRule.waitForIdle()

      // Initial mode: Series
      composeTestRule.onNodeWithTag("audio_playback_mode_button").assertIsDisplayed()
      composeTestRule.onNodeWithText("Series").assertIsDisplayed()
      assertEquals(Player.REPEAT_MODE_OFF, playerOne.repeatMode)
      assertFalse(playerOne.shuffleModeEnabled)

      // Tap 1: Loop All
      composeTestRule.onNodeWithTag("audio_playback_mode_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Loop All").assertIsDisplayed()
      assertEquals(Player.REPEAT_MODE_ALL, playerOne.repeatMode)
      assertFalse(playerOne.shuffleModeEnabled)
      assertEquals(AudioPlaybackMode.LOOP_ALL, modeStore.loadMode())

      // Tap 2: Loop One
      composeTestRule.onNodeWithTag("audio_playback_mode_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Loop One").assertIsDisplayed()
      assertEquals(Player.REPEAT_MODE_ONE, playerOne.repeatMode)
      assertFalse(playerOne.shuffleModeEnabled)
      assertEquals(AudioPlaybackMode.LOOP_ONE, modeStore.loadMode())

      // Tap 3: Shuffle
      composeTestRule.onNodeWithTag("audio_playback_mode_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Shuffle").assertIsDisplayed()
      assertEquals(Player.REPEAT_MODE_ALL, playerOne.repeatMode)
      assertTrue(playerOne.shuffleModeEnabled)
      assertEquals(AudioPlaybackMode.SHUFFLE, modeStore.loadMode())

      // Re-open PlayerScreen with a fresh player -> restores Shuffle automatically
      composeTestRule.runOnUiThread { useSecondSession = true }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("Shuffle").assertIsDisplayed()
      assertEquals(Player.REPEAT_MODE_ALL, playerTwo.repeatMode)
      assertTrue(playerTwo.shuffleModeEnabled)
    } finally {
      playerOne.release()
      playerTwo.release()
      modeStore.saveMode(AudioPlaybackMode.SERIES)
    }
  }

  @androidx.annotation.OptIn(UnstableApi::class)
  @Test
  fun `stage 18 3-dot audio settings menu adjusts blur transparency playback mode persists and resets defaults`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val modeStore = SharedPrefsAudioPlaybackModeStore(context)
    val glassStore = SharedPrefsLiquidGlassSettingsStore(context)
    modeStore.saveMode(AudioPlaybackMode.SERIES)
    glassStore.resetDefaults()

    val underlyingPlayer = ExoPlayer.Builder(context).build()
    val testAudioPlayer =
      object : ForwardingPlayer(underlyingPlayer) {
        override fun prepare() = Unit

        override fun pause() = Unit
      }

    val audioPlaylist =
      listOf(
        PlayableItem(
          uri = Uri.parse("content://media/external/audio/media/951"),
          displayName = "Frosted Synth.mp3",
          mimeTypeOverride = "audio/mpeg",
          isAudio = true,
          artist = "Glass Lab",
        ),
        PlayableItem(
          uri = Uri.parse("content://media/external/audio/media/952"),
          displayName = "Clear Echo.flac",
          mimeTypeOverride = "audio/flac",
          isAudio = true,
          artist = "Glass Lab",
        ),
      )

    var remountSeed by mutableStateOf(0)

    try {
      composeTestRule.setContent {
        SimpleMediaPlayerTheme(darkTheme = true) {
          androidx.compose.runtime.key(remountSeed) {
            PlayerScreen(
              playlist = audioPlaylist,
              startIndex = 0,
              onBack = {},
              playerOverride = testAudioPlayer,
              audioPlaybackModeStoreOverride = modeStore,
              liquidGlassSettingsStoreOverride = glassStore,
            )
          }
        }
      }

      composeTestRule.waitForIdle()

      // 3-dot button visible in audio top bar; open "Audio & Glass Settings" sheet
      composeTestRule.onNodeWithTag("audio_more_options_button").assertIsDisplayed().performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("audio_glass_settings_sheet").assertIsDisplayed()
      composeTestRule.onNodeWithText("Audio & Glass Settings").assertIsDisplayed()
      composeTestRule.onNodeWithText("14%").assertIsDisplayed()
      composeTestRule.onNodeWithText("14 dp").assertIsDisplayed()

      // Adjust Glass Transparency slider -> live percentage updates & persists
      composeTestRule
        .onNodeWithTag("glass_transparency_slider")
        .performScrollTo()
        .performSemanticsAction(SemanticsActions.SetProgress) { it(0.40f) }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("40%").assertIsDisplayed()
      assertEquals(0.40f, glassStore.loadSettings().clampedTransparency, 0.01f)

      // Adjust Backdrop Blur / Frost slider -> live dp label updates & persists
      composeTestRule
        .onNodeWithTag("glass_blur_slider")
        .performScrollTo()
        .performSemanticsAction(SemanticsActions.SetProgress) { it(26f) }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("26 dp").assertIsDisplayed()
      assertEquals(26f, glassStore.loadSettings().clampedBlurDp, 0.1f)

      // Select Shuffle playback mode chip -> updates player, store, and card pill
      composeTestRule
        .onNodeWithTag("sheet_playback_mode_SHUFFLE")
        .performScrollTo()
        .performClick()
      composeTestRule.waitForIdle()
      assertEquals(AudioPlaybackMode.SHUFFLE, modeStore.loadMode())
      assertEquals(Player.REPEAT_MODE_ALL, underlyingPlayer.repeatMode)
      assertTrue(underlyingPlayer.shuffleModeEnabled)

      // Tap "Reset Glass Defaults" -> restores 14% and 14 dp
      composeTestRule
        .onNodeWithTag("reset_glass_defaults_button")
        .performScrollTo()
        .performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("14%").assertIsDisplayed()
      composeTestRule.onNodeWithText("14 dp").assertIsDisplayed()
      assertEquals(
        LiquidGlassSettings.DEFAULT_GLASS_TRANSPARENCY,
        glassStore.loadSettings().clampedTransparency,
        0.001f,
      )
      assertEquals(
        LiquidGlassSettings.DEFAULT_GLASS_BLUR_DP,
        glassStore.loadSettings().clampedBlurDp,
        0.001f,
      )

      // Re-save custom values and remount PlayerScreen -> verifies persisted glass settings reload automatically
      glassStore.saveSettings(LiquidGlassSettings(glassTransparency = 0.28f, glassBlurDp = 22f))
      composeTestRule.runOnUiThread { remountSeed += 1 }
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("audio_more_options_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("28%").assertIsDisplayed()
      composeTestRule.onNodeWithText("22 dp").assertIsDisplayed()
    } finally {
      underlyingPlayer.release()
      modeStore.saveMode(AudioPlaybackMode.SERIES)
      glassStore.resetDefaults()
    }
  }
}
