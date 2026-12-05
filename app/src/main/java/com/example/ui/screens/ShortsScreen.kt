package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.Channel
import com.example.data.model.Comment
import com.example.data.model.Subscription
import com.example.data.model.Video
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.components.ChillMediaImage
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite
import kotlinx.coroutines.flow.Flow

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortsScreen(
    shorts: List<Video>,
    initialIndex: Int,
    currentUserId: String,
    channels: List<Channel>,
    subscriptions: List<Subscription>,
    resolvePlayableUri: suspend (Context, Video) -> Uri?,
    observeComments: (Video) -> Flow<List<Comment>>,
    onShortViewed: (Video) -> Unit,
    onLikeShort: (Video) -> Unit,
    onAddComment: (Video, String) -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    onChannelClick: (String) -> Unit,
    onUploadShortClick: () -> Unit,
    isGuest: Boolean = false,
    onRequireSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (shorts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ChillBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = ChillCrimson,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "No Shorts & Reels Yet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChillWhite
                )
                Text(
                    text = "Swipeable vertical Reels live here. Upload a vertical clip to start the stream!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChillMuted
                )
                Button(
                    onClick = onUploadShortClick,
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("shorts_empty_upload")
                ) {
                    Text("Create a Short", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val safeStart = initialIndex.coerceIn(0, (shorts.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { shorts.size })
    var isMuted by remember { mutableStateOf(false) }
    var commentsTarget by remember { mutableStateOf<Video?>(null) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    val activeVideo = shorts.getOrNull(pagerState.currentPage)
    LaunchedEffect(activeVideo?.id) {
        val vid = activeVideo ?: return@LaunchedEffect
        onShortViewed(vid)
        val uri = resolvePlayableUri(context, vid)
        if (uri != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.volume = if (isMuted) 0f else 1f
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.stop()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val video = shorts[page]
            val isActive = page == pagerState.currentPage
            var pausedByTap by remember(video.id) { mutableStateOf(false) }
            val creatorChannel = channels.firstOrNull { it.id == video.channelId }
            val isSubscribed = subscriptions.any { it.channelId == video.channelId }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (isActive) {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                pausedByTap = true
                            } else {
                                exoPlayer.play()
                                pausedByTap = false
                            }
                        }
                    }
            ) {
                if (isActive) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                player = exoPlayer
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { pv ->
                            if (pv.player !== exoPlayer) pv.player = exoPlayer
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    ChillMediaImage(
                        source = video.thumbnailData,
                        contentDescription = video.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle bottom readability gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ChillBlack.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    ChillBlack.copy(alpha = 0.85f)
                                )
                            )
                        )
                )

                if (pausedByTap) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ChillBlack.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Paused",
                            tint = ChillWhite,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                // Top Row: Shorts tag + Mute + Views counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ChillCrimson,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = ChillWhite, modifier = Modifier.size(16.dp))
                            Text("SHORTS", style = MaterialTheme.typography.labelLarge, color = ChillWhite)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = ChillBlack.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = ChillWhite, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${MediaUtils.formatCount(video.viewsCount)} views",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChillWhite
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else 1f
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ChillBlack.copy(alpha = 0.55f))
                                .testTag("short_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Toggle audio",
                                tint = ChillWhite
                            )
                        }
                    }
                }

                // Right-side Action Column
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ShortActionButton(
                        icon = Icons.Default.Favorite,
                        label = MediaUtils.formatCount(video.likesCount),
                        tint = ChillCrimson,
                        testTag = "short_like_${video.id}",
                        onClick = { if (isGuest) onRequireSignIn() else onLikeShort(video) }
                    )
                    ShortActionButton(
                        icon = Icons.AutoMirrored.Filled.Comment,
                        label = MediaUtils.formatCount(video.commentsCount),
                        tint = ChillWhite,
                        testTag = "short_comment_${video.id}",
                        onClick = { commentsTarget = video }
                    )
                    ShortActionButton(
                        icon = Icons.Default.Share,
                        label = "Share",
                        tint = ChillWhite,
                        testTag = "short_share_${video.id}",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out \"${video.title}\" Short on Chill Hub!")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Short"))
                        }
                    )
                    ShortActionButton(
                        icon = if (pausedByTap) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = if (pausedByTap) "Play" else "Pause",
                        tint = ChillWhite,
                        testTag = "short_play_pause_${video.id}",
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                pausedByTap = true
                            } else {
                                exoPlayer.play()
                                pausedByTap = false
                            }
                        }
                    )
                }

                // Bottom-left Creator Info & Title
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 88.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChillAvatar(
                            imageSource = video.channelLogo,
                            name = video.channelName,
                            size = 40.dp,
                            modifier = Modifier.clickable { onChannelClick(video.channelId) }
                        )
                        Text(
                            text = "@${video.channelHandle}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChillWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onChannelClick(video.channelId) }
                        )
                        if (creatorChannel != null && creatorChannel.ownerId != currentUserId) {
                            Surface(
                                color = if (isSubscribed) ChillSurfaceElevated else ChillCrimson,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { if (isGuest) onRequireSignIn() else onToggleSubscribe(creatorChannel) }
                                    .testTag("short_subscribe_${video.id}")
                            ) {
                                Text(
                                    text = if (isSubscribed) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChillWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = ChillWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (video.description.isNotBlank()) {
                        Text(
                            text = video.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillWhite.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Comments Bottom Sheet
        commentsTarget?.let { targetVideo ->
            val comments by remember(targetVideo.id) { observeComments(targetVideo) }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            var draft by remember { mutableStateOf("") }

            ModalBottomSheet(
                onDismissRequest = { commentsTarget = null },
                containerColor = ChillSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Comments (${comments.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChillWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { if (!isGuest) draft = it },
                            readOnly = isGuest,
                            placeholder = {
                                Text(
                                    if (isGuest) "Sign in to add a comment..." else "Add a comment...",
                                    color = ChillMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChillCrimson,
                                unfocusedBorderColor = ChillOutline,
                                focusedTextColor = ChillWhite,
                                unfocusedTextColor = ChillWhite
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (isGuest) {
                                    onRequireSignIn()
                                } else if (draft.isNotBlank()) {
                                    onAddComment(targetVideo, draft)
                                    draft = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ChillCrimson)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ChillWhite)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(comments, key = { it.id }) { c ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ChillAvatar(c.authorAvatar, c.authorName, size = 32.dp)
                                Column {
                                    Text(
                                        "${c.authorName} • ${MediaUtils.formatRelativeTime(c.createdAt)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChillMuted
                                    )
                                    Text(c.text, style = MaterialTheme.typography.bodyMedium, color = ChillWhite)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ChillBlack.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = ChillWhite)
    }
}
