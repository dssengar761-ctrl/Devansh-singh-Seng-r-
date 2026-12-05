package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Channel
import com.example.data.model.Playlist
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.components.ChillMediaImage
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

@Composable
fun ChannelScreen(
    channel: Channel?,
    channelVideos: List<Video>,
    playlists: List<Playlist>,
    currentUserId: String,
    isSubscribed: Boolean,
    onBack: () -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    onOpenStudio: () -> Unit,
    onVideoClick: (Video) -> Unit,
    onShortClick: (Video) -> Unit,
    onDeleteVideo: (String) -> Unit,
    isGuest: Boolean = false,
    onRequireSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (channel == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ChillBlack),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Channel not found", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                OutlinedButton(onClick = onBack) { Text("Go Back") }
            }
        }
        return
    }

    val isOwner = channel.ownerId == currentUserId
    var selectedTab by remember { mutableIntStateOf(0) }
    val longVideos = remember(channelVideos) {
        channelVideos.filter { VideoFormat.fromRaw(it.format) == VideoFormat.VIDEO }
    }
    val shorts = remember(channelVideos) {
        channelVideos.filter { VideoFormat.fromRaw(it.format) == VideoFormat.SHORT }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Banner & Back
        item(key = "banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                ChillMediaImage(
                    source = channel.bannerData,
                    contentDescription = "${channel.name} banner",
                    modifier = Modifier.fillMaxSize(),
                    fallbackRes = R.drawable.img_channel_banner_default_1796488223238
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(ChillBlack.copy(alpha = 0.4f), Color.Transparent, ChillBlack)
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .testTag("channel_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ChillWhite)
                }
            }
        }

        // Channel Identity Header
        item(key = "identity") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ChillAvatar(channel.logoData, channel.name, size = 72.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(channel.name, style = MaterialTheme.typography.headlineMedium, color = ChillWhite)
                        Text(
                            "@${channel.handle}  •  ${MediaUtils.formatCount(channel.subscriberCount)} subscribers  •  ${channelVideos.size} uploads",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillMuted
                        )
                    }
                }
                if (channel.description.isNotBlank()) {
                    Text(channel.description, style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
                }
                if (isOwner) {
                    Button(
                        onClick = onOpenStudio,
                        colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_open_studio_button")
                    ) {
                        Icon(Icons.Default.Analytics, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Creator Studio", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { if (isGuest) onRequireSignIn() else onToggleSubscribe(channel) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSubscribed) ChillSurfaceElevated else ChillWhite,
                            contentColor = if (isSubscribed) ChillWhite else ChillBlack
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_subscribe_button")
                    ) {
                        Text(
                            if (isSubscribed) "Subscribed" else "Subscribe",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Tabs: Videos / Shorts / Playlists
        item(key = "tabs") {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ChillBlack,
                contentColor = ChillWhite,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = ChillCrimson
                    )
                }
            ) {
                listOf("Videos (${longVideos.size})", "Shorts (${shorts.size})", "Playlists").forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                label,
                                color = if (selectedTab == idx) ChillWhite else ChillMuted,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("channel_tab_$idx")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (longVideos.isEmpty()) {
                    item {
                        EmptyChannelTab("No videos uploaded yet.")
                    }
                } else {
                    items(longVideos, key = { it.id }) { video ->
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            VideoFeedCard(
                                video = video,
                                onVideoClick = { onVideoClick(video) },
                                onChannelClick = {}
                            )
                            if (isOwner) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onDeleteVideo(video.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete video", tint = ChillCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (shorts.isEmpty()) {
                    item {
                        EmptyChannelTab("No Shorts uploaded yet.")
                    }
                } else {
                    items(shorts, key = { it.id }) { shortVid ->
                        Surface(
                            color = ChillSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                                .clickable { onShortClick(shortVid) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ChillMediaImage(
                                    source = shortVid.thumbnailData,
                                    contentDescription = shortVid.title,
                                    modifier = Modifier
                                        .size(width = 70.dp, height = 104.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shortVid.title, style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                    Text(
                                        "${MediaUtils.formatCount(shortVid.viewsCount)} views • ${shortVid.visibilityEnum.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChillMuted
                                    )
                                }
                                if (isOwner) {
                                    IconButton(onClick = { onDeleteVideo(shortVid.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete short", tint = ChillCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val visiblePlaylists = if (isOwner) playlists else emptyList()
                if (visiblePlaylists.isEmpty()) {
                    item {
                        EmptyChannelTab("No public playlists yet.")
                    }
                } else {
                    items(visiblePlaylists, key = { it.id }) { pl ->
                        Surface(
                            color = ChillSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = ChillCrimson, modifier = Modifier.size(32.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.title, style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                    Text("${pl.videoIds.size} saved videos", style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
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
private fun EmptyChannelTab(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
    }
}
