package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.media.AudioItem
import com.example.media.VideoItem
import com.example.other.OtherTabSessionState
import com.example.permissions.MediaPermissionStatus
import com.example.ui.MediaLibraryUiState
import com.example.ui.SimpleMediaPlayerApp
import com.example.ui.SimpleMediaPlayerContent
import com.example.ui.navigation.MediaTab
import com.example.ui.theme.SimpleMediaPlayerTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SimpleMediaPlayerTheme {
        SimpleMediaPlayerApp()
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
fun SimpleMediaPlayerVideosPreview() {
  SimpleMediaPlayerTheme(darkTheme = true) {
    SimpleMediaPlayerContent(
      selectedTab = MediaTab.VIDEOS,
      onSelectTab = {},
      permissionStatus =
        MediaPermissionStatus(
          hasVideoPermission = true,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        ),
      uiState =
        MediaLibraryUiState(
          videos =
            listOf(
              VideoItem(
                id = 1L,
                contentUri = Uri.EMPTY,
                title = "Sunset Drone Reel 4K",
                durationMs = 252_000L,
              ),
              VideoItem(
                id = 2L,
                contentUri = Uri.EMPTY,
                title = "Mountain Trail Walk",
                durationMs = 745_000L,
              ),
            ),
          hasLoadedVideos = true,
        ),
      isPermanentlyDenied = false,
      otherTabState = OtherTabSessionState(),
      onRequestPermissions = {},
      onOpenSettings = {},
      onRefreshVideos = {},
      onRefreshMusic = {},
      onRefreshOther = {},
      onSelectOtherFolder = {},
      onOtherFormatChange = {},
      onOtherFileClick = {},
      onVideoClick = {},
      onTrackClick = {},
    )
  }
}

@Preview(showBackground = true)
@Composable
fun SimpleMediaPlayerMusicPreview() {
  SimpleMediaPlayerTheme(darkTheme = true) {
    SimpleMediaPlayerContent(
      selectedTab = MediaTab.MUSIC,
      onSelectTab = {},
      permissionStatus =
        MediaPermissionStatus(
          hasVideoPermission = true,
          hasAudioPermission = true,
          isPartialVideoOnly = false,
          isAndroid13Plus = true,
        ),
      uiState =
        MediaLibraryUiState(
          music =
            listOf(
              AudioItem(
                id = 10L,
                contentUri = Uri.EMPTY,
                title = "Midnight Skyline",
                artist = "Glass Harbor",
                durationMs = 225_000L,
              ),
            ),
          hasLoadedMusic = true,
        ),
      isPermanentlyDenied = false,
      otherTabState = OtherTabSessionState(),
      onRequestPermissions = {},
      onOpenSettings = {},
      onRefreshVideos = {},
      onRefreshMusic = {},
      onRefreshOther = {},
      onSelectOtherFolder = {},
      onOtherFormatChange = {},
      onOtherFileClick = {},
      onVideoClick = {},
      onTrackClick = {},
    )
  }
}
