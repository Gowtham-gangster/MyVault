package com.myvault.personal.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Welcome : Screen("welcome")
    data object SetupPin : Screen("setup_pin")
    data object PinLock : Screen("pin_lock")
    data object Home : Screen("home")
    data object Categories : Screen("categories")
    data object Photos : Screen("photos")
    data object Documents : Screen("documents")
    data object Favorites : Screen("favorites")
    data object Notes : Screen("notes")
    data object NoteEditor : Screen("note_editor/{noteId}") {
        fun createRoute(noteId: String = "new") = "note_editor/$noteId"
    }
    data object AddDocument : Screen("add_document")
    data object Settings : Screen("settings")

    data object CategoryDocuments : Screen("category_documents/{categoryId}") {
        fun createRoute(categoryId: String) = "category_documents/$categoryId"
    }

    data object DocumentViewer : Screen("document_viewer/{documentId}") {
        fun createRoute(documentId: String) = "document_viewer/$documentId"
    }

    data object DocumentDetails : Screen("document_details/{documentId}") {
        fun createRoute(documentId: String) = "document_details/$documentId"
    }
}
