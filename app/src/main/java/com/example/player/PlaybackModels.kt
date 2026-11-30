package com.example.player

import android.net.Uri
import androidx.media3.common.MediaItem
import com.example.media.AudioItem
import com.example.media.VideoItem
import java.util.Locale

data class PlayableItem(
  val uri: Uri,
  val displayName: String,
  val mimeTypeOverride: String? = null,
  val isAudio: Boolean = false,
)

private val FORMAT_TO_MIME_MAP: Map<String, String> =
  mapOf(
    // Video formats
    "mkv" to "video/x-matroska",
    "mp4" to "video/mp4",
    "webm" to "video/webm",
    "avi" to "video/x-msvideo",
    "mov" to "video/quicktime",
    "3gp" to "video/3gpp",
    "ts" to "video/mp2t",
    // Audio formats
    "mp3" to "audio/mpeg",
    "m4a" to "audio/mp4",
    "aac" to "audio/aac",
    "wav" to "audio/wav",
    "flac" to "audio/flac",
    "ogg" to "audio/ogg",
  )

private val MIME_TO_FORMAT_MAP: Map<String, String> =
  FORMAT_TO_MIME_MAP.entries.associate { (ext, mime) -> mime to ext }

fun formatToMimeType(format: String): String? {
  val normalized = format.trim().trimStart('.').lowercase(Locale.US)
  if (normalized.isEmpty()) return null
  return FORMAT_TO_MIME_MAP[normalized]
}

fun inferFormatLabel(item: PlayableItem): String? {
  val dotIndex = item.displayName.lastIndexOf('.')
  if (dotIndex in 0 until item.displayName.lastIndex) {
    val ext = item.displayName.substring(dotIndex + 1).trim().lowercase(Locale.US)
    if (ext.isNotEmpty() && ext.none { it.isWhitespace() }) {
      return ext
    }
  }
  val mime = item.mimeTypeOverride?.trim()?.lowercase(Locale.US)
  if (!mime.isNullOrEmpty()) {
    return MIME_TO_FORMAT_MAP[mime]
  }
  return null
}

fun buildExoMediaItem(item: PlayableItem): MediaItem {
  val builder = MediaItem.Builder().setUri(item.uri)
  if (item.mimeTypeOverride != null) {
    builder.setMimeType(item.mimeTypeOverride)
  }
  return builder.build()
}

fun VideoItem.toPlayableItem(): PlayableItem =
  PlayableItem(
    uri = contentUri,
    displayName = title,
    mimeTypeOverride = mimeType.takeIf { it.isNotBlank() },
    isAudio = false,
  )

fun AudioItem.toPlayableItem(): PlayableItem =
  PlayableItem(
    uri = contentUri,
    displayName = title,
    mimeTypeOverride = mimeType.takeIf { it.isNotBlank() },
    isAudio = true,
  )

fun findPlayableStartIndex(
  playlist: List<PlayableItem>,
  targetUri: Uri,
  fallbackIndex: Int = 0,
): Int {
  if (playlist.isEmpty()) return 0
  if (targetUri != Uri.EMPTY) {
    val uriMatchIndex = playlist.indexOfFirst { it.uri == targetUri }
    if (uriMatchIndex >= 0) return uriMatchIndex
  }
  return fallbackIndex.coerceIn(0, playlist.lastIndex)
}
