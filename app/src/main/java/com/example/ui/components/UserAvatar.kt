package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.RoseAccent
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val ProfileAvatarPaletteColors = listOf(
    MintPrimary to Color(0xFF00897B),
    IndigoPrimary to Color(0xFF5C6BC0),
    CoralAccent to AmberTertiary,
    RoseAccent to Color(0xFFAD1457),
    AmberTertiary to Color(0xFFD97706),
)

@Composable
fun UserAvatar(
    avatarPath: String,
    avatarUpdatedAt: Long,
    displayName: String,
    colorIndex: Int,
    size: Dp = 44.dp,
    showEditBadge: Boolean = false,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, avatarPath, avatarUpdatedAt) {
        value = if (avatarPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(avatarPath)
                    if (file.exists() && file.length() > 0L) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else null
                }.getOrNull()
            }
        } else null
    }

    val palette = ProfileAvatarPaletteColors[colorIndex.coerceIn(0, ProfileAvatarPaletteColors.lastIndex)]
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString()

    Box(modifier = modifier.size(size)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap!!,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(palette.first, palette.second),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (initial != null) {
                        Text(
                            text = initial,
                            color = Color.White,
                            fontSize = (size.value * 0.42f).sp,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(size * 0.54f),
                        )
                    }
                }
            }
        }

        if (showEditBadge) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size((size * 0.34f).coerceAtLeast(18.dp)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size((size * 0.19f).coerceAtLeast(10.dp)),
                    )
                }
            }
        }
    }
}
