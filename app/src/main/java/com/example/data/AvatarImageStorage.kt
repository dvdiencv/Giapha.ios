package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

object AvatarImageStorage {
    private const val AVATARS_DIR = "avatars"
    private const val CAMERA_DIR = "camera_images"
    private const val TARGET_SIZE_PX = 256

    fun createCameraTempUri(context: Context): Uri? = runCatching {
        val dir = File(context.cacheDir, CAMERA_DIR).apply { mkdirs() }
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 3_600_000L) {
                old.delete()
            }
        }
        val photoFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
    }.getOrNull()

    fun saveAvatarFromUri(context: Context, sourceUri: Uri, uid: String): String? = runCatching {
        val resolver = context.contentResolver

        // 1. Read dimensions only to avoid OOM on high-res photos
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1024 || bounds.outHeight / sampleSize > 1024) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return@runCatching null

        val orientation = resolver.openInputStream(sourceUri)?.use { input ->
            runCatching {
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = rotateIfNeeded(rawBitmap, orientation)
        if (rotated !== rawBitmap) rawBitmap.recycle()

        val minEdge = min(rotated.width, rotated.height)
        val cropX = (rotated.width - minEdge) / 2
        val cropY = (rotated.height - minEdge) / 2
        val squared = Bitmap.createBitmap(rotated, cropX, cropY, minEdge, minEdge)
        if (squared !== rotated) rotated.recycle()

        val scaled = if (minEdge != TARGET_SIZE_PX) {
            Bitmap.createScaledBitmap(squared, TARGET_SIZE_PX, TARGET_SIZE_PX, true).also {
                if (it !== squared) squared.recycle()
            }
        } else {
            squared
        }

        val cleanUid = uid.replace(Regex("[^a-zA-Z0-9]"), "").take(8).ifBlank { "user" }
        val avatarId = "photo_${cleanUid}_${System.currentTimeMillis() % 1_000_000L}"
        val dir = File(context.filesDir, AVATARS_DIR).apply { mkdirs() }

        // Remove older custom avatar files for this user
        dir.listFiles()?.forEach { existing ->
            if (existing.name.startsWith("photo_${cleanUid}_") && existing.name != "$avatarId.jpg") {
                existing.delete()
            }
        }

        val outFile = File(dir, "$avatarId.jpg")
        FileOutputStream(outFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        scaled.recycle()

        avatarId
    }.getOrNull()

    fun loadAvatarBitmap(context: Context, avatarId: String): ImageBitmap? {
        if (!avatarId.startsWith("photo_") || avatarId.contains("/") || avatarId.contains("..")) {
            return null
        }
        val file = File(File(context.filesDir, AVATARS_DIR), "$avatarId.jpg")
        if (!file.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
