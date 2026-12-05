package com.example.player

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.example.R
import com.example.media.AudioItem
import com.example.media.VideoItem
import java.util.Locale
import kotlin.math.roundToInt

private const val MEDIA_EXTRA_MIME_TYPE = "com.example.player.EXTRA_MIME_TYPE"
private const val MEDIA_EXTRA_DISPLAY_NAME = "com.example.player.EXTRA_DISPLAY_NAME"
private const val MEDIA_EXTRA_ARTIST = "com.example.player.EXTRA_ARTIST"
const val MEDIA_METADATA_EXTRA_MIME_TYPE = "mime_type"
const val DEFAULT_MEDIA_ARTIST = "Hama Player"

enum class AudioPlaybackMode(
  val repeatMode: Int,
  val shuffleModeEnabled: Boolean,
  @get:StringRes val labelRes: Int,
) {
  SERIES(
    repeatMode = Player.REPEAT_MODE_OFF,
    shuffleModeEnabled = false,
    labelRes = R.string.player_mode_series,
  ),
  LOOP_ALL(
    repeatMode = Player.REPEAT_MODE_ALL,
    shuffleModeEnabled = false,
    labelRes = R.string.player_mode_loop_all,
  ),
  LOOP_ONE(
    repeatMode = Player.REPEAT_MODE_ONE,
    shuffleModeEnabled = false,
    labelRes = R.string.player_mode_loop_one,
  ),
  SHUFFLE(
    repeatMode = Player.REPEAT_MODE_ALL,
    shuffleModeEnabled = true,
    labelRes = R.string.player_mode_shuffle,
  );

  fun next(): AudioPlaybackMode {
    val all = entries
    return all[(ordinal + 1) % all.size]
  }

  fun applyTo(player: Player) {
    player.repeatMode = repeatMode
    player.shuffleModeEnabled = shuffleModeEnabled
  }

  companion object {
    fun fromStorageName(value: String?): AudioPlaybackMode =
      entries.firstOrNull { it.name == value } ?: SERIES

    fun fromPlayerState(repeatMode: Int, shuffleModeEnabled: Boolean): AudioPlaybackMode =
      when {
        shuffleModeEnabled -> SHUFFLE
        repeatMode == Player.REPEAT_MODE_ONE -> LOOP_ONE
        repeatMode == Player.REPEAT_MODE_ALL -> LOOP_ALL
        else -> SERIES
      }
  }
}

interface AudioPlaybackModeStore {
  fun loadMode(): AudioPlaybackMode

  fun saveMode(mode: AudioPlaybackMode)
}

class SharedPrefsAudioPlaybackModeStore(context: Context) : AudioPlaybackModeStore {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun loadMode(): AudioPlaybackMode =
    AudioPlaybackMode.fromStorageName(prefs.getString(KEY_PLAYBACK_MODE, null))

  override fun saveMode(mode: AudioPlaybackMode) {
    prefs.edit().putString(KEY_PLAYBACK_MODE, mode.name).apply()
  }

  companion object {
    private const val PREFS_NAME = "audio_playback_mode_prefs"
    private const val KEY_PLAYBACK_MODE = "audio_playback_mode"
  }
}

data class LiquidGlassSettings(
  val glassTransparency: Float = DEFAULT_GLASS_TRANSPARENCY,
  val glassBlurDp: Float = DEFAULT_GLASS_BLUR_DP,
) {
  val clampedTransparency: Float
    get() = glassTransparency.coerceIn(MIN_GLASS_TRANSPARENCY, MAX_GLASS_TRANSPARENCY)

  val clampedBlurDp: Float
    get() = glassBlurDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP)

  val cardBaseAlpha: Float
    get() = resolveGlassCardBaseAlpha(clampedTransparency)

  val backdropScrimAlpha: Float
    get() = resolveBackdropScrimAlpha(clampedBlurDp)

  val transparencyPercent: Int
    get() = (clampedTransparency * 100f).roundToInt()

  val blurDpRounded: Int
    get() = clampedBlurDp.roundToInt()

  companion object {
    const val MIN_GLASS_TRANSPARENCY = 0.04f
    const val MAX_GLASS_TRANSPARENCY = 0.45f
    const val DEFAULT_GLASS_TRANSPARENCY = 0.14f

    const val MIN_GLASS_BLUR_DP = 0f
    const val MAX_GLASS_BLUR_DP = 30f
    const val DEFAULT_GLASS_BLUR_DP = 14f

    fun resolveGlassCardBaseAlpha(transparency: Float): Float {
      val clamped = transparency.coerceIn(MIN_GLASS_TRANSPARENCY, MAX_GLASS_TRANSPARENCY)
      return (clamped * 2.4f).coerceIn(0.12f, 0.72f)
    }

    fun resolveBackdropScrimAlpha(blurDp: Float): Float {
      val ratio =
        (blurDp.coerceIn(MIN_GLASS_BLUR_DP, MAX_GLASS_BLUR_DP) - MIN_GLASS_BLUR_DP) /
          (MAX_GLASS_BLUR_DP - MIN_GLASS_BLUR_DP)
      return 0.10f + ratio * (0.50f - 0.10f)
    }
  }
}

interface LiquidGlassSettingsStore {
  fun loadSettings(): LiquidGlassSettings

  fun saveSettings(settings: LiquidGlassSettings)

  fun resetDefaults(): LiquidGlassSettings
}

