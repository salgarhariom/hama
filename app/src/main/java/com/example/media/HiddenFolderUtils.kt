package com.example.media

import android.net.Uri
import java.io.File
import java.util.Locale

fun isHiddenPath(folderName: String, relativePath: String?): Boolean {
  if (folderName.trim().startsWith(".")) {
    return true
  }
  val normalizedRelative = relativePath?.replace('\\', '/')?.trim().orEmpty()
  if (normalizedRelative.isEmpty()) return false
  return normalizedRelative
    .split('/')
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .any { segment -> segment.startsWith(".") }
}

object HiddenFolderUtils {

  private const val MAX_SCAN_DEPTH = 8

  fun isHiddenPath(folderName: String, relativePath: String?): Boolean =
    com.example.media.isHiddenPath(folderName = folderName, relativePath = relativePath)

  fun isHiddenFileName(name: String?): Boolean {
    return name?.trim()?.startsWith(".") == true
  }

  fun isHiddenVideo(video: VideoItem): Boolean {
    return isHiddenPath(video.bucketDisplayName, video.folderPath) ||
      isHiddenFileName(video.title) ||
      isHiddenFileName(video.fileName)
  }

  fun isHiddenAudio(track: AudioItem): Boolean {
    return isHiddenPath(track.bucketDisplayName, track.folderPath) ||
      isHiddenFileName(track.title) ||
      isHiddenFileName(track.fileName)
  }

  fun filterVisibleVideos(
    videos: List<VideoItem>,
    showHiddenFolders: Boolean,
  ): List<VideoItem> {
    if (showHiddenFolders || videos.isEmpty()) return videos
    return videos.filterNot { isHiddenVideo(it) }
  }

  fun filterVisibleAudio(
    tracks: List<AudioItem>,
    showHiddenFolders: Boolean,
  ): List<AudioItem> {
    if (showHiddenFolders || tracks.isEmpty()) return tracks
    return tracks.filterNot { isHiddenAudio(it) }
  }

  fun scanHiddenVideos(
    rootDir: File,
    existingVideos: List<VideoItem>,
  ): List<VideoItem> {
    if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()

    val existingRelativeFileKeys =
      existingVideos.mapNotNullTo(HashSet()) { existing ->
        buildRelativeFileKey(existing.folderPath, existing.fileName.ifEmpty { existing.title })
      }
    val existingUris = existingVideos.mapTo(HashSet()) { it.contentUri.toString() }

    val discovered = mutableListOf<VideoItem>()
    collectHiddenFiles(
      rootDir = rootDir,
      currentDir = rootDir,
      insideHiddenDir = false,
      depth = 0,
      allowedExtensions = MediaFormatting.SUPPORTED_VIDEO_EXTENSIONS,
    ) { file, relativeFolder ->
      val fileKey = buildRelativeFileKey(relativeFolder, file.name)
      val fileUri = Uri.fromFile(file)
      if ((fileKey != null && fileKey in existingRelativeFileKeys) ||
        fileUri.toString() in existingUris
      ) {
        return@collectHiddenFiles
      }
      if (fileKey != null) {
        existingRelativeFileKeys.add(fileKey)
      }

      val folderName = file.parentFile?.name.orEmpty().ifEmpty { relativeFolder }
      val ext = file.extension.lowercase(Locale.US)
      val syntheticId = syntheticIdForPath(file.absolutePath)
      discovered.add(
        VideoItem(
          id = syntheticId,
          contentUri = fileUri,
          title = MediaFormatting.stripExtension(file.name).ifEmpty { file.name },
          durationMs = 0L,
          sizeBytes = file.length().coerceAtLeast(0L),
          dateModifiedSeconds = file.lastModified() / 1000L,
          mimeType = videoMimeTypeForExtension(ext),
          bucketId = relativeFolder,
          bucketDisplayName = folderName,
          folderPath = relativeFolder,
          fileName = file.name,
        )
      )
    }

    return discovered
  }

