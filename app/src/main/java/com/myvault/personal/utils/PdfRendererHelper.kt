package com.myvault.personal.utils

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream

class PdfRendererHelper(private val pdfFile: File) : AutoCloseable {

    private var fileDescriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null

    init {
        fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(fileDescriptor!!)
    }

    val pageCount: Int
        get() = renderer?.pageCount ?: 0

    fun renderPageToBitmap(pageIndex: Int, scaleFactor: Float = 2.0f): Bitmap? {
        val currentRenderer = renderer ?: return null
        if (pageIndex < 0 || pageIndex >= currentRenderer.pageCount) return null

        val page = currentRenderer.openPage(pageIndex)
        val maxDim = 2048f
        val originalMax = maxOf(page.width, page.height).toFloat()
        val effectiveScale = if (originalMax * scaleFactor > maxDim) {
            maxDim / originalMax
        } else {
            scaleFactor
        }

        val width = (page.width * effectiveScale).toInt().coerceAtLeast(1)
        val height = (page.height * effectiveScale).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE) // PDF backgrounds are transparent by default

        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        page.close()
        return bitmap
    }

    fun generateThumbnail(destinationFile: File, targetWidth: Int = 300): Boolean {
        return try {
            val currentRenderer = renderer ?: return false
            if (currentRenderer.pageCount == 0) return false

            val page = currentRenderer.openPage(0)
            val scale = targetWidth.toFloat() / page.width.toFloat()
            val targetHeight = (page.height * scale).toInt().coerceAtLeast(1)

            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
            bitmap.eraseColor(Color.WHITE)

            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()

            destinationFile.parentFile?.mkdirs()
            FileOutputStream(destinationFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            bitmap.recycle()
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun close() {
        try {
            renderer?.close()
        } catch (_: Exception) {}
        try {
            fileDescriptor?.close()
        } catch (_: Exception) {}
        renderer = null
        fileDescriptor = null
    }
}
