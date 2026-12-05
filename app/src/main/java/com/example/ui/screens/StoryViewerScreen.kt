package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.Story
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.components.ChillMediaImage
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

@androidx.annotation.OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerScreen(
    stories: List<Story>,
    initialStoryId: String,
    currentUserId: String,
    onRecordStoryView: (Story) -> Unit,
    observeStoryViews: (String, String) -> Flow<List<StoryView>>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    if (stories.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val startIdx = remember(initialStoryId, stories) {
        stories.indexOfFirst { it.id == initialStoryId }.coerceAtLeast(0)
    }
    var currentIndex by remember { mutableIntStateOf(startIdx) }
    var progress by remember(currentIndex) { mutableFloatStateOf(0f) }
    var showViewersSheet by remember { mutableStateOf(false) }

    val currentStory = stories.getOrNull(currentIndex) ?: run {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(currentStory.id) {
        onRecordStoryView(currentStory)
        progress = 0f
        if (currentStory.mediaTypeEnum == StoryMediaType.VIDEO) {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(currentStory.mediaUrl)))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            while (true) {
                val dur = exoPlayer.duration.coerceAtLeast(1L)
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                if (exoPlayer.playbackState == ExoPlayer.STATE_ENDED) {
                    if (currentIndex < stories.lastIndex) currentIndex++ else onClose()
                    break
                }
                delay(100L)
            }
        } else {
            exoPlayer.stop()
            val steps = 50
            for (i in 1..steps) {
                if (showViewersSheet) {
                    while (showViewersSheet) delay(150L)
                }
                progress = i.toFloat() / steps.toFloat()
                delay(100L)
            }
            if (currentIndex < stories.lastIndex) currentIndex++ else onClose()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(currentIndex, stories.size) {
                detectTapGestures { offset ->
                    val goPrev = offset.x < size.width * 0.35f
                    if (goPrev) {
                        if (currentIndex > 0) currentIndex-- else progress = 0f
                    } else {
                        if (currentIndex < stories.lastIndex) currentIndex++ else onClose()
                    }
                }
            }
    ) {
        if (currentStory.mediaTypeEnum == StoryMediaType.VIDEO) {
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
                modifier = Modifier.fillMaxSize()
            )
        } else {
            ChillMediaImage(
                source = currentStory.mediaUrl,
                contentDescription = currentStory.caption.ifBlank { "Story" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ChillBlack.copy(alpha = 0.6f),
                            Color.Transparent,
                            ChillBlack.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Story Progress Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                stories.forEachIndexed { idx, _ ->
                    val segValue = when {
                        idx < currentIndex -> 1f
                        idx == currentIndex -> progress
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { segValue },
                        color = ChillCrimson,
                        trackColor = ChillWhite.copy(alpha = 0.3f),
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChillAvatar(currentStory.authorAvatar, currentStory.authorName, size = 38.dp)
                    Column {
                        Text(
                            currentStory.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChillWhite
                        )
                        Text(
                            MediaUtils.formatRelativeTime(currentStory.createdAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChillMuted
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("story_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close story", tint = ChillWhite)
                }
            }
        }

        // Caption & Viewers Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .align(Alignment.BottomCenter)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentStory.caption.isNotBlank()) {
                Text(
                    text = currentStory.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChillWhite
                )
            }
            if (currentStory.ownerId == currentUserId) {
                Surface(
                    color = ChillBlack.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showViewersSheet = true }
                        .testTag("story_viewers_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = ChillCrimson, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${currentStory.viewCount} viewers",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChillWhite
                        )
                    }
                }
            }
        }

        if (showViewersSheet) {
            val viewers by remember(currentStory.id) {
                observeStoryViews(currentStory.id, currentUserId)
            }.collectAsStateWithLifecycle(initialValue = emptyList())

            ModalBottomSheet(
                onDismissRequest = { showViewersSheet = false },
                containerColor = ChillSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Story Viewers (${viewers.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChillWhite
                    )
                    if (viewers.isEmpty()) {
                        Text("No viewers recorded yet.", color = ChillMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(viewers, key = { it.id }) { viewer ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ChillAvatar(viewer.viewerAvatar, viewer.viewerName, size = 36.dp)
                                    Column {
                                        Text(viewer.viewerName, color = ChillWhite, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            MediaUtils.formatRelativeTime(viewer.viewedAt),
                                            color = ChillMuted,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}