class SharedPrefsLiquidGlassSettingsStore(context: Context) : LiquidGlassSettingsStore {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun loadSettings(): LiquidGlassSettings {
    val transparency =
      prefs.getFloat(KEY_GLASS_TRANSPARENCY, LiquidGlassSettings.DEFAULT_GLASS_TRANSPARENCY)
    val blurDp = prefs.getFloat(KEY_GLASS_BLUR_DP, LiquidGlassSettings.DEFAULT_GLASS_BLUR_DP)
    return LiquidGlassSettings(
      glassTransparency =
        transparency.coerceIn(
          LiquidGlassSettings.MIN_GLASS_TRANSPARENCY,
          LiquidGlassSettings.MAX_GLASS_TRANSPARENCY,
        ),
      glassBlurDp =
        blurDp.coerceIn(
          LiquidGlassSettings.MIN_GLASS_BLUR_DP,
          LiquidGlassSettings.MAX_GLASS_BLUR_DP,
        ),
    )
  }

  override fun saveSettings(settings: LiquidGlassSettings) {
    prefs
      .edit()
      .putFloat(KEY_GLASS_TRANSPARENCY, settings.clampedTransparency)
      .putFloat(KEY_GLASS_BLUR_DP, settings.clampedBlurDp)
      .apply()
  }

  override fun resetDefaults(): LiquidGlassSettings {
    val defaults = LiquidGlassSettings()
    saveSettings(defaults)
    return defaults
  }

  companion object {
    private const val PREFS_NAME = "liquid_glass_settings_prefs"
    private const val KEY_GLASS_TRANSPARENCY = "glass_transparency"
    private const val KEY_GLASS_BLUR_DP = "glass_blur_dp"
  }
}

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
  val resolvedTitle = item.displayName.trim().ifEmpty { DEFAULT_MEDIA_ARTIST }
  val resolvedArtist = item.artist?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_MEDIA_ARTIST

  val requestExtras =
    Bundle().apply {
      putString(MEDIA_EXTRA_DISPLAY_NAME, resolvedTitle)
      if (!item.mimeTypeOverride.isNullOrBlank()) {
        putString(MEDIA_EXTRA_MIME_TYPE, item.mimeTypeOverride)
      }
      putString(MEDIA_EXTRA_ARTIST, resolvedArtist)
    }
  val metadataBuilder =
    MediaMetadata.Builder()
      .setTitle(resolvedTitle)
      .setDisplayTitle(resolvedTitle)
      .setArtist(resolvedArtist)
      .setIsPlayable(true)
  if (!item.mimeTypeOverride.isNullOrBlank()) {
    metadataBuilder.setExtras(
      Bundle().apply { putString(MEDIA_METADATA_EXTRA_MIME_TYPE, item.mimeTypeOverride) }
    )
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
  val requestExtras = mediaItem.requestMetadata.extras
  val metadataExtras = mediaItem.mediaMetadata.extras
  val resolvedUri = mediaItem.localConfiguration?.uri ?: mediaItem.requestMetadata.mediaUri
  val resolvedMimeType =
    mediaItem.localConfiguration?.mimeType?.takeIf { it.isNotBlank() }
      ?: metadataExtras?.getString(MEDIA_METADATA_EXTRA_MIME_TYPE)?.takeIf { it.isNotBlank() }
      ?: requestExtras?.getString(MEDIA_EXTRA_MIME_TYPE)?.takeIf { it.isNotBlank() }
  val resolvedTitle =
    mediaItem.mediaMetadata.title?.toString()?.trim()?.takeIf { it.isNotEmpty() }
      ?: mediaItem.mediaMetadata.displayTitle?.toString()?.trim()?.takeIf { it.isNotEmpty() }
      ?: requestExtras?.getString(MEDIA_EXTRA_DISPLAY_NAME)?.trim()?.takeIf { it.isNotEmpty() }
      ?: DEFAULT_MEDIA_ARTIST
  val resolvedArtist =
    mediaItem.mediaMetadata.artist?.toString()?.trim()?.takeIf { it.isNotEmpty() }
      ?: requestExtras?.getString(MEDIA_EXTRA_ARTIST)?.trim()?.takeIf { it.isNotEmpty() }
      ?: DEFAULT_MEDIA_ARTIST

  val builder =
    MediaItem.Builder()
      .setMediaId(mediaItem.mediaId)
      .setRequestMetadata(mediaItem.requestMetadata)
  if (resolvedUri != null) {
    builder.setUri(resolvedUri)
  }
  if (!resolvedMimeType.isNullOrBlank()) {
    builder.setMimeType(resolvedMimeType)
  } else {
    builder.setMimeType(null)
  }
  val metadataBuilder =
    mediaItem.mediaMetadata
      .buildUpon()
      .setTitle(resolvedTitle)
      .setDisplayTitle(resolvedTitle)
      .setArtist(resolvedArtist)
      .setIsPlayable(true)
  builder.setMediaMetadata(metadataBuilder.build())
  return builder.build()
}

fun shouldRetryWithoutMimeTypeOverride(
  errorCode: Int,
  activeItem: PlayableItem?,
  currentIndex: Int,
  retriedIndices: Set<Int>,
): Boolean {
  if (activeItem == null || activeItem.mimeTypeOverride.isNullOrBlank()) return false
  if (currentIndex in retriedIndices) return false
  return errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
    errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
    errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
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
