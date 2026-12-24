package com.myvault.personal.domain.model

data class Document(
    val id: String,
    val name: String,
    val categoryId: String,
    val categoryName: String = "",
    val fileName: String,
    val filePath: String,
    val thumbnailPath: String? = null,
    val mimeType: String,
    val fileSize: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val isFavorite: Boolean = false,
    val notes: String = "",
    val documentType: DocumentType = DocumentType.OTHER,
    val isEncrypted: Boolean = true
) {
    val isPdf: Boolean
        get() = mimeType.equals("application/pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)

    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true) ||
                documentType in listOf(DocumentType.JPG, DocumentType.JPEG, DocumentType.PNG, DocumentType.WEBP) ||
                fileName.endsWith(".jpg", ignoreCase = true) ||
                fileName.endsWith(".jpeg", ignoreCase = true) ||
                fileName.endsWith(".png", ignoreCase = true) ||
                fileName.endsWith(".webp", ignoreCase = true) ||
                fileName.endsWith(".heic", ignoreCase = true) ||
                fileName.endsWith(".heif", ignoreCase = true) ||
                fileName.endsWith(".gif", ignoreCase = true) ||
                fileName.endsWith(".bmp", ignoreCase = true)

    val isDocument: Boolean
        get() = !isImage

    val formattedFileSize: String
        get() {
            if (fileSize <= 0) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB")
            val digitGroups = (Math.log10(fileSize.toDouble()) / Math.log10(1024.0)).toInt()
            val value = fileSize / Math.pow(1024.0, digitGroups.toDouble())
            return "%.1f %s".format(value, units[digitGroups.coerceIn(0, units.size - 1)])
        }
}
