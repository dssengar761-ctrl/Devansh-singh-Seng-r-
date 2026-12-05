package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.model.Channel
import com.example.data.model.Playlist
import com.example.data.model.ReactionType
import com.example.data.model.Subscription
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite
import com.example.ui.viewmodel.VideoPlayerViewModel
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    viewModel: VideoPlayerViewModel,
    currentUserId: String,
    userProfile: UserProfile?,
    subscriptions: List<Subscription>,
    playlists: List<Playlist>,
    onBack: () -> Unit,
    onChannelClick: (String) -> Unit,
    onToggleSubscription: (Channel) -> Unit,
    onToggleVideoInPlaylist: (Playlist, String) -> Unit,
    onCreatePlaylist: (String, String, String?) -> Unit,
    onShowToast: (String) -> Unit,
    isGuest: Boolean = false,
    onRequireSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    val channel by viewModel.channel.collectAsStateWithLifecycle()
    val playableUri by viewModel.playableUri.collectAsStateWithLifecycle()
    val mediaError by viewModel.mediaError.collectAsStateWithLifecycle()
    val reaction by viewModel.reaction.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var isFullscreen by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var volume by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }
    var showVolumeSlider by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var selectedQuality by remember { mutableStateOf("Auto") }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }

    var expandDescription by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.load(context)
    }

    LaunchedEffect(feedback) {
        feedback?.let {
            onShowToast(it)
            viewModel.clearFeedback()
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
        }
    }

    LaunchedEffect(playableUri) {
        playableUri?.let { uri ->
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Track position & watch time every 10s
    LaunchedEffect(exoPlayer, isPlaying) {
        var elapsed = 0
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            if (isPlaying) {
                elapsed++
                if (elapsed >= 10) {
                    viewModel.recordWatchChunk(10L)
                    elapsed = 0
                }
            }
            delay(500L)
        }
    }

    // Fullscreen system UI toggling
    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack)
    ) {
        // Video Player Surface
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            }
                .clickable { showControls = !showControls }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (mediaError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChillBlack.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mediaError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChillCrimson
                    )
                }
            }

            // Custom Media Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChillBlack.copy(alpha = 0.45f))
                        .padding(10.dp)
                ) {
                    // Top bar: Back + Quality + Speed + Volume
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (isFullscreen) isFullscreen = false else onBack()
                            },
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = ChillWhite
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Quality selector
                            Box {
                                TextButton(
                                    onClick = { showQualityMenu = true },
                                    modifier = Modifier.testTag("player_quality_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HighQuality,
                                        contentDescription = "Quality",
                                        tint = ChillWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(selectedQuality, color = ChillWhite, style = MaterialTheme.typography.labelMedium)
                                }
                                DropdownMenu(
                                    expanded = showQualityMenu,
                                    onDismissRequest = { showQualityMenu = false }
                                ) {
                                    listOf(
                                        "Auto" to (Int.MAX_VALUE to Int.MAX_VALUE),
                                        "1080p" to (1920 to 1080),
                                        "720p" to (1280 to 720),
                                        "480p" to (854 to 480),
                                        "360p" to (640 to 360)
                                    ).forEach { (label, dims) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                selectedQuality = label
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                                    .buildUpon()
                                                    .setMaxVideoSize(dims.first, dims.second)
                                                    .build()
                                                showQualityMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Speed selector
                            Box {
                                TextButton(
                                    onClick = { showSpeedMenu = true },
                                    modifier = Modifier.testTag("player_speed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Speed,
                                        contentDescription = "Playback speed",
                                        tint = ChillWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("${playbackSpeed}x", color = ChillWhite, style = MaterialTheme.typography.labelMedium)
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false }
                                ) {
                                    listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x") },
                                            onClick = {
                                                playbackSpeed = spd
                                                exoPlayer.setPlaybackSpeed(spd)
                                                showSpeedMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Volume toggle & slider
                            IconButton(
                                onClick = {
                                    isMuted = !isMuted
                                    exoPlayer.volume = if (isMuted) 0f else volume
                                    showVolumeSlider = !showVolumeSlider
                                },
                                modifier = Modifier.testTag("player_volume_button")
                            ) {
                                Icon(
                                    imageVector = if (isMuted || volume == 0f) {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    contentDescription = "Volume",
                                    tint = ChillWhite
                                )
                            }
                        }
                    }

                    // Center Play / Pause
                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(ChillCrimson.copy(alpha = 0.88f))
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = ChillWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    // Optional Volume Slider Bar
                    if (showVolumeSlider) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChillBlack.copy(alpha = 0.8f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .width(130.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = if (isMuted) 0f else volume,
                                onValueChange = {
                                    volume = it
                                    isMuted = it == 0f
                                    exoPlayer.volume = it
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = ChillCrimson,
                                    activeTrackColor = ChillCrimson
                                )
                            )
                        }
                    }

                    // Bottom Scrubber & Fullscreen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${MediaUtils.formatDuration(positionMs / 1000L)} / ${
                                    MediaUtils.formatDuration(durationMs / 1000L)
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChillWhite
                            )
                            IconButton(
                                onClick = { isFullscreen = !isFullscreen },
                                modifier = Modifier.testTag("player_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) {
                                        Icons.Default.FullscreenExit
                                    } else {
                                        Icons.Default.Fullscreen
                                    },
                                    contentDescription = "Fullscreen",
                                    tint = ChillWhite
                                )
                            }
                        }
                        if (durationMs > 0L) {
                            Slider(
                                value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                                onValueChange = { exoPlayer.seekTo(it.toLong()) },
                                valueRange = 0f..durationMs.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = ChillCrimson,
                                    activeTrackColor = ChillCrimson,
                                    inactiveTrackColor = ChillWhite.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier.height(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!isFullscreen) {
            when (val state = videoState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ChillCrimson)
                    }
                }
                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(state.message, color = ChillCrimson, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                is UiState.Success -> {
                    val video = state.data
                    val isSubscribed = subscriptions.any { it.channelId == video.channelId }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Video Title & Stats
                        item(key = "header") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChillWhite
                                )
                                Text(
                                    text = "${MediaUtils.formatCount(video.viewsCount)} views  •  ${
                                        MediaUtils.formatRelativeTime(video.createdAt)
                                    }  •  ${video.category}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChillMuted,
                                    modifier = Modifier.clickable { expandDescription = !expandDescription }
                                )

                                AnimatedVisibility(visible = expandDescription) {
                                    Surface(
                                        color = ChillSurface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .border(1.dp, ChillOutline, RoundedCornerShape(14.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (video.description.isNotBlank()) {
                                                Text(
                                                    text = video.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = ChillWhite
                                                )
                                            }
                                            if (video.tags.isNotEmpty()) {
                                                Text(
                                                    text = video.tags.joinToString("  ") { "#$it" },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ChillCrimson
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Action Chips Row (Like, Dislike, Share, Save, Report)
                        item(key = "actions") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                item {
                                    val liked = reaction == ReactionType.LIKE
                                    Surface(
                                        color = if (liked) ChillCrimson else ChillSurfaceElevated,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                if (isGuest) onRequireSignIn()
                                                else viewModel.toggleReaction(ReactionType.LIKE, userProfile)
                                            }
                                            .testTag("player_like_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (liked) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                                contentDescription = "Like",
                                                tint = ChillWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = MediaUtils.formatCount(video.likesCount),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ChillWhite
                                            )
                                        }
                                    }
                                }
                                item {
                                    val disliked = reaction == ReactionType.DISLIKE
                                    Surface(
                                        color = if (disliked) ChillWhite else ChillSurfaceElevated,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                if (isGuest) onRequireSignIn()
                                                else viewModel.toggleReaction(ReactionType.DISLIKE, userProfile)
                                            }
                                            .testTag("player_dislike_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (disliked) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                                contentDescription = "Dislike",
                                                tint = if (disliked) ChillBlack else ChillWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = MediaUtils.formatCount(video.dislikesCount),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (disliked) ChillBlack else ChillWhite
                                            )
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        color = ChillSurfaceElevated,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "Watch \"${video.title}\" by ${video.channelName} on Chill Hub!"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share video"))
                                            }
                                            .testTag("player_share_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share",
                                                tint = ChillWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text("Share", style = MaterialTheme.typography.labelLarge, color = ChillWhite)
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        color = ChillSurfaceElevated,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                if (isGuest) onRequireSignIn() else showPlaylistDialog = true
                                            }
                                            .testTag("player_save_playlist_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.BookmarkAdd,
                                                contentDescription = "Save to playlist",
                                                tint = ChillWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text("Save", style = MaterialTheme.typography.labelLarge, color = ChillWhite)
                                        }
                                    }
                                }
                                item {
                                    Surface(
                                        color = ChillSurfaceElevated,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                if (isGuest) onRequireSignIn() else showReportDialog = true
                                            }
                                            .testTag("player_report_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Flag,
                                                contentDescription = "Report",
                                                tint = ChillMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text("Report", style = MaterialTheme.typography.labelLarge, color = ChillMuted)
                                        }
                                    }
                                }
                            }
                        }

                        // Channel Row
                        item(key = "channel_row") {
                            Surface(
                                color = ChillSurface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                                    .clickable { onChannelClick(video.channelId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        ChillAvatar(
                                            imageSource = channel?.logoData ?: video.channelLogo,
                                            name = video.channelName,
                                            size = 44.dp
                                        )
                                        Column {
                                            Text(
                                                text = channel?.name ?: video.channelName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ChillWhite
                                            )
                                            Text(
                                                text = "@${video.channelHandle}  •  ${
                                                    MediaUtils.formatCount(channel?.subscriberCount ?: 0L)
                                                } subscribers",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ChillMuted
                                            )
                                        }
                                    }
                                    channel?.let { ch ->
                                        if (ch.ownerId != currentUserId) {
                                            Button(
                                                onClick = {
                                                    if (isGuest) onRequireSignIn() else onToggleSubscription(ch)
                                                },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isSubscribed) ChillSurfaceElevated else ChillWhite,
                                                    contentColor = if (isSubscribed) ChillWhite else ChillBlack
                                                ),
                                                modifier = Modifier.testTag("player_subscribe_button")
                                            ) {
                                                Text(
                                                    text = if (isSubscribed) "Subscribed" else "Subscribe",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Comments Header + Input
                        item(key = "comments_input") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        value = commentDraft,
                                        onValueChange = { if (!isGuest) commentDraft = it },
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
                                            focusedContainerColor = ChillSurface,
                                            unfocusedContainerColor = ChillSurface,
                                            focusedTextColor = ChillWhite,
                                            unfocusedTextColor = ChillWhite
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("player_comment_input")
                                    )
                                    IconButton(
                                        onClick = {
                                            if (isGuest) {
                                                onRequireSignIn()
                                            } else {
                                                val text = commentDraft.trim()
                                                if (text.isNotEmpty()) {
                                                    viewModel.postComment(userProfile, text)
                                                    commentDraft = ""
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(ChillCrimson)
                                            .testTag("player_post_comment_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Post comment",
                                            tint = ChillWhite
                                        )
                                    }
                                }
                            }
                        }

                        // Comments List
                        items(comments, key = { it.id }) { comment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                ChillAvatar(
                                    imageSource = comment.authorAvatar,
                                    name = comment.authorName,
                                    size = 34.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${comment.authorName}  •  ${MediaUtils.formatRelativeTime(comment.createdAt)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChillMuted
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = ChillWhite
                                    )
                                }
                                if (comment.authorId == currentUserId || video.ownerId == currentUserId) {
                                    IconButton(
                                        onClick = { viewModel.deleteComment(comment.id) },
                                        modifier = Modifier.testTag("delete_comment_${comment.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete comment",
                                            tint = ChillMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Save to Playlist Dialog
                    if (showPlaylistDialog) {
                        var newPlaylistTitle by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showPlaylistDialog = false },
                            containerColor = ChillSurface,
                            title = { Text("Save to Playlist", color = ChillWhite) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    playlists.forEach { pl ->
                                        val inList = pl.videoIds.contains(video.id)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleVideoInPlaylist(pl, video.id) }
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = inList,
                                                onCheckedChange = { onToggleVideoInPlaylist(pl, video.id) }
                                            )
                                            Text(pl.title, color = ChillWhite, modifier = Modifier.weight(1f))
                                            Text("${pl.videoIds.size}", color = ChillMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    HorizontalDivider(color = ChillOutline)
                                    OutlinedTextField(
                                        value = newPlaylistTitle,
                                        onValueChange = { newPlaylistTitle = it },
                                        placeholder = { Text("New playlist name", color = ChillMuted) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (newPlaylistTitle.isNotBlank()) {
                                                onCreatePlaylist(newPlaylistTitle, "", video.id)
                                                newPlaylistTitle = ""
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Create & Save")
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showPlaylistDialog = false }) {
                                    Text("Done", color = ChillCrimson)
                                }
                            }
                        )
                    }

                    // Report Video Dialog
                    if (showReportDialog) {
                        var reason by remember { mutableStateOf("") }
                        AlertDialog(
                            onDismissRequest = { showReportDialog = false },
                            containerColor = ChillSurface,
                            title = { Text("Report Video", color = ChillWhite) },
                            text = {
                                OutlinedTextField(
                                    value = reason,
                                    onValueChange = { reason = it },
                                    label = { Text("Reason for report") },
                                    placeholder = { Text("Spam, harmful content, harassment...") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        if (reason.trim().length >= 3) {
                                            viewModel.reportVideo(reason)
                                            showReportDialog = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                                ) {
                                    Text("Submit Report")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showReportDialog = false }) {
                                    Text("Cancel", color = ChillMuted)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
