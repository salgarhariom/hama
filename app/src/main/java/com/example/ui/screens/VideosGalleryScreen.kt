package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.MediaFolder
import com.example.media.MediaFormatting
import com.example.media.VideoFolderUtils
import com.example.media.VideoItem
import com.example.media.VideoThumbnailLoader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosGalleryScreen(
  videos: List<VideoItem>,
  isLoading: Boolean,
  isRefreshing: Boolean,
  errorMessage: String?,
  isPartialVideoAccess: Boolean,
  onRefresh: () -> Unit,
  onManageSelectedMedia: () -> Unit,
  onVideoClick: (VideoItem) -> Unit,
  modifier: Modifier = Modifier,
  videoFolders: List<MediaFolder> = emptyList(),
  selectedFolder: MediaFolder? = null,
  onFolderClick: (MediaFolder) -> Unit = {},
) {
  val effectiveFolders =
    if (videoFolders.isNotEmpty() || videos.isEmpty()) {
      videoFolders
    } else {
      VideoFolderUtils.groupVideoFolders(
        videos = videos,
        rootLabel = stringResource(R.string.music_folders_root_label),
      )
    }

  val folderVideos =
    if (selectedFolder != null) {
      VideoFolderUtils.videosInFolder(videos, selectedFolder.id)
    } else {
      emptyList()
    }

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier.fillMaxSize(),
  ) {
    when {
      isLoading && videos.isEmpty() -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = stringResource(R.string.videos_loading),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      errorMessage != null && videos.isEmpty() -> {
        GalleryStatusCard(
          title = stringResource(R.string.videos_error_title),
          subtitle = errorMessage,
          actionLabel = stringResource(R.string.action_retry),
          onAction = onRefresh,
        )
      }

      videos.isEmpty() || (selectedFolder == null && effectiveFolders.isEmpty()) -> {
        GalleryStatusCard(
          title = stringResource(R.string.videos_empty_title),
          subtitle = stringResource(R.string.videos_empty_subtitle),
          actionLabel = stringResource(R.string.action_refresh),
          onAction = onRefresh,
          secondaryActionLabel =
            if (isPartialVideoAccess) stringResource(R.string.action_manage_selection) else null,
          onSecondaryAction = if (isPartialVideoAccess) onManageSelectedMedia else null,
        )
      }

      selectedFolder == null -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (isPartialVideoAccess) {
            item(key = "partial_access_banner") {
              PartialVideoAccessBanner(onManageSelectedMedia = onManageSelectedMedia)
            }
          }

          items(items = effectiveFolders, key = { it.id }) { folder ->
            VideoFolderCard(
              folder = folder,
              onClick = { onFolderClick(folder) },
            )
          }
        }
      }

      else -> {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (isPartialVideoAccess) {
            item(span = { GridItemSpan(2) }) {
              PartialVideoAccessBanner(onManageSelectedMedia = onManageSelectedMedia)
            }
          }

          items(items = folderVideos, key = { it.id }) { video ->
            VideoGridCard(
              video = video,
              onClick = { onVideoClick(video) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VideoFolderCard(
  folder: MediaFolder,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val isInspectionMode = LocalInspectionMode.current
  val previewVideoId = folder.previewVideoId
  val previewUri = folder.previewUri

  val thumbnail by
    produceState<ImageBitmap?>(
      initialValue = previewVideoId?.let { VideoThumbnailLoader.getCached(it) },
      key1 = previewVideoId,
      key2 = previewUri,
    ) {
      if (!isInspectionMode && value == null && previewVideoId != null && previewUri != null) {
        value =
          VideoThumbnailLoader.loadThumbnail(
            contentResolver = context.contentResolver,
            videoId = previewVideoId,
            contentUri = previewUri,
          )
      }
    }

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
      Box(
        modifier =
          Modifier.width(68.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (thumbnail != null) MaterialTheme.colorScheme.surfaceContainerHigh
              else MaterialTheme.colorScheme.secondaryContainer
            ),
        contentAlignment = Alignment.Center,
      ) {
        if (thumbnail != null) {
          Image(
            bitmap = thumbnail!!,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Surface(
            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
            shape = RoundedCornerShape(6.dp),
            color = Color.Black.copy(alpha = 0.72f),
          ) {
            Icon(
              imageVector = Icons.Rounded.Folder,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.padding(3.dp).size(13.dp),
            )
          }
        } else {
          Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(28.dp),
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
          pluralStringResource(R.plurals.video_folder_count, folder.itemCount, folder.itemCount)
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
private fun VideoGridCard(
  video: VideoItem,
  onClick: () -> Unit,
) {
  val context = LocalContext.current
  val isInspectionMode = LocalInspectionMode.current

  val thumbnail by
    produceState<ImageBitmap?>(
      initialValue = VideoThumbnailLoader.getCached(video.id),
      key1 = video.id,
      key2 = video.contentUri,
    ) {
      if (!isInspectionMode && value == null) {
        value =
          VideoThumbnailLoader.loadThumbnail(
            contentResolver = context.contentResolver,
            videoId = video.id,
            contentUri = video.contentUri,
          )
      }
    }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
      ) {
        if (thumbnail != null) {
          Image(
            bitmap = thumbnail!!,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.PlayCircleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(34.dp),
          )
        }

        Surface(
          modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
          shape = RoundedCornerShape(8.dp),
          color = Color.Black.copy(alpha = 0.76f),
        ) {
          Text(
            text = MediaFormatting.formatDuration(video.durationMs),
            style =
              MaterialTheme.typography.labelSmall.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold,
              ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = video.title,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurface,
        minLines = 2,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      )
    }
  }
}

@Composable
private fun PartialVideoAccessBanner(onManageSelectedMedia: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stringResource(R.string.placeholder_partial_video),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f).padding(end = 8.dp),
      )
      TextButton(onClick = onManageSelectedMedia) {
        Text(text = stringResource(R.string.action_manage_selection))
      }
    }
  }
}

@Composable
private fun GalleryStatusCard(
  title: String,
  subtitle: String,
  actionLabel: String,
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
                imageVector = Icons.Outlined.VideoLibrary,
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
              imageVector = Icons.Rounded.Refresh,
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
