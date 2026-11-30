package com.example

import android.net.Uri
import com.example.other.ExtensionlessFileItem
import com.example.other.OtherFolderUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OtherFolderUtilsTest {

  @Test
  fun `isExtensionlessFileName accepts regular extensionless filenames and rejects hidden or extensioned names`() {
    assertTrue(OtherFolderUtils.isExtensionlessFileName("tempfile720"))
    assertTrue(OtherFolderUtils.isExtensionlessFileName("clip_01"))
    assertTrue(OtherFolderUtils.isExtensionlessFileName("track-2026"))

    assertFalse(OtherFolderUtils.isExtensionlessFileName(null))
    assertFalse(OtherFolderUtils.isExtensionlessFileName(""))
    assertFalse(OtherFolderUtils.isExtensionlessFileName("   "))
    assertFalse(OtherFolderUtils.isExtensionlessFileName(".nomedia"))
    assertFalse(OtherFolderUtils.isExtensionlessFileName(".hiddenfile"))
    assertFalse(OtherFolderUtils.isExtensionlessFileName("movie.mkv"))
    assertFalse(OtherFolderUtils.isExtensionlessFileName("archive.tar.gz"))
    assertFalse(OtherFolderUtils.isExtensionlessFileName("notes.txt"))
  }

  @Test
  fun `sanitizeFormatInput and virtualDisplayName trim spaces leading dots and format cleanly`() {
    assertEquals("mkv", OtherFolderUtils.sanitizeFormatInput(" .mkv "))
    assertEquals("MP4", OtherFolderUtils.sanitizeFormatInput("..MP4 "))

    assertEquals("tempfile720.mkv", OtherFolderUtils.virtualDisplayName("tempfile720", "mkv"))
    assertEquals("tempfile720.mkv", OtherFolderUtils.virtualDisplayName("tempfile720", " .MKV "))
    assertEquals("tempfile720", OtherFolderUtils.virtualDisplayName("tempfile720", "   "))
    assertEquals("tempfile720", OtherFolderUtils.virtualDisplayName("tempfile720", "."))
  }

  @Test
  fun `buildVirtualPlaylist sets mimeTypeOverride and isAudio flag properly`() {
    val files =
      listOf(
        ExtensionlessFileItem(
          uri = Uri.parse("content://com.android.externalstorage.documents/document/1"),
          originalName = "tempfile720",
          sizeBytes = 524_288_000L,
        ),
        ExtensionlessFileItem(
          uri = Uri.parse("content://com.android.externalstorage.documents/document/2"),
          originalName = "tempfile1080",
          sizeBytes = 1_073_741_824L,
        ),
      )

    val mkvPlaylist = OtherFolderUtils.buildVirtualPlaylist(files, " .MKV ")!!
    assertEquals(2, mkvPlaylist.size)
    assertEquals("tempfile720.mkv", mkvPlaylist[0].displayName)
    assertEquals("video/x-matroska", mkvPlaylist[0].mimeTypeOverride)
    assertFalse(mkvPlaylist[0].isAudio)
    assertEquals("tempfile1080.mkv", mkvPlaylist[1].displayName)

    val mp3Playlist = OtherFolderUtils.buildVirtualPlaylist(files, "mp3")!!
    assertEquals("tempfile720.mp3", mp3Playlist[0].displayName)
    assertEquals("audio/mpeg", mp3Playlist[0].mimeTypeOverride)
    assertTrue(mp3Playlist[0].isAudio)

    assertNull(OtherFolderUtils.buildVirtualPlaylist(files, "unknownfmt"))
    assertNull(OtherFolderUtils.buildVirtualPlaylist(files, ""))
  }

  @Test
  fun `formatFileSize formats bytes KB MB and GB`() {
    assertEquals("512 B", OtherFolderUtils.formatFileSize(512L))
    assertEquals("1.5 KB", OtherFolderUtils.formatFileSize(1536L))
    assertEquals("2.0 MB", OtherFolderUtils.formatFileSize(2L * 1024L * 1024L))
    assertEquals("1.50 GB", OtherFolderUtils.formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))
  }
}
