package com.example.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import java.io.File
import java.io.FileOutputStream

enum class LauncherIconPreset(
  val id: String,
  val aliasClassName: String,
  @get:StringRes val labelRes: Int,
  @get:StringRes val subtitleRes: Int,
) {
  DEFAULT(
    id = "default",
    aliasClassName = "com.example.LauncherDefault",
    labelRes = R.string.launcher_preset_default_name,
    subtitleRes = R.string.launcher_preset_default_subtitle,
  ),
  SIMPLE_GALLERY(
    id = "simple_gallery",
    aliasClassName = "com.example.LauncherSimpleGallery",
    labelRes = R.string.launcher_preset_gallery_name,
    subtitleRes = R.string.launcher_preset_gallery_subtitle,
  ),
  CINEMA(
    id = "cinema",
    aliasClassName = "com.example.LauncherCinema",
    labelRes = R.string.launcher_preset_cinema_name,
    subtitleRes = R.string.launcher_preset_cinema_subtitle,
  );

  companion object {
    fun fromId(id: String?): LauncherIconPreset {
      return entries.firstOrNull { it.id == id } ?: DEFAULT
    }
  }
}

data class DeveloperSettingsState(
  val customAppTitle: String = "",
  val customLogoPath: String? = null,
  val launcherPreset: LauncherIconPreset = LauncherIconPreset.DEFAULT,
  val showHiddenFolders: Boolean = false,
) {
  fun resolveAppTitle(defaultTitle: String): String {
    return customAppTitle.trim().ifEmpty { defaultTitle }
  }
}

interface DeveloperSettingsStore {
  fun loadState(): DeveloperSettingsState

  fun saveCustomTitle(title: String): DeveloperSettingsState

  fun saveCustomLogoFromUri(uri: Uri): DeveloperSettingsState?

  fun clearCustomLogo(): DeveloperSettingsState

  fun selectLauncherPreset(preset: LauncherIconPreset): DeveloperSettingsState

  fun setShowHiddenFolders(show: Boolean): DeveloperSettingsState

  fun resetToDefaults(): DeveloperSettingsState

  fun loadLogoBitmap(path: String?): ImageBitmap?
}

class SharedPrefsDeveloperSettingsStore(
  context: Context,
) : DeveloperSettingsStore {

  private val appContext = context.applicationContext
  private val prefs =
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  override fun loadState(): DeveloperSettingsState {
    val title = prefs.getString(KEY_CUSTOM_APP_TITLE, "") ?: ""
    val logoPath =
      prefs.getString(KEY_CUSTOM_LOGO_PATH, null)?.takeIf { path -> File(path).exists() }
    val preset = LauncherIconPreset.fromId(prefs.getString(KEY_LAUNCHER_PRESET_ID, null))
    val showHidden = prefs.getBoolean(KEY_SHOW_HIDDEN_FOLDERS, false)
    return DeveloperSettingsState(
      customAppTitle = title,
      customLogoPath = logoPath,
      launcherPreset = preset,
      showHiddenFolders = showHidden,
    )
  }

  override fun saveCustomTitle(title: String): DeveloperSettingsState {
    val sanitized = title.trim()
    prefs.edit().putString(KEY_CUSTOM_APP_TITLE, sanitized).apply()
    return loadState()
  }

  override fun saveCustomLogoFromUri(uri: Uri): DeveloperSettingsState? {
    try {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION,
      )
    } catch (_: SecurityException) {
      // Photo Picker URIs do not always support persistable grants; copying to filesDir handles persistence.
    } catch (_: UnsupportedOperationException) {
      // Ignore if provider does not support persistable grants.
    }

    val decoded = decodeSampledBitmap(uri, maxDimensionPx = 512) ?: return null
    val targetFile = File(appContext.filesDir, LOGO_FILE_NAME)
    return try {
      FileOutputStream(targetFile).use { out ->
        decoded.compress(Bitmap.CompressFormat.PNG, 95, out)
      }
      prefs.edit().putString(KEY_CUSTOM_LOGO_PATH, targetFile.absolutePath).apply()
      loadState()
    } catch (_: Exception) {
      null
    } finally {
      decoded.recycle()
    }
  }

  override fun clearCustomLogo(): DeveloperSettingsState {
    deleteLogoFile()
    prefs.edit().remove(KEY_CUSTOM_LOGO_PATH).apply()
    return loadState()
  }

  override fun selectLauncherPreset(preset: LauncherIconPreset): DeveloperSettingsState {
    applyLauncherAlias(preset)
    prefs.edit().putString(KEY_LAUNCHER_PRESET_ID, preset.id).apply()
    return loadState()
  }

  override fun setShowHiddenFolders(show: Boolean): DeveloperSettingsState {
    prefs.edit().putBoolean(KEY_SHOW_HIDDEN_FOLDERS, show).apply()
    return loadState()
  }

  override fun resetToDefaults(): DeveloperSettingsState {
    deleteLogoFile()
    applyLauncherAlias(LauncherIconPreset.DEFAULT)
    prefs.edit().clear().apply()
    return DeveloperSettingsState()
  }

  override fun loadLogoBitmap(path: String?): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    return try {
      BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    } catch (_: Exception) {
      null
    }
  }

  private fun deleteLogoFile() {
    val storedPath = prefs.getString(KEY_CUSTOM_LOGO_PATH, null)
    if (!storedPath.isNullOrBlank()) {
      runCatching { File(storedPath).delete() }
    }
    runCatching { File(appContext.filesDir, LOGO_FILE_NAME).delete() }
  }

  private fun applyLauncherAlias(activePreset: LauncherIconPreset) {
    val packageManager = appContext.packageManager
    val packageName = appContext.packageName

    // Enable the target launcher alias before disabling others so a launcher entry always remains enabled.
    runCatching {
      packageManager.setComponentEnabledSetting(
        ComponentName(packageName, activePreset.aliasClassName),
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.DONT_KILL_APP,
      )
    }
    LauncherIconPreset.entries
      .filter { it != activePreset }
      .forEach { otherPreset ->
        runCatching {
          packageManager.setComponentEnabledSetting(
            ComponentName(packageName, otherPreset.aliasClassName),
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
          )
        }
      }
  }

  private fun decodeSampledBitmap(uri: Uri, maxDimensionPx: Int): Bitmap? {
    val resolver = appContext.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsLoaded =
      try {
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, bounds)
        }
        bounds.outWidth > 0 && bounds.outHeight > 0
      } catch (_: Exception) {
        false
      }

    var sampleSize = 1
    if (boundsLoaded) {
      var width = bounds.outWidth
      var height = bounds.outHeight
      while (width / 2 >= maxDimensionPx && height / 2 >= maxDimensionPx) {
        width /= 2
        height /= 2
        sampleSize *= 2
      }
    }

    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return try {
      resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
      }
    } catch (_: Exception) {
      null
    }
  }

  companion object {
    private const val PREFS_NAME = "developer_settings_prefs"
    private const val KEY_CUSTOM_APP_TITLE = "custom_app_title"
    private const val KEY_CUSTOM_LOGO_PATH = "custom_logo_path"
    private const val KEY_LAUNCHER_PRESET_ID = "launcher_preset_id"
    private const val KEY_SHOW_HIDDEN_FOLDERS = "show_hidden_folders"
    private const val LOGO_FILE_NAME = "custom_app_logo.png"
  }
}