  fun scanHiddenAudio(
    rootDir: File,
    existingTracks: List<AudioItem>,
    unknownArtistLabel: String = "Unknown artist",
  ): List<AudioItem> {
    if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()

    val existingRelativeFileKeys =
      existingTracks.mapNotNullTo(HashSet()) { existing ->
        buildRelativeFileKey(existing.folderPath, existing.fileName.ifEmpty { existing.title })
      }
    val existingUris = existingTracks.mapTo(HashSet()) { it.contentUri.toString() }

    val discovered = mutableListOf<AudioItem>()
    collectHiddenFiles(
      rootDir = rootDir,
      currentDir = rootDir,
      insideHiddenDir = false,
      depth = 0,
      allowedExtensions = MediaFormatting.SUPPORTED_AUDIO_EXTENSIONS,
    ) { file, relativeFolder ->
      val fileKey = buildRelativeFileKey(relativeFolder, file.name)
      val fileUri = Uri.fromFile(file)
      if ((fileKey != null && fileKey in existingRelativeFileKeys) ||
        fileUri.toString() in existingUris
      ) {
        return@collectHiddenFiles
      }
      if (fileKey != null) {
        existingRelativeFileKeys.add(fileKey)
      }

      val folderName = file.parentFile?.name.orEmpty().ifEmpty { relativeFolder }
      val ext = file.extension.lowercase(Locale.US)
      val syntheticId = syntheticIdForPath(file.absolutePath)
      discovered.add(
        AudioItem(
          id = syntheticId,
          contentUri = fileUri,
          title = MediaFormatting.stripExtension(file.name).ifEmpty { file.name },
          artist = unknownArtistLabel,
          album = "",
          durationMs = 0L,
          sizeBytes = file.length().coerceAtLeast(0L),
          dateModifiedSeconds = file.lastModified() / 1000L,
          mimeType = audioMimeTypeForExtension(ext),
          bucketId = relativeFolder,
          bucketDisplayName = folderName,
          folderPath = relativeFolder,
          fileName = file.name,
        )
      )
    }

    return discovered
  }

  private fun collectHiddenFiles(
    rootDir: File,
    currentDir: File,
    insideHiddenDir: Boolean,
    depth: Int,
    allowedExtensions: Set<String>,
    onFileFound: (file: File, relativeFolder: String) -> Unit,
  ) {
    if (depth > MAX_SCAN_DEPTH) return
    val children = currentDir.listFiles() ?: return

    for (child in children) {
      if (child.isDirectory) {
        val dirName = child.name
        // Skip Android/data and Android/obb protected trees to avoid slow/blocked OS traversal.
        if (depth == 0 && dirName.equals("Android", ignoreCase = true)) {
          continue
        }
        val isDotDir = dirName.startsWith(".")
        if (dirName == "." || dirName == "..") continue
        collectHiddenFiles(
          rootDir = rootDir,
          currentDir = child,
          insideHiddenDir = insideHiddenDir || isDotDir,
          depth = depth + 1,
          allowedExtensions = allowedExtensions,
          onFileFound = onFileFound,
        )
      } else if (insideHiddenDir && child.isFile) {
        val ext = child.extension.lowercase(Locale.US)
        if (ext in allowedExtensions) {
          val parentRelative =
            runCatching {
              val parentFile = child.parentFile ?: rootDir
              val rawRel = parentFile.relativeTo(rootDir).invariantSeparatorsPath
              MusicFolderUtils.normalizeFolderPath(rawRel)
            }.getOrDefault("")
          onFileFound(child, parentRelative)
        }
      }
    }
  }

  private fun buildRelativeFileKey(folderPath: String, fileName: String): String? {
    val normalizedFile = fileName.trim().lowercase(Locale.US)
    if (normalizedFile.isEmpty()) return null
    val normalizedFolder = MusicFolderUtils.normalizeFolderPath(folderPath).lowercase(Locale.US)
    return "$normalizedFolder/$normalizedFile"
  }

  private fun syntheticIdForPath(path: String): Long {
    // Use stable negative IDs so LazyColumn / LazyVerticalGrid keys never collide with positive MediaStore IDs.
    val hash = (path.hashCode().toLong() and 0x7FFFFFFFL) + 1_000_000L
    return -hash
  }

  private fun videoMimeTypeForExtension(ext: String): String =
    when (ext) {
      "mp4", "m4v" -> "video/mp4"
      "mkv" -> "video/x-matroska"
      "webm" -> "video/webm"
      "avi" -> "video/x-msvideo"
      "mov" -> "video/quicktime"
      "3gp" -> "video/3gpp"
      "ts" -> "video/mp2t"
      "flv" -> "video/x-flv"
      "wmv" -> "video/x-ms-wmv"
      else -> "video/*"
    }

  private fun audioMimeTypeForExtension(ext: String): String =
    when (ext) {
      "mp3" -> "audio/mpeg"
      "m4a" -> "audio/mp4"
      "aac" -> "audio/aac"
      "wav" -> "audio/x-wav"
      "flac" -> "audio/flac"
      "ogg" -> "audio/ogg"
      else -> "audio/*"
    }
}
