package com.fitcast.cuacagaya.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import coil.compose.AsyncImage
import com.fitcast.cuacagaya.data.local.entity.WardrobeItemEntity
import java.io.File

fun parseGarmentColor(hex: String?, fallback: Color = Color(0xFF475569)): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(hex.toColorInt()) }.getOrDefault(fallback)
}

@Composable
fun GarmentVisualImage(
    item: WardrobeItemEntity?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    preferThumbnail: Boolean = false
) {
    val localFile = remember(item?.imagePath, item?.thumbnailPath, preferThumbnail) {
        val preferred = if (preferThumbnail && !item?.thumbnailPath.isNullOrBlank()) {
            item.thumbnailPath
        } else {
            item?.imagePath.orEmpty()
        }
        val fallback = item?.imagePath.orEmpty()
        File(preferred).takeIf { preferred.isNotBlank() && it.exists() }
            ?: File(fallback).takeIf { fallback.isNotBlank() && it.exists() }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        if (localFile != null) {
            AsyncImage(
                model = localFile,
                contentDescription = item?.name,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Checkroom,
                contentDescription = item?.name,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
