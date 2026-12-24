package com.myvault.personal.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

object ImageUtils {

    fun generateThumbnail(
        imageBytes: ByteArray,
        destinationFile: File,
        targetWidth: Int = 300,
        targetHeight: Int = 300
    ): Boolean {
        return try {
            // First decode bounds
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)

            val width = options.outWidth
            val height = options.outHeight
            if (width <= 0 || height <= 0) return false

            // Calculate sample size
            var inSampleSize = 1
            if (height > targetHeight || width > targetWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= targetHeight && (halfWidth / inSampleSize) >= targetWidth) {
                    inSampleSize *= 2
                }
            }

            // Decode sampled bitmap
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.RGB_565 // Memory efficient
            }
            val sampledBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOptions) ?: return false

            // Scale to target dimensions while maintaining aspect ratio
            val scale = min(targetWidth.toFloat() / sampledBitmap.width, targetHeight.toFloat() / sampledBitmap.height)
            val matrix = Matrix().apply { postScale(scale, scale) }
            val finalBitmap = Bitmap.createBitmap(sampledBitmap, 0, 0, sampledBitmap.width, sampledBitmap.height, matrix, true)

            destinationFile.parentFile?.mkdirs()
            FileOutputStream(destinationFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }

            if (finalBitmap != sampledBitmap) {
                sampledBitmap.recycle()
            }
            finalBitmap.recycle()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun generateThumbnail(
        sourceFile: File,
        destinationFile: File,
        targetWidth: Int = 300,
        targetHeight: Int = 300
    ): Boolean {
        return try {
            if (!sourceFile.exists() || sourceFile.length() <= 0L) return false

            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(sourceFile.absolutePath, options)

            val width = options.outWidth
            val height = options.outHeight
            if (width <= 0 || height <= 0) return false

            var inSampleSize = 1
            if (height > targetHeight || width > targetWidth) {
                val halfHeight = height / 2
                val halfWidth = width / 2
                while ((halfHeight / inSampleSize) >= targetHeight && (halfWidth / inSampleSize) >= targetWidth) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val sampledBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions) ?: return false

            val scale = min(targetWidth.toFloat() / sampledBitmap.width, targetHeight.toFloat() / sampledBitmap.height)
            val matrix = Matrix().apply { postScale(scale, scale) }
            val finalBitmap = Bitmap.createBitmap(sampledBitmap, 0, 0, sampledBitmap.width, sampledBitmap.height, matrix, true)

            destinationFile.parentFile?.mkdirs()
            FileOutputStream(destinationFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }

            if (finalBitmap != sampledBitmap) {
                sampledBitmap.recycle()
            }
            finalBitmap.recycle()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun decodeSampledBitmapFromFile(
        file: File,
        reqWidth: Int = 1600,
        reqHeight: Int = 2000
    ): Bitmap? {
        return try {
            if (!file.exists() || file.length() <= 0L) return null

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)

            if (options.outWidth <= 0 || options.outHeight <= 0) return null

            var inSampleSize = 1
            if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.RGB_565 // Conserves 50% RAM compared to ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        } catch (e: Exception) {
            null
        }
    }

    fun decodeSampledBitmapFromBytes(bytes: ByteArray, reqWidth: Int = 1200, reqHeight: Int = 1600): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)

            var inSampleSize = 1
            if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
                val halfHeight = options.outHeight / 2
                val halfWidth = options.outWidth / 2
                while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
        } catch (e: Exception) {
            null
        }
    }
}
