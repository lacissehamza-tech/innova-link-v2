package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.RemoteUiConfig
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage

enum class SyncChipStatus {
    SYNCED,
    SYNCING,
    OFFLINE_CACHE,
    ERROR
}

@Composable
fun SyncStatusChip(
    status: SyncChipStatus,
    modifier: Modifier = Modifier,
    customLabel: String? = null,
    onRetry: (() -> Unit)? = null
) {
    val language = LocalAppLanguage.current
    val isDark = LocalIsDarkTheme.current

    val defaultLabel = when (status) {
        SyncChipStatus.SYNCED -> when (language) {
            AppLanguage.AR -> "متزامن"
            AppLanguage.FR -> "Synchronisé"
            AppLanguage.EN -> "Synced"
        }
        SyncChipStatus.SYNCING -> when (language) {
            AppLanguage.AR -> "جاري المزامنة..."
            AppLanguage.FR -> "Synchronisation..."
            AppLanguage.EN -> "Syncing..."
        }
        SyncChipStatus.OFFLINE_CACHE -> when (language) {
            AppLanguage.AR -> "نسخة محلية"
            AppLanguage.FR -> "Mode local"
            AppLanguage.EN -> "Cached offline"
        }
        SyncChipStatus.ERROR -> when (language) {
            AppLanguage.AR -> "تعذّر التحديث"
            AppLanguage.FR -> "Échec synchro"
            AppLanguage.EN -> "Sync issue"
        }
    }

    val accent = when (status) {
        SyncChipStatus.SYNCED -> EmeraldSuccess
        SyncChipStatus.SYNCING -> MaterialTheme.colorScheme.primary
        SyncChipStatus.OFFLINE_CACHE -> AmberWarning
        SyncChipStatus.ERROR -> RoseError
    }

    val icon = when (status) {
        SyncChipStatus.SYNCED -> Icons.Filled.CloudDone
        SyncChipStatus.SYNCING -> Icons.Filled.Sync
        SyncChipStatus.OFFLINE_CACHE -> Icons.Filled.CloudOff
        SyncChipStatus.ERROR -> Icons.Filled.ErrorOutline
    }

    val bgColor = accent.copy(alpha = if (isDark) 0.18f else 0.11f)
    val label = customLabel?.takeIf { it.isNotBlank() } ?: defaultLabel

    val clickableModifier = if (onRetry != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onRetry)
    } else Modifier

    Surface(
        modifier = modifier
            .then(clickableModifier)
            .testTag("sync_status_chip"),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) Color.White else BrandBlack,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onRetry != null && (status == SyncChipStatus.OFFLINE_CACHE || status == SyncChipStatus.ERROR)) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = if (isDark) Color(0xFF212E3C) else Color(0xFFE3E7EE)
    val highlightColor = if (isDark) Color(0xFF2E4054) else Color(0xFFF3F6FA)

    val transition = rememberInfiniteTransition(label = "shimmer_skeleton")
    val progress by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val brush = Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(progress * 420f, 0f),
        end = Offset(progress * 420f + 260f, 120f)
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun FeedPostSkeleton(modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("feed_post_skeleton"),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShimmerBox(modifier = Modifier.size(44.dp), cornerRadius = 22.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(13.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.30f).height(10.dp))
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp))
        Spacer(modifier = Modifier.height(6.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(12.dp))
        Spacer(modifier = Modifier.height(6.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.65f).height(12.dp))
        Spacer(modifier = Modifier.height(12.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(156.dp), cornerRadius = 14.dp)
    }
}

@Composable
fun ProfileSkeleton(modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_skeleton"),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(0.dp)
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(126.dp), cornerRadius = 0.dp)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(modifier = Modifier.size(72.dp), cornerRadius = 36.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(16.dp))
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.35f).height(12.dp))
                }
            }
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(12.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerBox(modifier = Modifier.weight(1f).height(38.dp), cornerRadius = 12.dp)
                ShimmerBox(modifier = Modifier.weight(1f).height(38.dp), cornerRadius = 12.dp)
            }
        }
    }
}

/**
 * Facebook-style responsive multi-image grid supporting 1, 2, 3, and 4+ photos with "+N" overlay.
 * Filters strictly to safe HTTPS image URLs.
 */
@Composable
fun MultiImageGrid(
    imageUrls: List<String>,
    contentDescriptionBase: String,
    modifier: Modifier = Modifier,
    onImageClick: (String) -> Unit
) {
    val safeUrls = imageUrls.filter { RemoteUiConfig.isSafeHttpsUrl(it) }.distinct()
    if (safeUrls.isEmpty()) return

    val corner = RoundedCornerShape(14.dp)
    val gap = 4.dp

    when (safeUrls.size) {
        1 -> {
            AsyncImage(
                model = safeUrls[0],
                contentDescription = contentDescriptionBase,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(corner)
                    .clickable { onImageClick(safeUrls[0]) }
            )
        }
        2 -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(corner),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                safeUrls.forEach { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = contentDescriptionBase,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(url) }
                    )
                }
            }
        }
        3 -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(corner),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                AsyncImage(
                    model = safeUrls[0],
                    contentDescription = contentDescriptionBase,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .clickable { onImageClick(safeUrls[0]) }
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    safeUrls.subList(1, 3).forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = contentDescriptionBase,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable { onImageClick(url) }
                        )
                    }
                }
            }
        }
        else -> {
            val extraCount = safeUrls.size - 4
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .height(232.dp)
                    .clip(corner),
                verticalArrangement = Arrangement.spacedBy(gap)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    safeUrls.subList(0, 2).forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = contentDescriptionBase,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onImageClick(url) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    AsyncImage(
                        model = safeUrls[2],
                        contentDescription = contentDescriptionBase,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(safeUrls[2]) }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onImageClick(safeUrls[3]) },
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = safeUrls[3],
                            contentDescription = contentDescriptionBase,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (extraCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.52f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun parsePostImageUrls(rawImageUrl: String): List<String> {
    if (rawImageUrl.isBlank()) return emptyList()
    return rawImageUrl
        .split('|', ',', '\n')
        .map { it.trim() }
        .filter { RemoteUiConfig.isSafeHttpsUrl(it) }
}
