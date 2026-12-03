package com.example.media

import android.content.Context
import androidx.core.content.edit
import java.util.Locale

data class MusicFolderSummary(
  val folderPath: String,
  val displayName: String,
  val trackCount: Int,
  val isRecordingFolder: Boolean,
)

object MusicFolderUtils {

  val EXCLUDED_RECORDING_SEGMENTS: Set<String> =
    setOf(
      "call",
      "call recordings",
      "recordings",
      "voice recorder",
      "sound_recorder",
      "record",
    )

  val EXCLUDED_RECORDING_SUBPATHS: List<String> = listOf("miui/sound_recorder")

  fun normalizeFolderPath(rawPath: String?): String {
    if (rawPath.isNullOrBlank()) return ""
    return rawPath
      .replace('\\', '/')
      .split('/')
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .joinToString("/")
  }

  fun extractFolderPath(relativePath: String?, legacyDataPath: String?): String {
    val normalizedRelative = normalizeFolderPath(relativePath)
    if (normalizedRelative.isNotEmpty()) {
      return normalizedRelative
    }
    if (legacyDataPath.isNullOrBlank()) {
      return ""
    }

    val normalizedFile = legacyDataPath.replace('\\', '/').trim()
    val lastSlash = normalizedFile.lastIndexOf('/')
    if (lastSlash <= 0) {
      return ""
    }
    var parentDir = normalizedFile.substring(0, lastSlash)
    // Strip standard Android storage mount prefixes so legacy DATA paths match RELATIVE_PATH.
    parentDir =
      when {
        parentDir.startsWith("/storage/emulated/", ignoreCase = true) -> {
          val afterEmulated = parentDir.removePrefix("/storage/emulated/")
          val slashIdx = afterEmulated.indexOf('/')
          if (slashIdx >= 0) afterEmulated.substring(slashIdx + 1) else ""
        }
        parentDir.startsWith("/storage/", ignoreCase = true) -> {
          val afterStorage = parentDir.removePrefix("/storage/")
          val slashIdx = afterStorage.indexOf('/')
          if (slashIdx >= 0) afterStorage.substring(slashIdx + 1) else ""
        }
        parentDir.startsWith("/sdcard/", ignoreCase = true) ->
          parentDir.removePrefix("/sdcard/")
        parentDir.equals("/sdcard", ignoreCase = true) -> ""
        else -> parentDir
      }

    return normalizeFolderPath(parentDir)
  }

  fun folderDisplayName(
    folderPath: String,
    rootLabel: String = "Device Storage",
  ): String {
    val normalized = normalizeFolderPath(folderPath)
    if (normalized.isEmpty()) return rootLabel
    return normalized.substringAfterLast('/')
  }

  fun isRecordingFolder(folderPath: String?): Boolean {
    val normalized = normalizeFolderPath(folderPath).lowercase(Locale.US)
    if (normalized.isEmpty()) return false

    for (subpath in EXCLUDED_RECORDING_SUBPATHS) {
      if (normalized == subpath ||
        normalized.startsWith("$subpath/") ||
        normalized.endsWith("/$subpath") ||
        normalized.contains("/$subpath/")
      ) {
        return true
      }
    }

    val segments = normalized.split('/')
    return segments.any { segment -> segment in EXCLUDED_RECORDING_SEGMENTS }
  }

  fun filterMusicTracks(
    tracks: List<AudioItem>,
    selectedFolders: Set<String>,
  ): List<AudioItem> {
    if (tracks.isEmpty()) return emptyList()
    return if (selectedFolders.isEmpty()) {
      tracks.filterNot { isRecordingFolder(it.folderPath) }
    } else {
      val normalizedSelected = selectedFolders.map { normalizeFolderPath(it) }.toSet()
      tracks.filter { normalizeFolderPath(it.folderPath) in normalizedSelected }
    }
  }

  fun summarizeFolders(
    tracks: List<AudioItem>,
    includeRecordingFolders: Boolean,
    rootLabel: String = "Device Storage",
  ): List<MusicFolderSummary> {
    if (tracks.isEmpty()) return emptyList()

    return tracks
      .groupBy { normalizeFolderPath(it.folderPath) }
      .map { (path, folderTracks) ->
        MusicFolderSummary(
          folderPath = path,
          displayName = folderDisplayName(path, rootLabel = rootLabel),
          trackCount = folderTracks.size,
          isRecordingFolder = isRecordingFolder(path),
        )
      }
      .filter { summary -> includeRecordingFolders || !summary.isRecordingFolder }
      .sortedWith(
        compareBy<MusicFolderSummary>(
          { it.isRecordingFolder },
          { it.displayName.lowercase(Locale.US) },
          { it.folderPath.lowercase(Locale.US) },
        )
      )
  }

