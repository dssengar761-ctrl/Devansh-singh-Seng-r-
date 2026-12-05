package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Story
import com.example.data.model.Video
import com.example.data.model.VideoVisibility
import com.example.data.util.MediaUtils
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

@Composable
fun ChillHubLogoMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Canvas(modifier = Modifier.size(32.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = ChillCrimson,
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f)
            )
            drawCircle(
                color = ChillWhite.copy(alpha = 0.85f),
                radius = w * 0.34f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = w * 0.08f)
            )
            val tri = Path().apply {
                moveTo(w * 0.40f, h * 0.32f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.40f, h * 0.68f)
                close()
            }
            drawPath(tri, color = ChillWhite)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "CHILL",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ChillWhite
            )
            Text(
                text = "HUB",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ChillCrimson,
                modifier = Modifier.padding(start = 3.dp)
            )
        }
    }
}

@Composable
fun ChillMediaImage(
    source: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    @DrawableRes fallbackRes: Int? = null
) {
    val trimmed = source?.trim().orEmpty()
    if (trimmed.startsWith("data:image/", ignoreCase = true)) {
        val bitmap = remember(trimmed) {
            runCatching {
                val base64Part = trimmed.substringAfter("base64,", "")
                if (base64Part.isBlank()) null
                else {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
            return
        }
    }

    if (trimmed.isNotBlank()) {
        AsyncImage(
            model = trimmed,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else if (fallbackRes != null) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(ChillSurfaceElevated, ChillBlack)
                )
            )
        )
    }
}

@Composable
fun ChillAvatar(
    imageSource: String?,
    name: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    if (!imageSource.isNullOrBlank()) {
        ChillMediaImage(
            source = imageSource,
            contentDescription = "$name avatar",
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, ChillOutline, CircleShape)
        )
    } else {
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(ChillCrimson, Color(0xFF7B1020))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ChillWhite
            )
        }
    }
}

@Composable
fun VideoFeedCard(
    video: Video,
    onVideoClick: () -> Unit,
    onChannelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onVideoClick)
            .testTag("video_card_${video.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ChillSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(ChillSurfaceElevated)
            ) {
                ChillMediaImage(
                    source = video.thumbnailData,
                    contentDescription = video.title,
                    modifier = Modifier.fillMaxSize(),
                    fallbackRes = R.drawable.img_channel_banner_default_1796488223238
                )

                // Top-left category / visibility chip
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = ChillBlack.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = video.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChillWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (video.visibilityEnum != VideoVisibility.PUBLIC) {
                        Surface(
                            color = ChillCrimson.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (video.visibilityEnum == VideoVisibility.PRIVATE) {
                                        Icons.Default.Lock
                                    } else {
                                        Icons.Default.VisibilityOff
                                    },
                                    contentDescription = video.visibilityEnum.label,
                                    tint = ChillWhite,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = video.visibilityEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChillWhite
                                )
                            }
                        }
                    }
                }

                // Bottom-right duration pill
                Surface(
                    color = ChillBlack.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (video.durationSeconds > 0L) {
                            MediaUtils.formatDuration(video.durationSeconds)
                        } else {
                            "HD"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ChillWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                ChillAvatar(
                    imageSource = video.channelLogo,
                    name = video.channelName,
                    size = 42.dp,
                    modifier = Modifier
                        .clickable(onClick = onChannelClick)
                        .testTag("video_channel_avatar_${video.id}")
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChillWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${video.channelName}  •  ${MediaUtils.formatCount(video.viewsCount)} views  •  ${
                            MediaUtils.formatRelativeTime(video.createdAt)
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChillMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ShortShelfCard(
    video: Video,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(142.dp)
            .height(232.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(ChillSurfaceElevated)
            .border(1.dp, ChillOutline, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("short_shelf_card_${video.id}")
    ) {
        ChillMediaImage(
            source = video.thumbnailData,
            contentDescription = video.title,
            modifier = Modifier.fillMaxSize(),
            fallbackRes = R.drawable.img_channel_banner_default_1796488223238
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            ChillBlack.copy(alpha = 0.35f),
                            ChillBlack.copy(alpha = 0.92f)
                        )
                    )
                )
        )
        Surface(
            color = ChillCrimson,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Short",
                    tint = ChillWhite,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "SHORT",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChillWhite
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = video.title,
                style = MaterialTheme.typography.labelLarge,
                color = ChillWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = ChillCrimson,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${MediaUtils.formatCount(video.viewsCount)} views",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChillMuted
                )
            }
        }
    }
}

@Composable
fun StoryBubbleItem(
    story: Story,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(74.dp)
            .clickable(onClick = onClick)
            .testTag("story_bubble_${story.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(ChillCrimson, ChillWhite, ChillCrimson)
                    )
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(ChillBlack)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            ChillAvatar(
                imageSource = story.authorAvatar,
                name = story.authorName,
                size = 56.dp
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = story.authorName,
            style = MaterialTheme.typography.labelMedium,
            color = ChillWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AddStoryBubbleItem(
    avatarData: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(74.dp)
            .clickable(onClick = onClick)
            .testTag("add_story_button"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(66.dp),
            contentAlignment = Alignment.Center
        ) {
            ChillAvatar(
                imageSource = avatarData,
                name = "You",
                size = 58.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(ChillCrimson)
                    .border(2.dp, ChillBlack, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Story",
                    tint = ChillWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your Story",
            style = MaterialTheme.typography.labelMedium,
            color = ChillMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
