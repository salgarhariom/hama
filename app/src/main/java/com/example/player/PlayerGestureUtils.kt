package com.example.player

import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.R
import com.example.media.MediaFormatting
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class TapZone {
  LEFT,
  MIDDLE,
  RIGHT,
}

enum class VerticalDragSide {
  LEFT_BRIGHTNESS,
  RIGHT_VOLUME,
}

enum class GestureDragMode {
  HORIZONTAL_SEEK,
  LEFT_BRIGHTNESS,
  RIGHT_VOLUME,
}

enum class AudioSwipeDirection {
  NEXT,
  PREVIOUS,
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
  const val HORIZONTAL_SEEK_FULL_WIDTH_MS: Long = 90_000L
  const val MIN_BRIGHTNESS: Float = 0.01f
  const val MAX_BRIGHTNESS: Float = 1.0f

  fun determineTapZone(offsetX: Float, containerWidth: Float): TapZone {
    if (containerWidth <= 0f) return TapZone.MIDDLE
    val ratio = (offsetX / containerWidth).coerceIn(0f, 1f)
    return when {
      ratio < (1f / 3f) -> TapZone.LEFT
      ratio > (2f / 3f) -> TapZone.RIGHT
      else -> TapZone.MIDDLE
    }
  }

  fun determineVerticalDragSide(startX: Float, containerWidth: Float): VerticalDragSide? {
    if (containerWidth <= 0f) return null
    return if (startX < containerWidth * 0.5f) {
      VerticalDragSide.LEFT_BRIGHTNESS
    } else {
      VerticalDragSide.RIGHT_VOLUME
    }
  }

  fun isRightHalfGesture(startX: Float, containerWidth: Float): Boolean {
    return determineVerticalDragSide(startX, containerWidth) == VerticalDragSide.RIGHT_VOLUME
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

  fun calculateHorizontalSeekDeltaMs(
    totalDragX: Float,
    containerWidth: Float,
    maxSweepMs: Long = HORIZONTAL_SEEK_FULL_WIDTH_MS,
  ): Long {
    if (containerWidth <= 0f || maxSweepMs <= 0L) return 0L
    return ((totalDragX / containerWidth) * maxSweepMs.toFloat()).roundToLong()
  }

  fun formatSeekDeltaBadge(deltaMs: Long): String {
    val sign = if (deltaMs >= 0L) "+" else "-"
    val formatted = MediaFormatting.formatDuration(abs(deltaMs))
    return "[$sign$formatted]"
  }

  fun formatRemainingDuration(positionMs: Long, durationMs: Long): String {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val safePosition = positionMs.coerceAtLeast(0L)
    val remaining = (safeDuration - safePosition).coerceAtLeast(0L)
    return "-${MediaFormatting.formatDuration(remaining)}"
  }

  fun calculateNextBrightness(
    currentBrightness: Float,
    dragDeltaY: Float,
    dragAreaHeightPx: Float,
  ): Float {
    val effectiveHeight = (dragAreaHeightPx * 0.65f).coerceAtLeast(120f)
    val deltaRatio = -dragDeltaY / effectiveHeight
    return (currentBrightness + deltaRatio).coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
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

  fun calculateNextVolumeAccumulator(
    currentAccumulator: Float,
    dragDeltaY: Float,
    dragAreaHeightPx: Float,
    maxVolume: Int,
  ): Float {
    val safeMax = maxVolume.coerceAtLeast(1).toFloat()
    val effectiveHeight = (dragAreaHeightPx * 0.65f).coerceAtLeast(120f)
    val deltaSteps = (-dragDeltaY / effectiveHeight) * safeMax
    return (currentAccumulator + deltaSteps).coerceIn(0f, safeMax)
  }

  fun resolveVolumeStepIfChanged(
    accumulator: Float,
    maxVolume: Int,
    lastAppliedStep: Int,
  ): Int? {
    val safeMax = maxVolume.coerceAtLeast(1)
    val targetStep = accumulator.roundToInt().coerceIn(0, safeMax)
    return if (targetStep != lastAppliedStep) targetStep else null
  }

  fun resolveEffectiveBrightness(
    windowBrightness: Float,
    systemBrightness: Int,
  ): Float {
    if (windowBrightness >= 0f) {
      return windowBrightness.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
    }
    return (systemBrightness.coerceIn(0, 255) / 255f).coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
  }

  fun calculateAudioCardTranslationX(
    totalDragX: Float,
    canGoNext: Boolean,
    canGoPrevious: Boolean,
    maxTranslationPx: Float,
  ): Float {
    val safeMax = maxTranslationPx.coerceAtLeast(1f)
    val factor =
      when {
        totalDragX < 0f -> if (canGoNext) 0.55f else 0.18f
        totalDragX > 0f -> if (canGoPrevious) 0.55f else 0.18f
        else -> 0f
      }
    val edgeMax =
      when {
        totalDragX < 0f && !canGoNext -> safeMax * 0.25f
        totalDragX > 0f && !canGoPrevious -> safeMax * 0.25f
        else -> safeMax
      }
    return (totalDragX * factor).coerceIn(-edgeMax, edgeMax)
  }

  fun resolveAudioTrackSwipe(
    totalDragX: Float,
    velocityX: Float,
    distanceThresholdPx: Float,
    velocityThresholdPxPerSec: Float,
    canGoNext: Boolean,
    canGoPrevious: Boolean,
  ): AudioSwipeDirection? {
    val safeDist = distanceThresholdPx.coerceAtLeast(1f)
    val safeVel = velocityThresholdPxPerSec.coerceAtLeast(1f)
    val swipeLeftTriggered =
      totalDragX <= -safeDist || (velocityX <= -safeVel && totalDragX < 0f)
    if (swipeLeftTriggered && canGoNext) {
      return AudioSwipeDirection.NEXT
    }
    val swipeRightTriggered =
      totalDragX >= safeDist || (velocityX >= safeVel && totalDragX > 0f)
    if (swipeRightTriggered && canGoPrevious) {
      return AudioSwipeDirection.PREVIOUS
    }
    return null
  }
}
