package com.myvault.personal.data

import com.myvault.personal.domain.model.Category
import com.myvault.personal.domain.model.Document
import com.myvault.personal.domain.model.DocumentType
import com.myvault.personal.utils.FileUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentDomainTest {

    @Test
    fun testDocumentMimeTypeHelpers() {
        val pdfDoc = Document(
            id = "1",
            name = "Aadhaar Card",
            categoryId = "cat_identity",
            categoryName = "Identity",
            fileName = "aadhaar.pdf",
            filePath = "/path/to/aadhaar.pdf.enc",
            thumbnailPath = null,
            mimeType = "application/pdf",
            fileSize = 1024 * 500, // 500 KB
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.PDF
        )

        assertTrue(pdfDoc.isPdf)
        assertFalse(pdfDoc.isImage)
        assertTrue(pdfDoc.isDocument)
        assertTrue(pdfDoc.formattedFileSize.contains("KB"))

        val imageDoc = Document(
            id = "2",
            name = "PAN Card Photo",
            categoryId = "cat_identity",
            categoryName = "Identity",
            fileName = "pan.jpg",
            filePath = "/path/to/pan.jpg.enc",
            thumbnailPath = null,
            mimeType = "image/jpeg",
            fileSize = 1024 * 1024 * 2, // 2 MB
            createdAt = 2000L,
            updatedAt = 2000L,
            documentType = DocumentType.JPG
        )

        assertFalse(imageDoc.isPdf)
        assertTrue(imageDoc.isImage)
        assertFalse(imageDoc.isDocument)
        assertTrue(imageDoc.formattedFileSize.contains("MB"))

        // Test other image extensions
        listOf("photo.png", "img.webp", "pic.heic", "pic.heif", "anim.gif", "scan.bmp").forEach { imgName ->
            val doc = Document(
                id = "img_$imgName",
                name = "Test Image",
                categoryId = "cat_identity",
                fileName = imgName,
                filePath = "/path/$imgName.enc",
                mimeType = "application/octet-stream",
                fileSize = 1024,
                createdAt = 1000L,
                updatedAt = 1000L
            )
            assertTrue("Expected $imgName to be classified as image", doc.isImage)
            assertFalse("Expected $imgName to NOT be classified as document", doc.isDocument)
        }
    }

    @Test
    fun testDocumentTypeAutoDetection() {
        assertEquals(DocumentType.PDF, DocumentType.detect("document.pdf", "application/pdf"))
        assertEquals(DocumentType.DOCX, DocumentType.detect("resume.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        assertEquals(DocumentType.DOC, DocumentType.detect("resume.doc", "application/msword"))
        assertEquals(DocumentType.XLSX, DocumentType.detect("data.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        assertEquals(DocumentType.PPTX, DocumentType.detect("slides.pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"))
        assertEquals(DocumentType.JPG, DocumentType.detect("photo.jpg", "image/jpeg"))
        assertEquals(DocumentType.PNG, DocumentType.detect("screenshot.png", "image/png"))
        assertEquals(DocumentType.WEBP, DocumentType.detect("image.webp", "image/webp"))
        assertEquals(DocumentType.JPG, DocumentType.detect("photo.heic", "image/heic"))
        assertEquals(DocumentType.JPG, DocumentType.detect("photo.heif", "image/heif"))
        assertEquals(DocumentType.JPG, DocumentType.detect("image.gif", "image/gif"))
        assertEquals(DocumentType.JPG, DocumentType.detect("graphic.bmp", "image/bmp"))
        assertEquals(DocumentType.MP3, DocumentType.detect("recording.mp3", "audio/mpeg"))
        assertEquals(DocumentType.MP4, DocumentType.detect("video.mp4", "video/mp4"))
        assertEquals(DocumentType.OTHER, DocumentType.detect("unknown.xyz", "application/octet-stream"))
    }

    @Test
    fun testDocumentTypeLegacyResolution() {
        assertEquals(DocumentType.PDF, DocumentType.fromString("PDF"))
        assertEquals(DocumentType.JPG, DocumentType.fromString("JPG"))
        assertEquals(DocumentType.JPG, DocumentType.fromString("PHOTO"))
        assertEquals(DocumentType.OTHER, DocumentType.fromString("OTHER"))
        assertEquals(DocumentType.OTHER, DocumentType.fromString("OTHER_WORK"))
        assertEquals(DocumentType.OTHER, DocumentType.fromString("NON_EXISTENT_FORMAT"))
    }

    @Test
    fun testDefaultCategoriesContainsOtherAndNotWork() {
        val categories = Category.DEFAULT_CATEGORIES
        val categoryNames = categories.map { it.name }
        assertTrue(categoryNames.contains("Other"))
        assertFalse(categoryNames.contains("Work"))

        val otherCategory = categories.first { it.id == Category.ID_OTHER }
        assertEquals("Other", otherCategory.name)
        assertEquals("folder", otherCategory.iconName)
    }

    @Test
    fun testFileUtilsFormatting() {
        assertEquals("0 B", FileUtils.formatFileSize(0))
        assertTrue(FileUtils.formatFileSize(1024).contains("KB"))
        assertTrue(FileUtils.formatFileSize(1024 * 1024).contains("MB"))
    }

    @Test
    fun testFileTypeIconResolver() {
        val pdfSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/pdf", "bill.pdf", DocumentType.PDF)
        assertEquals("PDF", pdfSpec.formatLabel)

        val docxSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "cv.docx", DocumentType.DOCX)
        assertEquals("DOCX", docxSpec.formatLabel)

        val xlsxSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "budget.xlsx", DocumentType.XLSX)
        assertEquals("XLSX", xlsxSpec.formatLabel)

        val pptxSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/vnd.openxmlformats-officedocument.presentationml.presentation", "pitch.pptx", DocumentType.PPTX)
        assertEquals("PPTX", pptxSpec.formatLabel)

        val mp3Spec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("audio/mpeg", "song.mp3", DocumentType.MP3)
        assertEquals("MP3", mp3Spec.formatLabel)

        val mp4Spec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("video/mp4", "clip.mp4", DocumentType.MP4)
        assertEquals("MP4", mp4Spec.formatLabel)

        val zipSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/zip", "archive.zip", DocumentType.ZIP)
        assertEquals("ZIP", zipSpec.formatLabel)

        val txtSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("text/plain", "notes.txt", DocumentType.TXT)
        assertEquals("TXT", txtSpec.formatLabel)

        val unknownSpec = com.myvault.personal.ui.components.FileTypeIconResolver.resolve("application/octet-stream", "data.dat", DocumentType.OTHER)
        assertEquals("FILE", unknownSpec.formatLabel)
    }

    @Test
    fun testExportFileNameResolution() {
        val doc1 = Document(
            id = "1",
            name = "Aadhaar Card",
            categoryId = "cat1",
            fileName = "scan.pdf",
            filePath = "/path/to/scan.pdf.enc",
            mimeType = "application/pdf",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.PDF
        )
        assertEquals("Aadhaar Card.pdf", FileUtils.getExportFileName(doc1))
        assertEquals("application/pdf", FileUtils.getExportMimeType(doc1))

        val doc2 = Document(
            id = "2",
            name = "PAN Card.pdf",
            categoryId = "cat1",
            fileName = "pan.pdf",
            filePath = "/path/to/pan.pdf.enc",
            mimeType = "application/pdf",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.PDF
        )
        // Should not duplicate extension
        assertEquals("PAN Card.pdf", FileUtils.getExportFileName(doc2))
        assertEquals("application/pdf", FileUtils.getExportMimeType(doc2))

        val doc3 = Document(
            id = "3",
            name = "College ID",
            categoryId = "cat1",
            fileName = "photo.jpg",
            filePath = "/path/to/photo.jpg.enc",
            mimeType = "image/jpeg",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.JPG
        )
        assertEquals("College ID.jpg", FileUtils.getExportFileName(doc3))
        assertEquals("image/jpeg", FileUtils.getExportMimeType(doc3))

        val doc4 = Document(
            id = "4",
            name = "Resume",
            categoryId = "cat1",
            fileName = "cv.docx",
            filePath = "/path/to/cv.docx.enc",
            mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.DOCX
        )
        assertEquals("Resume.docx", FileUtils.getExportFileName(doc4))
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", FileUtils.getExportMimeType(doc4))

        val doc5 = Document(
            id = "5",
            name = "Certificate",
            categoryId = "cat1",
            fileName = "cert.pptx",
            filePath = "/path/to/cert.pptx.enc",
            mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.PPTX
        )
        assertEquals("Certificate.pptx", FileUtils.getExportFileName(doc5))
        assertEquals("application/vnd.openxmlformats-officedocument.presentationml.presentation", FileUtils.getExportMimeType(doc5))

        val doc6 = Document(
            id = "6",
            name = "Marksheet",
            categoryId = "cat1",
            fileName = "marks.xlsx",
            filePath = "/path/to/marks.xlsx.enc",
            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.XLSX
        )
        assertEquals("Marksheet.xlsx", FileUtils.getExportFileName(doc6))
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", FileUtils.getExportMimeType(doc6))

        val doc7 = Document(
            id = "7",
            name = "Profile Photo",
            categoryId = "cat1",
            fileName = "avatar.webp",
            filePath = "/path/to/avatar.webp.enc",
            mimeType = "image/webp",
            fileSize = 1000L,
            createdAt = 1000L,
            updatedAt = 1000L,
            documentType = DocumentType.WEBP
        )
        assertEquals("Profile Photo.webp", FileUtils.getExportFileName(doc7))
        assertEquals("image/webp", FileUtils.getExportMimeType(doc7))
    }

    @Test
    fun testFavoritesPreviewLogic() {
        val docs = listOf(
            Document(id = "E", name = "Doc E", categoryId = "c1", fileName = "e.pdf", filePath = "", mimeType = "application/pdf", fileSize = 10, createdAt = 1000, updatedAt = 1000, isFavorite = false),
            Document(id = "D", name = "Doc D", categoryId = "c1", fileName = "d.pdf", filePath = "", mimeType = "application/pdf", fileSize = 10, createdAt = 2000, updatedAt = 2000, isFavorite = true),
            Document(id = "C", name = "Doc C", categoryId = "c1", fileName = "c.pdf", filePath = "", mimeType = "application/pdf", fileSize = 10, createdAt = 3000, updatedAt = 3000, isFavorite = true),
            Document(id = "B", name = "Doc B", categoryId = "c1", fileName = "b.pdf", filePath = "", mimeType = "application/pdf", fileSize = 10, createdAt = 4000, updatedAt = 4000, isFavorite = true),
            Document(id = "A", name = "Doc A", categoryId = "c1", fileName = "a.pdf", filePath = "", mimeType = "application/pdf", fileSize = 10, createdAt = 5000, updatedAt = 5000, isFavorite = true)
        )

        // All favorites
        val allFavorites = docs.filter { it.isFavorite }
        assertEquals(4, allFavorites.size)

        // Dashboard favorites preview: favorite == true, ordered by createdAt DESC, limit 2
        val dashboardFavoritesPreview = docs
            .filter { it.isFavorite }
            .sortedByDescending { it.createdAt }
            .take(2)

        assertEquals(2, dashboardFavoritesPreview.size)
        assertEquals("A", dashboardFavoritesPreview[0].id)
        assertEquals("B", dashboardFavoritesPreview[1].id)

        // Single favorite case
        val singleFavoriteList = listOf(docs[1]) // only D
        val singlePreview = singleFavoriteList
            .filter { it.isFavorite }
            .sortedByDescending { it.createdAt }
            .take(2)
        assertEquals(1, singlePreview.size)
        assertEquals("D", singlePreview[0].id)

        // Zero favorites case
        val zeroFavoritesList = listOf(docs[0]) // only E (not favorite)
        val zeroPreview = zeroFavoritesList
            .filter { it.isFavorite }
            .sortedByDescending { it.createdAt }
            .take(2)
        assertEquals(0, zeroPreview.size)
    }
}
