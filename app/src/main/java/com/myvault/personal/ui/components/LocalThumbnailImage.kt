package com.myvault.personal.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.myvault.personal.MyVaultApp
import com.myvault.personal.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lightweight, 100% offline, native image thumbnail renderer.
 * Asynchronously decodes local image files on [Dispatchers.IO] using Android BitmapFactory
 * without requiring heavy third-party networking or image loading libraries.
 */
@Composable
fun LocalThumbnailImage(
    file: File,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetWidth: Int = 300,
    targetHeight: Int = 300
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = file.absolutePath) {
        value = withContext(Dispatchers.IO) {
            // Thumbnails are stored encrypted; decrypt in memory (never written back to disk).
            MyVaultApp.instance.storageManager.readThumbnailBytes(file)?.let { bytes ->
                ImageUtils.decodeSampledBitmapFromBytes(bytes, targetWidth, targetHeight)
            }
        }
    }

    val bitmap = bitmapState.value

    Crossfade(targetState = bitmap, label = "ThumbnailCrossfade") { bmp ->
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}
