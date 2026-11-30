package com.example.player

import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.R

enum class TapZone {
  LEFT,
  MIDDLE,
  RIGHT,
}

@OptIn(UnstableApi::class)
enum class PlayerResizeMode(
  val aspectRatioResizeMode: Int,
  @get:StringRes val labelRes: Int,
) {
  FIT(
    aspectRatioResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT,
    labelRes = R.string.player_resize_fit,
  ),
  ZOOM(
    aspectRatioResizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
    labelRes = R.string.player_resize_zoom,
  ),
  FILL(
    aspectRatioResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL,
    labelRes = R.string.player_resize_fill,
  ),
  FIXED_WIDTH(
    aspectRatioResizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH,
    labelRes = R.string.player_resize_fixed_width,
  );

  fun next(): PlayerResizeMode {
    val all = entries
    return all[(ordinal + 1) % all.size]
  }
}

object PlayerGestureUtils {

  const val DOUBLE_TAP_SEEK_MS: Long = 10_000L

  fun determineTapZone(offsetX: Float, containerWidth: Float): TapZone {
    if (containerWidth <= 0f) return TapZone.MIDDLE
    val ratio = (offsetX / containerWidth).coerceIn(0f, 1f)
    return when {
      ratio < (1f / 3f) -> TapZone.LEFT
      ratio > (2f / 3f) -> TapZone.RIGHT
      else -> TapZone.MIDDLE
    }
  }

  fun isRightHalfGesture(startX: Float, containerWidth: Float): Boolean {
    if (containerWidth <= 0f) return false
    return startX >= (containerWidth * 0.5f)
  }

  fun calculateClampedSeekPosition(
    currentMs: Long,
    deltaMs: Long,
    durationMs: Long,
  ): Long {
    val safeCurrent = currentMs.coerceAtLeast(0L)
    val target = (safeCurrent + deltaMs).coerceAtLeast(0L)
    return if (durationMs > 0L) target.coerceAtMost(durationMs) else target
  }

  fun calculateNextVolumeRatio(
    currentRatio: Float,
    dragDeltaY: Float,
    dragAreaHeightPx: Float,
  ): Float {
    val effectiveHeight = (dragAreaHeightPx * 0.65f).coerceAtLeast(120f)
    val deltaRatio = -dragDeltaY / effectiveHeight
    return (currentRatio + deltaRatio).coerceIn(0f, 1f)
  }
}
