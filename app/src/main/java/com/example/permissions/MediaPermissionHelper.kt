package com.example.permissions

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.navigation.MediaTab

data class MediaPermissionStatus(
  val hasVideoPermission: Boolean,
  val hasAudioPermission: Boolean,
  val isPartialVideoOnly: Boolean,
  val isAndroid13Plus: Boolean,
) {
  val hasAllPermissions: Boolean
    get() = hasVideoPermission && hasAudioPermission

  fun isGrantedFor(tab: MediaTab): Boolean =
    when (tab) {
      MediaTab.VIDEOS -> hasVideoPermission
      MediaTab.MUSIC -> hasAudioPermission
      MediaTab.OTHER -> hasAllPermissions
    }
}

object MediaPermissionHelper {

  fun requiredPermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> =
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(
        Manifest.permission.READ_MEDIA_VIDEO,
        Manifest.permission.READ_MEDIA_AUDIO,
      )
    } else {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

  fun checkStatus(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT,
  ): MediaPermissionStatus {
    return evaluateStatus(
      sdkInt = sdkInt,
      isGranted = { permission ->
        ContextCompat.checkSelfPermission(context, permission) ==
          PackageManager.PERMISSION_GRANTED
      },
    )
  }

  internal fun evaluateStatus(
    sdkInt: Int,
    isGranted: (String) -> Boolean,
  ): MediaPermissionStatus {
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
      val fullVideo = isGranted(Manifest.permission.READ_MEDIA_VIDEO)
      val partialVisual =
        sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
          isGranted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
      val audio = isGranted(Manifest.permission.READ_MEDIA_AUDIO)
      return MediaPermissionStatus(
        hasVideoPermission = fullVideo || partialVisual,
        hasAudioPermission = audio,
        isPartialVideoOnly = !fullVideo && partialVisual,
        isAndroid13Plus = true,
      )
    }

    val legacyStorage = isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
    return MediaPermissionStatus(
      hasVideoPermission = legacyStorage,
      hasAudioPermission = legacyStorage,
      isPartialVideoOnly = false,
      isAndroid13Plus = false,
    )
  }

  fun isPermanentlyDenied(
    activity: Activity?,
    hasRequestedOnce: Boolean,
    status: MediaPermissionStatus,
    sdkInt: Int = Build.VERSION.SDK_INT,
  ): Boolean {
    if (!hasRequestedOnce || activity == null || status.hasAllPermissions) return false

    val missingPermissions =
      if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        buildList {
          if (!status.hasVideoPermission) add(Manifest.permission.READ_MEDIA_VIDEO)
          if (!status.hasAudioPermission) add(Manifest.permission.READ_MEDIA_AUDIO)
        }
      } else {
        if (!status.hasAllPermissions) listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        else emptyList()
      }

    if (missingPermissions.isEmpty()) return false

    return missingPermissions.none { permission ->
      ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }
  }

  fun openAppSettings(context: Context) {
    val intent =
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    context.startActivity(intent)
  }

  fun hasAllFilesAccess(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT,
  ): Boolean {
    return if (sdkInt >= Build.VERSION_CODES.R && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else if (sdkInt >= Build.VERSION_CODES.R) {
      false
    } else {
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
        PackageManager.PERMISSION_GRANTED
    }
  }

  fun openAllFilesAccessSettings(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT,
  ) {
    if (sdkInt < Build.VERSION_CODES.R) {
      openAppSettings(context)
      return
    }
    val packageSpecificIntent =
      Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.fromParts("package", context.packageName, null),
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    try {
      context.startActivity(packageSpecificIntent)
    } catch (_: Exception) {
      val fallbackIntent =
        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(fallbackIntent) }
    }
  }
}

tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
