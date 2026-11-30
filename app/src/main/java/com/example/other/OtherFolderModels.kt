package com.example.other

import android.net.Uri
import com.example.player.PlayableItem
import com.example.player.formatToMimeType
import java.util.Locale

data class ExtensionlessFileItem(
  val uri: Uri,
  val originalName: String,
  val sizeBytes: Long,
)

data class OtherFolderScanResult(
  val folderName: String,
  val files: List<ExtensionlessFileItem>,
)

data class OtherTabSessionState(
  val selectedTreeUri: Uri? = null,
  val folderName: String = "",
  val enteredFormat: String = "",
  val files: List<ExtensionlessFileItem> = emptyList(),
  val isScanning: Boolean = false,
  val scanError: String? = null,
  val formatRequiredError: Boolean = false,
)

object OtherFolderUtils {

  val QUICK_FORMAT_CHIPS = listOf("mkv", "mp4", "avi", "mp3")

  fun isExtensionlessFileName(name: String?): Boolean {
    val trimmed = name?.trim().orEmpty()
    if (trimmed.isEmpty()) return false
    if (trimmed.startsWith('.')) return false
    return !trimmed.contains('.')
  }

  fun sanitizeFormatInput(raw: String): String =
    raw.filterNot { it.isWhitespace() }.trimStart('.')

  fun normalizeFormat(raw: String): String =
    sanitizeFormatInput(raw).lowercase(Locale.US)

  fun virtualDisplayName(originalName: String, format: String): String {
    val normalizedFormat = normalizeFormat(format)
    return if (normalizedFormat.isEmpty()) {
      originalName
    } else {
      "$originalName.$normalizedFormat"
    }
  }

  fun isAudioFormat(format: String): Boolean {
    val mime = formatToMimeType(format) ?: return false
    return mime.startsWith("audio/")
  }

  fun buildVirtualPlaylist(
    files: List<ExtensionlessFileItem>,
    format: String,
  ): List<PlayableItem>? {
    val normalizedFormat = normalizeFormat(format)
    val mimeType = formatToMimeType(normalizedFormat) ?: return null
    val isAudio = mimeType.startsWith("audio/")
    return files.map { file ->
      PlayableItem(
        uri = file.uri,
        displayName = virtualDisplayName(file.originalName, normalizedFormat),
        mimeTypeOverride = mimeType,
        isAudio = isAudio,
      )
    }
  }

  fun formatFileSize(sizeBytes: Long): String {
    if (sizeBytes < 0L) return "0 B"
    if (sizeBytes < 1024L) return "$sizeBytes B"
    val kb = sizeBytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
  }
}
