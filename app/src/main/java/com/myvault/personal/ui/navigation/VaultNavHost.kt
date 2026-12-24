package com.myvault.personal.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.myvault.personal.MyVaultApp
import com.myvault.personal.ui.screens.auth.AuthViewModel
import com.myvault.personal.ui.screens.auth.PinLockScreen
import com.myvault.personal.ui.screens.auth.SetupPinScreen
import com.myvault.personal.ui.screens.auth.WelcomeScreen
import com.myvault.personal.ui.screens.splash.SplashScreen
import com.myvault.personal.ui.screens.category.CategoriesScreen
import com.myvault.personal.ui.screens.category.CategoryDocumentsScreen
import com.myvault.personal.ui.screens.category.CategoryViewModel
import com.myvault.personal.ui.screens.document.AddDocumentScreen
import com.myvault.personal.ui.screens.document.DocumentDetailsScreen
import com.myvault.personal.ui.screens.document.DocumentViewModel
import com.myvault.personal.ui.screens.document.DocumentViewerScreen
import com.myvault.personal.ui.screens.document.AllDocumentsScreen
import com.myvault.personal.ui.screens.document.AllDocumentsViewModel
import com.myvault.personal.ui.screens.document.FavoritesScreen
import com.myvault.personal.ui.screens.document.FavoritesViewModel
import com.myvault.personal.ui.screens.home.HomeScreen
import com.myvault.personal.ui.screens.home.HomeViewModel
import com.myvault.personal.ui.screens.photos.PhotosScreen
import com.myvault.personal.ui.screens.photos.PhotosViewModel
import com.myvault.personal.ui.screens.settings.SettingsScreen
import com.myvault.personal.ui.screens.settings.SettingsViewModel
import com.myvault.personal.ui.screens.notes.NotesScreen
import com.myvault.personal.ui.screens.notes.NoteEditorScreen

@Composable
fun VaultNavHost(
    navController: NavHostController,
    authViewModel: AuthViewModel = viewModel(),
    homeViewModel: HomeViewModel = viewModel(),
    categoryViewModel: CategoryViewModel = viewModel(),
    photosViewModel: PhotosViewModel = viewModel(),
    documentViewModel: DocumentViewModel = viewModel(),
    allDocumentsViewModel: AllDocumentsViewModel = viewModel(),
    favoritesViewModel: FavoritesViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel()
) {
    val sessionManager = MyVaultApp.instance.sessionManager
    val isUnlocked by sessionManager.isUnlocked.collectAsState()
    val isPinCreated = authViewModel.isPinCreated

    // Reactively navigate to lock screen if session becomes locked (e.g., auto-lock timer fires)
    LaunchedEffect(isUnlocked) {
        if (!isUnlocked && isPinCreated) {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != Screen.PinLock.route && currentRoute != Screen.Splash.route && currentRoute != Screen.Welcome.route && currentRoute != Screen.SetupPin.route) {
                navController.navigate(Screen.PinLock.route) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    val nextRoute = when {
                        !isPinCreated -> Screen.Welcome.route
                        !isUnlocked -> Screen.PinLock.route
                        else -> Screen.Home.route
                    }
                    navController.navigate(nextRoute) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onGetStartedClick = {
                    navController.navigate(Screen.SetupPin.route)
                }
            )
        }

        composable(Screen.SetupPin.route) {
            SetupPinScreen(
                viewModel = authViewModel,
                onSetupComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.PinLock.route) {
            PinLockScreen(
                viewModel = authViewModel,
                onUnlockSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.PinLock.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToCategory = { catId ->
                    navController.navigate(Screen.CategoryDocuments.createRoute(catId))
                },
                onNavigateToAllCategories = {
                    navController.navigate(Screen.Categories.route)
                },
                onNavigateToDocuments = {
                    navController.navigate(Screen.Documents.route)
                },
                onNavigateToPhotos = {
                    navController.navigate(Screen.Photos.route)
                },
                onNavigateToNotes = {
                    navController.navigate(Screen.Notes.route)
                },
                onNavigateToFavorites = {
                    navController.navigate(Screen.Favorites.route)
                },
                onNavigateToDocument = { docId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(docId))
                },
                onNavigateToAddDocument = {
                    navController.navigate(Screen.AddDocument.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onLockApp = {
                    sessionManager.lock()
                    navController.navigate(Screen.PinLock.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Categories.route) {
            CategoriesScreen(
                viewModel = categoryViewModel,
                onCategoryClick = { catId ->
                    navController.navigate(Screen.CategoryDocuments.createRoute(catId))
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.CategoryDocuments.route,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) { backStackEntry ->
            val catId = backStackEntry.arguments?.getString("categoryId") ?: ""
            CategoryDocumentsScreen(
                categoryId = catId,
                viewModel = categoryViewModel,
                onDocumentClick = { docId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(docId))
                },
                onBackClick = { navController.popBackStack() },
                onAddDocumentClick = {
                    navController.navigate(Screen.AddDocument.route)
                }
            )
        }

        composable(Screen.Photos.route) {
            PhotosScreen(
                viewModel = photosViewModel,
                onPhotoClick = { docId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(docId))
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Documents.route) {
            AllDocumentsScreen(
                viewModel = allDocumentsViewModel,
                onDocumentClick = { docId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(docId))
                },
                onBackClick = { navController.popBackStack() },
                onAddDocumentClick = {
                    navController.navigate(Screen.AddDocument.route)
                }
            )
        }

        composable(Screen.Favorites.route) {
            FavoritesScreen(
                viewModel = favoritesViewModel,
                onDocumentClick = { docId ->
                    navController.navigate(Screen.DocumentViewer.createRoute(docId))
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.AddDocument.route) {
            AddDocumentScreen(
                viewModel = documentViewModel,
                onBackClick = { navController.popBackStack() },
                onDocumentAdded = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.DocumentViewer.route,
            arguments = listOf(navArgument("documentId") { type = NavType.StringType })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getString("documentId") ?: ""
            DocumentViewerScreen(
                documentId = docId,
                viewModel = documentViewModel,
                onNavigateToDetails = { id ->
                    navController.navigate(Screen.DocumentDetails.createRoute(id))
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.DocumentDetails.route,
            arguments = listOf(navArgument("documentId") { type = NavType.StringType })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getString("documentId") ?: ""
            DocumentDetailsScreen(
                documentId = docId,
                viewModel = documentViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Notes.route) {
            NotesScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToCreateNote = {
                    navController.navigate(Screen.NoteEditor.createRoute("new"))
                },
                onNavigateToNote = { noteId ->
                    navController.navigate(Screen.NoteEditor.createRoute(noteId))
                }
            )
        }

        composable(
            route = Screen.NoteEditor.route,
            arguments = listOf(navArgument("noteId") { type = NavType.StringType })
        ) { backStackEntry ->
            val noteId = backStackEntry.arguments?.getString("noteId") ?: "new"
            NoteEditorScreen(
                noteId = noteId,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
