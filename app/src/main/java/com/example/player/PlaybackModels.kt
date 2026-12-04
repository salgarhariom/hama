package com.example.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.media.AudioItem
import com.example.media.VideoItem
import java.util.Locale

private const val MEDIA_EXTRA_MIME_TYPE = "com.example.player.EXTRA_MIME_TYPE"
private const val MEDIA_EXTRA_DISPLAY_NAME = "com.example.player.EXTRA_DISPLAY_NAME"
private const val MEDIA_EXTRA_ARTIST = "com.example.player.EXTRA_ARTIST"

data class PlayableItem(
  val uri: Uri,
  val displayName: String,
  val mimeTypeOverride: String? = null,
  val isAudio: Boolean = false,
  val artist: String? = null,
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

fun formatAudioCardSubtitle(artist: String?, formatLabel: String?): String? {
  val cleanArtist = artist?.trim()?.takeIf { it.isNotEmpty() }
  val cleanFormat = formatLabel?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.US)
  return when {
    cleanArtist != null && cleanFormat != null -> "$cleanArtist · $cleanFormat"
    cleanArtist != null -> cleanArtist
    cleanFormat != null -> cleanFormat
    else -> null
  }
}

fun buildExoMediaItem(item: PlayableItem): MediaItem {
  val requestExtras =
    Bundle().apply {
      putString(MEDIA_EXTRA_DISPLAY_NAME, item.displayName)
      if (!item.mimeTypeOverride.isNullOrBlank()) {
        putString(MEDIA_EXTRA_MIME_TYPE, item.mimeTypeOverride)
      }
      if (!item.artist.isNullOrBlank()) {
        putString(MEDIA_EXTRA_ARTIST, item.artist)
      }
    }
  val metadataBuilder = MediaMetadata.Builder().setTitle(item.displayName)
  if (!item.artist.isNullOrBlank()) {
    metadataBuilder.setArtist(item.artist)
  }
  val builder =
    MediaItem.Builder()
      .setMediaId(item.uri.toString())
      .setUri(item.uri)
      .setMediaMetadata(metadataBuilder.build())
      .setRequestMetadata(
        MediaItem.RequestMetadata.Builder()
          .setMediaUri(item.uri)
          .setExtras(requestExtras)
          .build()
      )
  if (item.mimeTypeOverride != null) {
    builder.setMimeType(item.mimeTypeOverride)
  }
  return builder.build()
}

fun resolveMediaItemForPlayback(mediaItem: MediaItem): MediaItem {
  val extras = mediaItem.requestMetadata.extras
  val resolvedUri = mediaItem.localConfiguration?.uri ?: mediaItem.requestMetadata.mediaUri
  val resolvedMimeType =
    mediaItem.localConfiguration?.mimeType ?: extras?.getString(MEDIA_EXTRA_MIME_TYPE)
  val resolvedTitle =
    mediaItem.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
      ?: extras?.getString(MEDIA_EXTRA_DISPLAY_NAME)
  val resolvedArtist =
    mediaItem.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
      ?: extras?.getString(MEDIA_EXTRA_ARTIST)

  val builder = mediaItem.buildUpon()
  if (resolvedUri != null) {
    builder.setUri(resolvedUri)
  }
  if (!resolvedMimeType.isNullOrBlank()) {
    builder.setMimeType(resolvedMimeType)
  }
  if (!resolvedTitle.isNullOrBlank() || !resolvedArtist.isNullOrBlank()) {
    val metadataBuilder = mediaItem.mediaMetadata.buildUpon()
    if (!resolvedTitle.isNullOrBlank()) {
      metadataBuilder.setTitle(resolvedTitle)
    }
    if (!resolvedArtist.isNullOrBlank()) {
      metadataBuilder.setArtist(resolvedArtist)
    }
    builder.setMediaMetadata(metadataBuilder.build())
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
    artist = artist.takeIf { it.isNotBlank() },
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