  const val ROOT_AUDIO_FOLDER_ID: String = "__ROOT_AUDIO_FOLDER__"

  fun resolveAudioFolderKey(track: AudioItem): String {
    val trimmedBucketId = track.bucketId.trim()
    if (trimmedBucketId.isNotEmpty()) {
      return trimmedBucketId
    }
    val normalizedPath = normalizeFolderPath(track.folderPath)
    return normalizedPath.ifEmpty { ROOT_AUDIO_FOLDER_ID }
  }

  fun groupAudioFolders(
    tracks: List<AudioItem>,
    rootLabel: String = "Device Storage",
  ): List<MediaFolder> {
    if (tracks.isEmpty()) return emptyList()

    return tracks
      .groupBy { resolveAudioFolderKey(it) }
      .mapNotNull { (folderId, folderTracks) ->
        if (folderTracks.isEmpty()) {
          return@mapNotNull null
        }
        val firstTrack = folderTracks.first()
        val resolvedPath =
          folderTracks.firstNotNullOfOrNull {
            normalizeFolderPath(it.folderPath).takeIf(String::isNotEmpty)
          } ?: ""
        val resolvedName =
          folderTracks.firstNotNullOfOrNull {
            it.bucketDisplayName.trim().takeIf(String::isNotEmpty)
          } ?: folderDisplayName(resolvedPath, rootLabel = rootLabel)
        val totalDuration = folderTracks.sumOf { it.durationMs.coerceAtLeast(0L) }

        MediaFolder(
          id = folderId,
          name = resolvedName,
          path = resolvedPath,
          itemCount = folderTracks.size,
          totalDurationMs = totalDuration,
          previewUri = firstTrack.contentUri,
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

  fun tracksInFolder(
    tracks: List<AudioItem>,
    folderId: String?,
  ): List<AudioItem> {
    if (folderId.isNullOrBlank() || tracks.isEmpty()) return emptyList()
    return tracks.filter { resolveAudioFolderKey(it) == folderId }
  }
}

interface MusicFolderPrefsStore {
  fun loadSelectedFolders(): Set<String>

  fun saveSelectedFolders(folders: Set<String>)

  fun loadShowRecordingFolders(): Boolean

  fun saveShowRecordingFolders(show: Boolean)
}

class SharedPrefsMusicFolderPrefsStore(
  context: Context,
) : MusicFolderPrefsStore {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun loadSelectedFolders(): Set<String> {
    val stored = prefs.getStringSet(KEY_SELECTED_FOLDERS, emptySet()).orEmpty()
    return stored.map { decodeFolderKey(it) }.toSet()
  }

  override fun saveSelectedFolders(folders: Set<String>) {
    val encoded = folders.map { encodeFolderKey(it) }.toHashSet()
    prefs.edit { putStringSet(KEY_SELECTED_FOLDERS, encoded) }
  }

  override fun loadShowRecordingFolders(): Boolean {
    return prefs.getBoolean(KEY_SHOW_RECORDING_FOLDERS, false)
  }

  override fun saveShowRecordingFolders(show: Boolean) {
    prefs.edit { putBoolean(KEY_SHOW_RECORDING_FOLDERS, show) }
  }

  private fun encodeFolderKey(path: String): String {
    val normalized = MusicFolderUtils.normalizeFolderPath(path)
    return normalized.ifEmpty { ROOT_FOLDER_SENTINEL }
  }

  private fun decodeFolderKey(raw: String): String {
    return if (raw == ROOT_FOLDER_SENTINEL) "" else MusicFolderUtils.normalizeFolderPath(raw)
  }

  companion object {
    private const val PREFS_NAME = "music_folder_filter_prefs"
    private const val KEY_SELECTED_FOLDERS = "selected_music_folders"
    private const val KEY_SHOW_RECORDING_FOLDERS = "show_recording_folders"
    private const val ROOT_FOLDER_SENTINEL = "__ROOT_STORAGE__"
  }
}
