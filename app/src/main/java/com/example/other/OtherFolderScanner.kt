package com.example.other

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun interface OtherFolderScanner {
  suspend fun scan(treeUri: Uri): OtherFolderScanResult
}

class DocumentFileFolderScanner(
  private val context: Context,
  private val fallbackFolderName: String,
) : OtherFolderScanner {

  override suspend fun scan(treeUri: Uri): OtherFolderScanResult =
    withContext(Dispatchers.IO) {
      val treeDoc =
        DocumentFile.fromTreeUri(context, treeUri)
          ?: throw IllegalStateException("Unable to open selected folder")
      if (!treeDoc.isDirectory) {
        throw IllegalStateException("Selected path is not a folder")
      }

      val folderName = treeDoc.name?.takeIf { it.isNotBlank() } ?: fallbackFolderName
      val items =
        treeDoc
          .listFiles()
          .mapNotNull { doc ->
            if (!doc.isFile) return@mapNotNull null
            val fileName = doc.name?.trim().orEmpty()
            if (!OtherFolderUtils.isExtensionlessFileName(fileName)) return@mapNotNull null
            ExtensionlessFileItem(
              uri = doc.uri,
              originalName = fileName,
              sizeBytes = doc.length().coerceAtLeast(0L),
            )
          }
          .sortedBy { it.originalName.lowercase(Locale.US) }

      OtherFolderScanResult(
        folderName = folderName,
        files = items,
      )
    }
}
