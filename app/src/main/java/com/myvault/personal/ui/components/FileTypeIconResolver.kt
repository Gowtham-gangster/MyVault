package com.myvault.personal.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import java.io.File

/**
 * Visual specification for a document format in a file manager UI.
 */
data class FileVisualSpec(
    val formatLabel: String,
    val iconVector: ImageVector,
    val primaryColor: Color,
    val lightContainerColor: Color,
    val darkContainerColor: Color,
    val isImage: Boolean = false
)

object FileTypeIconResolver {

    private val PDF_SPEC = FileVisualSpec(
        formatLabel = "PDF",
        iconVector = Icons.Filled.PictureAsPdf,
        primaryColor = Color(0xFFD32F2F),
        lightContainerColor = Color(0xFFFFEBEE),
        darkContainerColor = Color(0xFF371717)
    )

    private val DOCX_SPEC = FileVisualSpec(
        formatLabel = "DOCX",
        iconVector = Icons.Filled.Article,
        primaryColor = Color(0xFF1976D2),
        lightContainerColor = Color(0xFFE3F2FD),
        darkContainerColor = Color(0xFF14243A)
    )

    private val DOC_SPEC = FileVisualSpec(
        formatLabel = "DOC",
        iconVector = Icons.Filled.Article,
        primaryColor = Color(0xFF1976D2),
        lightContainerColor = Color(0xFFE3F2FD),
        darkContainerColor = Color(0xFF14243A)
    )

    private val XLSX_SPEC = FileVisualSpec(
        formatLabel = "XLSX",
        iconVector = Icons.Filled.TableChart,
        primaryColor = Color(0xFF2E7D32),
        lightContainerColor = Color(0xFFE8F5E9),
        darkContainerColor = Color(0xFF18321B)
    )

    private val XLS_SPEC = FileVisualSpec(
        formatLabel = "XLS",
        iconVector = Icons.Filled.TableChart,
        primaryColor = Color(0xFF2E7D32),
        lightContainerColor = Color(0xFFE8F5E9),
        darkContainerColor = Color(0xFF18321B)
    )

    private val PPTX_SPEC = FileVisualSpec(
        formatLabel = "PPTX",
        iconVector = Icons.Filled.Slideshow,
        primaryColor = Color(0xFFE64A19),
        lightContainerColor = Color(0xFFFBE9E7),
        darkContainerColor = Color(0xFF381B13)
    )

    private val PPT_SPEC = FileVisualSpec(
        formatLabel = "PPT",
        iconVector = Icons.Filled.Slideshow,
        primaryColor = Color(0xFFE64A19),
        lightContainerColor = Color(0xFFFBE9E7),
        darkContainerColor = Color(0xFF381B13)
    )

    private val JPG_SPEC = FileVisualSpec(
        formatLabel = "JPG",
        iconVector = Icons.Filled.Image,
        primaryColor = Color(0xFF00796B),
        lightContainerColor = Color(0xFFE0F2F1),
        darkContainerColor = Color(0xFF132B27),
        isImage = true
    )

    private val PNG_SPEC = FileVisualSpec(
        formatLabel = "PNG",
        iconVector = Icons.Filled.Image,
        primaryColor = Color(0xFF0288D1),
        lightContainerColor = Color(0xFFE1F5FE),
        darkContainerColor = Color(0xFF122A3A),
        isImage = true
    )

    private val MP3_SPEC = FileVisualSpec(
        formatLabel = "MP3",
        iconVector = Icons.Filled.Audiotrack,
        primaryColor = Color(0xFF7B1FA2),
        lightContainerColor = Color(0xFFF3E5F5),
        darkContainerColor = Color(0xFF2A1535)
    )

    private val MP4_SPEC = FileVisualSpec(
        formatLabel = "MP4",
        iconVector = Icons.Filled.VideoFile,
        primaryColor = Color(0xFF303F9F),
        lightContainerColor = Color(0xFFE8EAF6),
        darkContainerColor = Color(0xFF171A37)
    )

