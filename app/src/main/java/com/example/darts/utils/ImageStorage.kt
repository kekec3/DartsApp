package com.example.darts.utils

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val TAG = "ImageStorage"

suspend fun saveBitmapToInternalStorage(context: Context, bitmap: Bitmap, name: String): String? =
    withContext(Dispatchers.IO) {
        val file = avatarFile(context, "avatar", name)
        try {
            file.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out) }
            file.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Saving avatar bitmap failed", e)
            file.delete()
            null
        }
    }

suspend fun saveUriToInternalStorage(context: Context, uri: Uri, name: String): String? =
    withContext(Dispatchers.IO) {
        val file = avatarFile(context, "avatar_gal", name)
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            input.use { source -> file.outputStream().use { source.copyTo(it) } }
            file.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Copying avatar from $uri failed", e)
            file.delete()
            null
        } catch (e: SecurityException) {
            Log.e(TAG, "No access to $uri", e)
            file.delete()
            null
        }
    }

private fun avatarFile(context: Context, prefix: String, name: String): File =
    File(context.filesDir, "${prefix}_${name.filter { it.isLetterOrDigit() }}_${System.currentTimeMillis()}.jpg")
