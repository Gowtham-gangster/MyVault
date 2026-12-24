package com.myvault.personal.domain.model

/**
 * Represents the ACTUAL FILE FORMAT (e.g. PDF, DOC, DOCX, JPG, PNG, etc.),
 * NOT personal document types or categories.
 */
enum class DocumentType(val displayName: String, val extension: String) {
    PDF("PDF", "pdf"),
    JPG("JPG", "jpg"),
    JPEG("JPEG", "jpeg"),
    PNG("PNG", "png"),
    WEBP("WEBP", "webp"),
    DOC("DOC", "doc"),
    DOCX("DOCX", "docx"),
    PPT("PPT", "ppt"),
    PPTX("PPTX", "pptx"),
    XLS("XLS", "xls"),
    XLSX("XLSX", "xlsx"),
    TXT("TXT", "txt"),
    MP3("MP3", "mp3"),
    MP4("MP4", "mp4"),
    ZIP("ZIP", "zip"),
    OTHER("OTHER", "");

    companion object {
        fun detect(fileName: String, mimeType: String): DocumentType {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val mime = mimeType.lowercase()

            return when {
                ext == "pdf" || mime == "application/pdf" -> PDF
                ext == "docx" || mime == "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> DOCX
                ext == "doc" || mime == "application/msword" -> DOC
                ext == "pptx" || mime == "application/vnd.openxmlformats-officedocument.presentationml.presentation" -> PPTX
                ext == "ppt" || mime == "application/vnd.ms-powerpoint" -> PPT
                ext == "xlsx" || mime == "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" -> XLSX
                ext == "xls" || mime == "application/vnd.ms-excel" -> XLS
                ext == "png" || mime == "image/png" -> PNG
                ext == "webp" || mime == "image/webp" -> WEBP
                ext == "jpg" || mime == "image/jpeg" || mime == "image/jpg" -> JPG
                ext == "jpeg" -> JPEG
                ext == "heic" || mime == "image/heic" -> JPG
                ext == "heif" || mime == "image/heif" -> JPG
                ext == "gif" || mime == "image/gif" -> JPG
                ext == "bmp" || mime == "image/bmp" -> JPG
                ext == "mp3" || mime.startsWith("audio/") -> MP3
                ext == "mp4" || mime.startsWith("video/") -> MP4
                ext == "txt" || mime == "text/plain" -> TXT
                ext == "zip" || mime == "application/zip" -> ZIP
                mime.startsWith("image/") -> JPG
                else -> OTHER
            }
        }

        fun fromString(value: String): DocumentType {
            val upper = value.uppercase().trim()
            return when (upper) {
                "PDF", "PDF_DOC" -> PDF
                "JPG", "PHOTO" -> JPG
                "JPEG" -> JPEG
                "PNG" -> PNG
                "WEBP" -> WEBP
                "DOC" -> DOC
                "DOCX" -> DOCX
                "PPT" -> PPT
                "PPTX" -> PPTX
                "XLS" -> XLS
                "XLSX" -> XLSX
                "TXT" -> TXT
                "MP3" -> MP3
                "MP4" -> MP4
                "ZIP" -> ZIP
                "OTHER", "OTHER_DOC", "OTHER_WORK" -> OTHER
                // Graceful mapping for previously saved records
                "AADHAAR", "PAN", "VOTER_ID", "DRIVING_LICENCE", "PASSPORT",
                "COLLEGE_ID", "MARKSHEET", "CERTIFICATE", "ACADEMIC_DOC",
                "BANK_DOC", "INSURANCE", "TAX_DOC", "FINANCIAL_DOC",
                "RC", "PUC", "VEHICLE_INSURANCE", "EMPLOYEE_ID", "OFFER_LETTER",
                "EXPERIENCE_LETTER", "RESUME", "PERSONAL_DOC", "RECEIPT" -> PDF
                else -> entries.firstOrNull { it.name.equals(upper, ignoreCase = true) } ?: OTHER
            }
        }
    }
}
