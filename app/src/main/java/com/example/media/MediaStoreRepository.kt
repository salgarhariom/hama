package com.example.media

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.permissions.MediaPermissionHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface MediaRepository {
  suspend fun queryVideos(): List<VideoItem>

  suspend fun queryMusic(): List<AudioItem>

  suspend fun queryVideos(includeHiddenFolders: Boolean): List<VideoItem> =
    HiddenFolderUtils.filterVisibleVideos(queryVideos(), showHiddenFolders = includeHiddenFolders)

  suspend fun queryMusic(includeHiddenFolders: Boolean): List<AudioItem> =
    HiddenFolderUtils.filterVisibleAudio(queryMusic(), showHiddenFolders = includeHiddenFolders)
}

class AndroidMediaStoreRepository(
  private val contentResolver: ContentResolver,
  private val unknownArtistLabel: String = "Unknown artist",
  private val context: Context? = null,
  private val storageRootProvider: () -> File = { Environment.getExternalStorageDirectory() },
  private val canScanHiddenStorage: () -> Boolean = {
    if (context != null) {
      MediaPermissionHelper.hasAllFilesAccess(context)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else {
      false
    }
  },
) : MediaRepository {

  override suspend fun queryVideos(): List<VideoItem> = queryVideos(includeHiddenFolders = false)

  override suspend fun queryVideos(includeHiddenFolders: Boolean): List<VideoItem> =
    withContext(Dispatchers.IO) {
      val items = mutableListOf<VideoItem>()
      @Suppress("DEPRECATION") val legacyDataColumn = MediaStore.Video.Media.DATA
      val projectionList =
        mutableListOf(
          MediaStore.Video.Media._ID,
          MediaStore.Video.Media.DISPLAY_NAME,
          MediaStore.Video.Media.TITLE,
          MediaStore.Video.Media.DURATION,
          MediaStore.Video.Media.SIZE,
          MediaStore.Video.Media.DATE_MODIFIED,
          MediaStore.Video.Media.MIME_TYPE,
          MediaStore.Video.Media.BUCKET_ID,
          MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
          legacyDataColumn,
        )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projectionList.add(MediaStore.Video.Media.RELATIVE_PATH)
      }
      val projection = projectionList.toTypedArray()
      val sortOrder = "${MediaStore.Video.Media.DATE_MODIFIED} DESC"

      contentResolver.query(
          MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
          projection,
          null,
          null,
          sortOrder,
        )
        ?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
          val displayNameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
          val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
          val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
          val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
          val dateModifiedCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
          val mimeTypeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)
          val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
          val bucketDisplayNameCol =
            cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
          val legacyDataCol = cursor.getColumnIndex(legacyDataColumn)
          val relativePathCol =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
            } else {
              -1
            }

          while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val displayName =
              if (displayNameCol >= 0) cursor.getString(displayNameCol) else null
            val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
            val title =
              when {
                !rawTitle.isNullOrBlank() -> rawTitle
                !displayName.isNullOrBlank() -> MediaFormatting.stripExtension(displayName)
                else -> "Untitled Video"
              }
            val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
            val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
            val dateModified = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol) else 0L
            val mimeType = if (mimeTypeCol >= 0) cursor.getString(mimeTypeCol).orEmpty() else ""
            val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else ""
            val bucketDisplayName =
              if (bucketDisplayNameCol >= 0) cursor.getString(bucketDisplayNameCol).orEmpty()
              else ""
            val relativePath =
              if (relativePathCol >= 0) cursor.getString(relativePathCol) else null
            val legacyDataPath =
              if (legacyDataCol >= 0) cursor.getString(legacyDataCol) else null
            val folderPath =
              MusicFolderUtils.extractFolderPath(
                relativePath = relativePath,
                legacyDataPath = legacyDataPath,
              )

            items.add(
              VideoItem(
                id = id,
                contentUri =
                  ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                title = title,
                durationMs = durationMs.coerceAtLeast(0L),
                sizeBytes = sizeBytes.coerceAtLeast(0L),
                dateModifiedSeconds = dateModified,
                mimeType = mimeType,
                bucketId = bucketId,
                bucketDisplayName = bucketDisplayName,
                folderPath = folderPath,
                fileName = displayName.orEmpty(),
              )
            )
          }
        }

      val visibleMediaStore = HiddenFolderUtils.filterVisibleVideos(items, includeHiddenFolders)
      if (!includeHiddenFolders || !canScanHiddenStorage()) {
        return@withContext visibleMediaStore
      }

      val hiddenFromFs =
        HiddenFolderUtils.scanHiddenVideos(
          rootDir = storageRootProvider(),
          existingVideos = visibleMediaStore,
        )
      if (hiddenFromFs.isEmpty()) {
        visibleMediaStore
      } else {
        visibleMediaStore + hiddenFromFs
      }
    }

  override suspend fun queryMusic(): List<AudioItem> = queryMusic(includeHiddenFolders = false)

  override suspend fun queryMusic(includeHiddenFolders: Boolean): List<AudioItem> =
    withContext(Dispatchers.IO) {
      val items = mutableListOf<AudioItem>()
      @Suppress("DEPRECATION") val legacyDataColumn = MediaStore.Audio.Media.DATA
      val projectionList =
        mutableListOf(
          MediaStore.Audio.Media._ID,
          MediaStore.Audio.Media.DISPLAY_NAME,
          MediaStore.Audio.Media.TITLE,
          MediaStore.Audio.Media.ARTIST,
          MediaStore.Audio.Media.ALBUM,
          MediaStore.Audio.Media.DURATION,
          MediaStore.Audio.Media.SIZE,
          MediaStore.Audio.Media.DATE_MODIFIED,
          MediaStore.Audio.Media.MIME_TYPE,
          legacyDataColumn,
        )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        projectionList.add(MediaStore.Audio.Media.BUCKET_ID)
        projectionList.add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
      }
      val projection = projectionList.toTypedArray()
      val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

      contentResolver.query(
          MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
          projection,
          null,
          null,
          sortOrder,
        )
        ?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
          val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
          val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
          val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
          val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
          val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
          val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
          val dateModifiedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
          val mimeTypeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
          val legacyDataCol = cursor.getColumnIndex(legacyDataColumn)
          val relativePathCol =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
              -1
            }
          val bucketIdCol =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_ID)
            } else {
              -1
            }
          val bucketDisplayNameCol =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else {
              -1
            }

          while (cursor.moveToNext()) {
            val displayName =
              if (displayNameCol >= 0) cursor.getString(displayNameCol) else null
            val mimeType = if (mimeTypeCol >= 0) cursor.getString(mimeTypeCol).orEmpty() else ""

            if (!MediaFormatting.isSupportedMusicTrack(mimeType = mimeType, displayName = displayName)) {
              continue
            }

            val id = cursor.getLong(idCol)
            val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
            val title =
              when {
                !rawTitle.isNullOrBlank() -> rawTitle
                !displayName.isNullOrBlank() -> MediaFormatting.stripExtension(displayName)
                else -> "Untitled Track"
              }

            val rawArtist = if (artistCol >= 0) cursor.getString(artistCol) else null
            val artist =
              if (rawArtist.isNullOrBlank() || rawArtist == MediaStore.UNKNOWN_STRING) {
                unknownArtistLabel
              } else {
                rawArtist
              }

            val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol) else null
            val album =
              if (rawAlbum.isNullOrBlank() || rawAlbum == MediaStore.UNKNOWN_STRING) {
                ""
              } else {
                rawAlbum
              }

            val relativePath =
              if (relativePathCol >= 0) cursor.getString(relativePathCol) else null
            val legacyDataPath =
              if (legacyDataCol >= 0) cursor.getString(legacyDataCol) else null
            val folderPath =
              MusicFolderUtils.extractFolderPath(
                relativePath = relativePath,
                legacyDataPath = legacyDataPath,
              )
            val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol).orEmpty() else ""
            val bucketDisplayName =
              if (bucketDisplayNameCol >= 0) cursor.getString(bucketDisplayNameCol).orEmpty()
              else ""

            val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
            val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
            val dateModified = if (dateModifiedCol >= 0) cursor.getLong(dateModifiedCol) else 0L

            items.add(
              AudioItem(
                id = id,
                contentUri =
                  ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs.coerceAtLeast(0L),
                sizeBytes = sizeBytes.coerceAtLeast(0L),
                dateModifiedSeconds = dateModified,
                mimeType = mimeType,
                bucketId = bucketId,
                bucketDisplayName = bucketDisplayName,
                folderPath = folderPath,
                fileName = displayName.orEmpty(),
              )
            )
          }
        }

      val visibleMediaStore = HiddenFolderUtils.filterVisibleAudio(items, includeHiddenFolders)
      if (!includeHiddenFolders || !canScanHiddenStorage()) {
        return@withContext visibleMediaStore
      }

      val hiddenFromFs =
        HiddenFolderUtils.scanHiddenAudio(
          rootDir = storageRootProvider(),
          existingTracks = visibleMediaStore,
          unknownArtistLabel = unknownArtistLabel,
        )
      if (hiddenFromFs.isEmpty()) {
        visibleMediaStore
      } else {
        visibleMediaStore + hiddenFromFs
      }
    }
}
