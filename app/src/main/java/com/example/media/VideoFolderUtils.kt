package com.example.media

import java.util.Locale

object VideoFolderUtils {

  const val ROOT_FOLDER_ID: String = "__ROOT_VIDEO_FOLDER__"

  fun resolveFolderKey(video: VideoItem): String {
    val trimmedBucketId = video.bucketId.trim()
    if (trimmedBucketId.isNotEmpty()) {
      return trimmedBucketId
    }
    val normalizedPath = MusicFolderUtils.normalizeFolderPath(video.folderPath)
    return normalizedPath.ifEmpty { ROOT_FOLDER_ID }
  }

  fun resolveFolderName(
    video: VideoItem,
    rootLabel: String = "Device Storage",
  ): String {
    val trimmedBucketName = video.bucketDisplayName.trim()
    if (trimmedBucketName.isNotEmpty()) {
      return trimmedBucketName
    }
    return MusicFolderUtils.folderDisplayName(
      folderPath = video.folderPath,
      rootLabel = rootLabel,
    )
  }

  fun groupVideoFolders(
    videos: List<VideoItem>,
    rootLabel: String = "Device Storage",
  ): List<MediaFolder> {
    if (videos.isEmpty()) return emptyList()

    return videos
      .groupBy { resolveFolderKey(it) }
      .mapNotNull { (folderId, folderVideos) ->
        if (folderVideos.isEmpty()) {
          return@mapNotNull null
        }
        val firstVideo = folderVideos.first()
        val resolvedPath =
          folderVideos.firstNotNullOfOrNull {
            MusicFolderUtils.normalizeFolderPath(it.folderPath).takeIf(String::isNotEmpty)
          } ?: ""
        val resolvedName =
          folderVideos.firstNotNullOfOrNull {
            it.bucketDisplayName.trim().takeIf(String::isNotEmpty)
          } ?: MusicFolderUtils.folderDisplayName(resolvedPath, rootLabel = rootLabel)
        val totalDuration = folderVideos.sumOf { it.durationMs.coerceAtLeast(0L) }

        MediaFolder(
          id = folderId,
          name = resolvedName,
          path = resolvedPath,
          itemCount = folderVideos.size,
          totalDurationMs = totalDuration,
          previewUri = firstVideo.contentUri,
          previewVideoId = firstVideo.id,
        )
      }
      .sortedWith(
        compareBy<MediaFolder>(
          { it.name.lowercase(Locale.US) },
          { it.path.lowercase(Locale.US) },
          { it.id },
        )
      )
  }

  fun videosInFolder(
    videos: List<VideoItem>,
    folderId: String?,
  ): List<VideoItem> {
    if (folderId.isNullOrBlank() || videos.isEmpty()) return emptyList()
    return videos.filter { resolveFolderKey(it) == folderId }
  }
}
