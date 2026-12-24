package com.myvault.personal.ui.screens.photos

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.myvault.personal.utils.TakePictureWithUriContract
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.myvault.personal.domain.model.Document
import com.myvault.personal.ui.components.EmptyStateView
import com.myvault.personal.ui.components.LocalThumbnailImage
import com.myvault.personal.ui.theme.AccentGold
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosScreen(
    viewModel: PhotosViewModel,
    onPhotoClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val photos by viewModel.photos.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()

    val sessionManager = com.myvault.personal.MyVaultApp.instance.sessionManager

    // Pick Photo from Gallery (Modern PickVisualMedia with automatic backward-compatible fallback)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        sessionManager.markPickerReturned()
        uri?.let {
            viewModel.importPhoto(context, it) { success, err ->
                if (!success) {
                    scope.launch { snackbarHostState.showSnackbar(err ?: "Import failed") }
                }
            }
        }
    }

    // Camera Capture — using ClipData-enabled contract and viewModel.currentCameraFile
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = TakePictureWithUriContract()
    ) { success: Boolean ->
        sessionManager.markPickerReturned()
        val captured = viewModel.currentCameraFile
        if (success && captured != null && captured.exists() && captured.length() > 0L) {
            viewModel.importCapturedPhoto(context, captured) { ok, err ->
                if (!ok) {
                    scope.launch { snackbarHostState.showSnackbar(err ?: "Capture failed") }
                }
            }
        } else {
            // User cancelled or capture produced no file — clean up
            captured?.let { runCatching { it.delete() } }
            viewModel.currentCameraFile = null
        }
    }

    fun startCameraCapture() {
        try {
            val cameraDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
            val temp = File(cameraDir, "camera_${System.currentTimeMillis()}.jpg")
            if (!temp.exists()) {
                temp.createNewFile()
            }
            viewModel.currentCameraFile = temp
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", temp)

            sessionManager.markPickerLaunched()
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            sessionManager.markPickerReturned()
            viewModel.currentCameraFile = null
            scope.launch {
                snackbarHostState.showSnackbar("Unable to launch camera on this device.")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        sessionManager.markPickerReturned()
        if (isGranted) {
            startCameraCapture()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Camera permission is required to capture photos.")
            }
        }
    }

    fun launchCamera() {
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startCameraCapture()
        } else {
            sessionManager.markPickerLaunched()
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Photos & Media",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        sessionManager.markPickerLaunched()
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = "Import Photo")
                    }
                    IconButton(onClick = { launchCamera() }) {
                        Icon(imageVector = Icons.Default.CameraAlt, contentDescription = "Take Photo")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (photos.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.Photo,
                    title = "No photos stored",
                    description = "Securely capture or import personal photos into your encrypted vault.",
                    actionButtonText = "Choose Photo",
                    onActionClick = {
                        sessionManager.markPickerLaunched()
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(photos, key = { it.id }) { photo ->
                        PhotoGridItem(
                            photo = photo,
                            onClick = { onPhotoClick(photo.id) }
                        )
                    }
                }
            }

            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun PhotoGridItem(
    photo: Document,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        val thumbPath = photo.thumbnailPath
        if (thumbPath != null && File(thumbPath).exists()) {
            LocalThumbnailImage(
                file = File(thumbPath),
                contentDescription = photo.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Photo,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (photo.isFavorite) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Favorite",
                tint = AccentGold,
                modifier = Modifier
                    .size(20.dp)
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            )
        }
    }
}
