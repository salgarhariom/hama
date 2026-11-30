package com.example

import android.Manifest
import android.os.Build
import com.example.permissions.MediaPermissionHelper
import com.example.ui.navigation.MediaTab
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaPermissionHelperTest {

  @Test
  fun `requiredPermissions returns READ_MEDIA_VIDEO and READ_MEDIA_AUDIO on Android 13 plus`() {
    val permissions = MediaPermissionHelper.requiredPermissions(Build.VERSION_CODES.TIRAMISU)
    assertArrayEquals(
      arrayOf(Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO),
      permissions,
    )
  }

  @Test
  fun `requiredPermissions returns READ_EXTERNAL_STORAGE on Android 12 and lower`() {
    val permissions = MediaPermissionHelper.requiredPermissions(Build.VERSION_CODES.S_V2)
    assertArrayEquals(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), permissions)
  }

  @Test
  fun `evaluateStatus handles partial video access on Android 14 plus`() {
    val status =
      MediaPermissionHelper.evaluateStatus(sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { perm ->
        perm == Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
      }

    assertTrue(status.hasVideoPermission)
    assertFalse(status.hasAudioPermission)
    assertTrue(status.isPartialVideoOnly)
    assertTrue(status.isGrantedFor(MediaTab.VIDEOS))
    assertFalse(status.isGrantedFor(MediaTab.MUSIC))
    assertFalse(status.isGrantedFor(MediaTab.OTHER))
  }

  @Test
  fun `evaluateStatus handles legacy READ_EXTERNAL_STORAGE across all tabs`() {
    val status =
      MediaPermissionHelper.evaluateStatus(sdkInt = Build.VERSION_CODES.R) { perm ->
        perm == Manifest.permission.READ_EXTERNAL_STORAGE
      }

    assertTrue(status.hasVideoPermission)
    assertTrue(status.hasAudioPermission)
    assertTrue(status.hasAllPermissions)
    assertFalse(status.isAndroid13Plus)
    assertTrue(status.isGrantedFor(MediaTab.VIDEOS))
    assertTrue(status.isGrantedFor(MediaTab.MUSIC))
    assertTrue(status.isGrantedFor(MediaTab.OTHER))
  }
}
