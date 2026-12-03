package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.AudioItem
import com.example.media.MediaFolder
import com.example.media.MediaFormatting
import com.example.media.MusicFolderUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicListScreen(
  tracks: List<AudioItem>,
  isLoading: Boolean,
  isRefreshing: Boolean,
  errorMessage: String?,
  onRefresh: () -> Unit,
  onTrackClick: (AudioItem) -> Unit,
  modifier: Modifier = Modifier,
  audioFolders: List<MediaFolder> = emptyList(),
  selectedFolder: MediaFolder? = null,
  onFolderClick: (MediaFolder) -> Unit = {},
  selectedFoldersCount: Int = 0,
  hasAnyAudioOnDevice: Boolean = tracks.isNotEmpty(),
  onOpenFolderFilter: () -> Unit = {},
  onClearFolderFilter: () -> Unit = {},
) {
  val effectiveFolders =
    if (audioFolders.isNotEmpty() || tracks.isEmpty()) {
      audioFolders
    } else {
      MusicFolderUtils.groupAudioFolders(
        tracks = tracks,
        rootLabel = stringResource(R.string.music_folders_root_label),
      )
    }

  val folderTracks =
    if (selectedFolder != null) {
      MusicFolderUtils.tracksInFolder(tracks, selectedFolder.id)
    } else {
      emptyList()
    }
  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    when {
      isLoading && tracks.isEmpty() -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = stringResource(R.string.music_loading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      errorMessage != null && tracks.isEmpty() -> {
        MusicStatusCard(
          title = stringResource(R.string.music_error_title),
          subtitle = errorMessage,
          actionLabel = stringResource(R.string.action_retry),
          actionIcon = Icons.Rounded.Refresh,
          onAction = onRefresh,
        )
      }

      tracks.isEmpty() && (hasAnyAudioOnDevice || selectedFoldersCount > 0) -> {
        MusicStatusCard(
          title = stringResource(R.string.music_filtered_empty_title),
          subtitle = stringResource(R.string.music_filtered_empty_subtitle),
          actionLabel = stringResource(R.string.music_choose_folders_chip),
          actionIcon = Icons.Rounded.FolderOpen,
          onAction = onOpenFolderFilter,
          secondaryActionLabel =
            if (selectedFoldersCount > 0) stringResource(R.string.music_folders_show_all) else null,
          onSecondaryAction = if (selectedFoldersCount > 0) onClearFolderFilter else null,
        )
      }

      tracks.isEmpty() || (selectedFolder == null && effectiveFolders.isEmpty()) -> {
        MusicStatusCard(
          title = stringResource(R.string.music_empty_title),
          subtitle = stringResource(R.string.music_empty_subtitle),
          actionLabel = stringResource(R.string.action_refresh),
          actionIcon = Icons.Rounded.Refresh,
          onAction = onRefresh,
        )
      }

      selectedFolder == null -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "music_folder_filter_bar") {
            MusicFolderFilterRow(
              selectedFoldersCount = selectedFoldersCount,
              onOpenFolderFilter = onOpenFolderFilter,
              onClearFolderFilter = onClearFolderFilter,
            )
          }

          items(items = effectiveFolders, key = { it.id }) { folder ->
            AudioFolderCard(
              folder = folder,
              onClick = { onFolderClick(folder) },
            )
          }
        }
      }

      else -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = folderTracks, key = { it.id }) { track ->
            MusicTrackRow(
              track = track,
              onClick = { onTrackClick(track) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AudioFolderCard(
  folder: MediaFolder,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(50.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.LibraryMusic,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(25.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = folder.name,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(2.dp))

        val countText =
          pluralStringResource(R.plurals.music_folder_song_count, folder.itemCount, folder.itemCount)
        val metaText =
          if (folder.totalDurationMs > 0L) {
            "$countText · ${MediaFormatting.formatDuration(folder.totalDurationMs)}"
          } else {
            countText
          }
        Text(
          text = metaText,
          style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        if (folder.path.isNotBlank() && !folder.path.equals(folder.name, ignoreCase = true)) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = folder.path,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MusicFolderFilterRow(
  selectedFoldersCount: Int,
  onOpenFolderFilter: () -> Unit,
  onClearFolderFilter: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    FilterChip(
      selected = selectedFoldersCount > 0,
      onClick = onOpenFolderFilter,
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Folder,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      },
      label = {
        Text(
          text =
            if (selectedFoldersCount > 0) {
              stringResource(R.string.music_folders_active_count, selectedFoldersCount)
            } else {
              stringResource(R.string.music_choose_folders_chip)
            }
        )
      },
    )

    if (selectedFoldersCount > 0) {
      TextButton(onClick = onClearFolderFilter) {
        Text(text = stringResource(R.string.music_folders_show_all))
      }
    }
  }
}

@Composable
private fun MusicTrackRow(
  track: AudioItem,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        modifier = Modifier.size(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
      ) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = track.artist,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = MediaFormatting.formatDuration(track.durationMs),
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun MusicStatusCard(
  title: String,
  subtitle: String,
  actionLabel: String,
  actionIcon: ImageVector,
  onAction: () -> Unit,
  secondaryActionLabel: String? = null,
  onSecondaryAction: (() -> Unit)? = null,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    Box(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .heightIn(min = viewportHeight)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            modifier = Modifier.size(68.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Outlined.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(22.dp))

          FilledTonalButton(
            onClick = onAction,
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(
              imageVector = actionIcon,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = actionLabel)
          }

          if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onSecondaryAction) {
              Text(text = secondaryActionLabel)
            }
          }
        }
      }
    }
  }
}
