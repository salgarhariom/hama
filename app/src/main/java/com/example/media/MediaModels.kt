package com.example.media

import android.net.Uri
import java.util.Locale

data class VideoItem(
  val id: Long,
  val contentUri: Uri,
  val title: String,
  val durationMs: Long,
  val sizeBytes: Long = 0L,
  val dateModifiedSeconds: Long = 0L,
  val mimeType: String = "",
  val bucketId: String = "",
  val bucketDisplayName: String = "",
  val folderPath: String = "",
  val fileName: String = "",
)

data class MediaFolder(
  val id: String,
  val name: String,
  val path: String,
  val itemCount: Int,
  val totalDurationMs: Long,
  val previewUri: Uri?,
  val previewVideoId: Long? = null,
)

data class AudioItem(
  val id: Long,
  val contentUri: Uri,
  val title: String,
  val artist: String,
  val album: String = "",
  val durationMs: Long,
  val sizeBytes: Long = 0L,
  val dateModifiedSeconds: Long = 0L,
  val mimeType: String = "",
  val bucketId: String = "",
  val bucketDisplayName: String = "",
  val folderPath: String = "",
  val fileName: String = "",
)

object MediaFormatting {

  val SUPPORTED_VIDEO_EXTENSIONS =
    setOf("mp4", "mkv", "webm", "avi", "mov", "3gp", "ts", "m4v", "flv", "wmv")

  val SUPPORTED_AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg")

  val SUPPORTED_AUDIO_MIME_TYPES =
    setOf(
      "audio/mpeg",
      "audio/mp3",
      "audio/mp4",
      "audio/m4a",
      "audio/x-m4a",
      "audio/aac",
      "audio/aac-adts",
      "audio/wav",
      "audio/x-wav",
      "audio/vnd.wave",
      "audio/wave",
      "audio/flac",
      "audio/x-flac",
      "audio/ogg",
      "application/ogg",
      "audio/vorbis",
    )

  fun formatDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "00:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
      String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
      String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
  }

  fun isSupportedMusicTrack(mimeType: String?, displayName: String?): Boolean {
    val normalizedMime = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
    if (normalizedMime in SUPPORTED_AUDIO_MIME_TYPES) {
      return true
    }
    val extension =
      displayName?.trim()?.substringAfterLast('.', missingDelimiterValue = "")
        ?.lowercase(Locale.US)
        .orEmpty()
    return extension in SUPPORTED_AUDIO_EXTENSIONS
  }

  fun stripExtension(fileName: String?): String {
    if (fileName.isNullOrBlank()) return ""
    val dotIndex = fileName.lastIndexOf('.')
    return if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
  }
}
