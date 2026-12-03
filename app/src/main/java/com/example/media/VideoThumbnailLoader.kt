package com.example.media

import android.content.ContentResolver
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

object VideoThumbnailLoader {

  private const val MAX_CACHED_THUMBNAILS = 72
  private val thumbnailCache = LruCache<Long, ImageBitmap>(MAX_CACHED_THUMBNAILS)

  fun getCached(videoId: Long): ImageBitmap? = thumbnailCache.get(videoId)

  suspend fun loadThumbnail(
    contentResolver: ContentResolver,
    videoId: Long,
    contentUri: Uri,
  ): ImageBitmap? {
    thumbnailCache.get(videoId)?.let { return it }

    return withContext(Dispatchers.IO) {
      val bitmap: Bitmap? =
        try {
          if (contentUri.scheme == ContentResolver.SCHEME_FILE) {
            loadFileThumbnail(contentUri.path)
          } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            loadModernThumbnail(contentResolver, contentUri)
          } else {
            @Suppress("DEPRECATION")
            MediaStore.Video.Thumbnails.getThumbnail(
              contentResolver,
              videoId,
              MediaStore.Video.Thumbnails.MINI_KIND,
              null,
            )
          }
        } catch (_: Exception) {
          null
        }

      bitmap?.asImageBitmap()?.also { imageBitmap ->
        thumbnailCache.put(videoId, imageBitmap)
      }
    }
  }

  private fun loadFileThumbnail(path: String?): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists()) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      return runCatching {
        ThumbnailUtils.createVideoThumbnail(file, Size(480, 270), null)
      }.getOrNull()
    }
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(file.absolutePath)
      retriever.frameAtTime
    } catch (_: Exception) {
      null
    } finally {
      runCatching { retriever.release() }
    }
  }

  private suspend fun loadModernThumbnail(
    contentResolver: ContentResolver,
    contentUri: Uri,
  ): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return suspendCancellableCoroutine { continuation ->
      val cancellationSignal = CancellationSignal()
      continuation.invokeOnCancellation { cancellationSignal.cancel() }
      val result =
        try {
          contentResolver.loadThumbnail(contentUri, Size(480, 270), cancellationSignal)
        } catch (_: Exception) {
          null
        }
      if (continuation.isActive) {
        continuation.resume(result)
      }
    }
  }
}
