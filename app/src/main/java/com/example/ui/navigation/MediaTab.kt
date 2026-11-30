package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class MediaTab(
  val route: String,
  @get:StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  VIDEOS(
    route = "videos",
    labelRes = R.string.tab_videos,
    selectedIcon = Icons.Rounded.VideoLibrary,
    unselectedIcon = Icons.Outlined.VideoLibrary,
  ),
  MUSIC(
    route = "music",
    labelRes = R.string.tab_music,
    selectedIcon = Icons.Rounded.LibraryMusic,
    unselectedIcon = Icons.Outlined.LibraryMusic,
  ),
  OTHER(
    route = "other",
    labelRes = R.string.tab_other,
    selectedIcon = Icons.Rounded.Folder,
    unselectedIcon = Icons.Outlined.Folder,
  ),
}
