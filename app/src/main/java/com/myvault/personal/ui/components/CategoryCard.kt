package com.myvault.personal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.myvault.personal.domain.model.Category

fun getCategoryIcon(iconName: String): ImageVector {
    return when (iconName) {
        "badge" -> Icons.Default.Badge
        "school" -> Icons.Default.School
        "account_balance" -> Icons.Default.AccountBalance
        "directions_car" -> Icons.Default.DirectionsCar
        "person" -> Icons.Default.Person
        "folder" -> Icons.Default.Folder
        else -> Icons.Default.Folder
    }
}

/**
 * Authentic file-manager folder icon:
 * A rich folder silhouette with a crisp category emblem badge.
 */
@Composable
fun FolderCategoryIcon(
    iconName: String,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val emblem = getCategoryIcon(iconName)
    val folderColor = when (iconName) {
        "badge" -> Color(0xFF1976D2)           // Identity (Blue)
        "school" -> Color(0xFF7B1FA2)          // Education (Purple)
        "account_balance" -> Color(0xFF2E7D32) // Banking & Finance (Green)
        "directions_car" -> Color(0xFFE64A19)  // Vehicle (Deep Orange)
        "person" -> Color(0xFF00796B)          // Personal (Teal)
        else -> Color(0xFFFFA000)              // Other (Warm Amber)
    }

    FolderEmblemIcon(
        emblem = emblem,
        folderColor = folderColor,
        modifier = modifier,
        size = size
    )
}

/**
 * Authentic file-manager folder icon with custom emblem:
 * A rich folder silhouette with a crisp embedded emblem badge.
 */
@Composable
fun FolderEmblemIcon(
    emblem: ImageVector,
    folderColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Base folder shape
        Icon(
            imageVector = Icons.Default.Folder,
            contentDescription = null,
            tint = folderColor.copy(alpha = 0.9f),
            modifier = Modifier.size(size)
        )

        // Embedded emblem badge
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
                .size((size.value * 0.44f).dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = emblem,
                contentDescription = null,
                tint = folderColor,
                modifier = Modifier.size((size.value * 0.32f).dp)
            )
        }
    }
}

/**
 * Reusable folder-style collection tile for dashboard sections.
 */
@Composable
fun DashboardFolderCard(
    title: String,
    itemCountText: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.Start
        ) {
            icon()

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = itemCountText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CategoryCard(
    category: Category,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DashboardFolderCard(
        title = category.name,
        itemCountText = "${category.documentCount} ${if (category.documentCount == 1) "document" else "documents"}",
        icon = {
            FolderCategoryIcon(
                iconName = category.iconName,
                size = 36.dp
            )
        },
        onClick = onClick,
        modifier = modifier
    )
}
