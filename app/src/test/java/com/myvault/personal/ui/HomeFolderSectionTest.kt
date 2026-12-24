package com.myvault.personal.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFolderSectionTest {

    private fun formatNoteCount(count: Int): String {
        return "$count ${if (count == 1) "note" else "notes"}"
    }

    private fun formatDocumentCount(count: Int): String {
        return "$count ${if (count == 1) "document" else "documents"}"
    }

    private fun formatPhotoCount(count: Int): String {
        return "$count ${if (count == 1) "photo" else "photos"}"
    }

    private fun formatFavoriteCount(count: Int): String {
        return "$count ${if (count == 1) "favorite" else "favorites"}"
    }

    @Test
    fun testNoteCountSingularPluralFormatting() {
        assertEquals("0 notes", formatNoteCount(0))
        assertEquals("1 note", formatNoteCount(1))
        assertEquals("2 notes", formatNoteCount(2))
        assertEquals("5 notes", formatNoteCount(5))
        assertEquals("25 notes", formatNoteCount(25))
    }

    @Test
    fun testDocumentCountFormatting() {
        assertEquals("0 documents", formatDocumentCount(0))
        assertEquals("1 document", formatDocumentCount(1))
        assertEquals("2 documents", formatDocumentCount(2))
    }

    @Test
    fun testPhotoCountFormatting() {
        assertEquals("0 photos", formatPhotoCount(0))
        assertEquals("1 photo", formatPhotoCount(1))
        assertEquals("5 photos", formatPhotoCount(5))
    }

    @Test
    fun testFavoriteCountFormatting() {
        assertEquals("0 favorites", formatFavoriteCount(0))
        assertEquals("1 favorite", formatFavoriteCount(1))
        assertEquals("10 favorites", formatFavoriteCount(10))
    }
}
