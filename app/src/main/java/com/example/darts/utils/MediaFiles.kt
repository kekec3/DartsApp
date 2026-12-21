package com.example.darts.utils

import android.content.Context
import java.io.File


fun resolveMediaModel(context: Context, path: String): Any =
    if (path.startsWith("content://") || path.startsWith("file://")) path else resolveMediaFile(context, path)

fun resolveMediaFile(context: Context, path: String): File {
    val file = File(path)
    if (file.isAbsolute) return file
    return listOf(File(context.filesDir, path), File(context.cacheDir, path)).firstOrNull { it.exists() }
        ?: File(context.filesDir, path)
}