    private val TXT_SPEC = FileVisualSpec(
        formatLabel = "TXT",
        iconVector = Icons.Filled.TextSnippet,
        primaryColor = Color(0xFF546E7A),
        lightContainerColor = Color(0xFFECEFF1),
        darkContainerColor = Color(0xFF20272B)
    )

    private val ZIP_SPEC = FileVisualSpec(
        formatLabel = "ZIP",
        iconVector = Icons.Filled.FolderZip,
        primaryColor = Color(0xFFF57C00),
        lightContainerColor = Color(0xFFFFF3E0),
        darkContainerColor = Color(0xFF392410)
    )

    private val GENERIC_SPEC = FileVisualSpec(
        formatLabel = "FILE",
        iconVector = Icons.Filled.Description,
        primaryColor = Color(0xFF607D8B),
        lightContainerColor = Color(0xFFECEFF1),
        darkContainerColor = Color(0xFF20272B)
    )

    /**
     * Resolves the visual specification based on MIME type, filename, and DocumentType.
     */
    fun resolve(
        mimeType: String,
        fileName: String,
        documentType: DocumentType
    ): FileVisualSpec {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mime = mimeType.lowercase()

        return when {
            ext == "pdf" || mime == "application/pdf" || documentType == DocumentType.PDF -> PDF_SPEC
            ext == "docx" || mime.contains("wordprocessingml") || documentType == DocumentType.DOCX -> DOCX_SPEC
            ext == "doc" || mime == "application/msword" || documentType == DocumentType.DOC -> DOC_SPEC
            ext == "xlsx" || mime.contains("spreadsheetml") || documentType == DocumentType.XLSX -> XLSX_SPEC
            ext == "xls" || mime == "application/vnd.ms-excel" || documentType == DocumentType.XLS -> XLS_SPEC
            ext == "pptx" || mime.contains("presentationml") || documentType == DocumentType.PPTX -> PPTX_SPEC
            ext == "ppt" || mime == "application/vnd.ms-powerpoint" || documentType == DocumentType.PPT -> PPT_SPEC
            ext == "png" || mime == "image/png" || documentType == DocumentType.PNG -> PNG_SPEC
            ext == "jpg" || ext == "jpeg" || ext == "webp" || mime.startsWith("image/") ||
                    documentType == DocumentType.JPG || documentType == DocumentType.JPEG || documentType == DocumentType.WEBP -> JPG_SPEC
            ext == "mp3" || mime.startsWith("audio/") || documentType == DocumentType.MP3 -> MP3_SPEC
            ext == "mp4" || mime.startsWith("video/") || documentType == DocumentType.MP4 -> MP4_SPEC
            ext == "txt" || mime == "text/plain" || documentType == DocumentType.TXT -> TXT_SPEC
            ext == "zip" || mime == "application/zip" || mime == "application/x-zip-compressed" || documentType == DocumentType.ZIP -> ZIP_SPEC
            else -> GENERIC_SPEC
        }
    }
}

/**
 * System-style file manager document tile:
 * - If image with thumbnail, renders fast local Coil thumbnail.
 * - For all other files, renders a stylized document silhouette with a format badge.
 */
@Composable
fun FileIconView(
    document: Document,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val spec = FileTypeIconResolver.resolve(
        mimeType = document.mimeType,
        fileName = document.fileName,
        documentType = document.documentType
    )

    val thumbPath = document.thumbnailPath
    if (spec.isImage && thumbPath != null && File(thumbPath).exists()) {
        LocalThumbnailImage(
            file = File(thumbPath),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        val isDark = isSystemInDarkTheme()
        val containerColor = if (isDark) spec.darkContainerColor else spec.lightContainerColor
        val borderColor = spec.primaryColor.copy(alpha = if (isDark) 0.35f else 0.2f)

        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(containerColor)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 3.dp)
            ) {
                Icon(
                    imageVector = spec.iconVector,
                    contentDescription = null,
                    tint = spec.primaryColor,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Small, crisp format badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(spec.primaryColor)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spec.formatLabel,
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 10.sp
                    )
                }
            }
        }
    }
}
