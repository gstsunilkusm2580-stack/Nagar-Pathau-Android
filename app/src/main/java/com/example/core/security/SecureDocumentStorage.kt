package com.example.core.security

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

/**
 * Copies user-selected document/photo URIs from Android Photo Picker into
 * app-private internal storage (`filesDir/private_driver_docs/`) so permissions
 * never expire and files remain inaccessible to external apps.
 */
object SecureDocumentStorage {
  private const val DIR_NAME = "private_driver_docs"

  fun savePickedImagePrivately(context: Context, sourceUriString: String, prefix: String): String {
    if (sourceUriString.isBlank()) return ""
    // Already stored in our private directory
    val privateDir = File(context.filesDir, DIR_NAME)
    if (!privateDir.exists()) privateDir.mkdirs()
    if (sourceUriString.startsWith(privateDir.absolutePath) || sourceUriString.startsWith("file://${privateDir.absolutePath}")) {
      return sourceUriString
    }

    return try {
      val uri = Uri.parse(sourceUriString)
      val destFile = File(privateDir, "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
      context.contentResolver.openInputStream(uri)?.use { input ->
        destFile.outputStream().use { output ->
          input.copyTo(output)
        }
      } ?: return ""
      destFile.absolutePath
    } catch (_: Exception) {
      ""
    }
  }
}
