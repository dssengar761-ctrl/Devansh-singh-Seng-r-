package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.Subscription
import com.example.data.model.UiState
import com.example.data.model.Video
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillWhite

@Composable
fun SubscriptionsScreen(
    currentUserId: String,
    subscriptions: List<Subscription>,
    publicChannels: List<Channel>,
    videosState: UiState<List<Video>>,
    onChannelClick: (String) -> Unit,
    onVideoClick: (Video) -> Unit,
    onToggleSubscribe: (Channel) -> Unit,
    isGuest: Boolean = false,
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val allVideos = (videosState as? UiState.Success)?.data ?: emptyList()
    val subscribedChannelIds = remember(subscriptions) { subscriptions.map { it.channelId }.toSet() }
    val subVideos = remember(allVideos, subscribedChannelIds) {
        allVideos.filter { it.channelId in subscribedChannelIds }
    }
    val discoverChannels = remember(publicChannels, subscribedChannelIds, currentUserId) {
        publicChannels.filter { it.id !in subscribedChannelIds && it.ownerId != currentUserId }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Text(
                text = "Subscriptions",
                style = MaterialTheme.typography.headlineLarge,
                color = ChillWhite,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (isGuest) {
            item(key = "guest_subs_banner") {
                Surface(
                    color = ChillSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, ChillCrimson.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Watching as Guest",
                            style = MaterialTheme.typography.titleLarge,
                            color = ChillWhite
                        )
                        Text(
                            text = "Sign in with Google to follow Chill Hub creators and get their newest drops in your feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillMuted
                        )
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_subs_signin_button")
                        ) {
                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (subscriptions.isNotEmpty()) {
            item(key = "subs_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(subscriptions, key = { it.id }) { sub ->
                        Column(
                            modifier = Modifier
                                .width(76.dp)
                                .clickable { onChannelClick(sub.channelId) }
                                .testTag("sub_channel_${sub.channelId}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ChillAvatar(
                                imageSource = sub.channelLogo,
                                name = sub.channelName,
                                size = 56.dp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = sub.channelName,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChillWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (discoverChannels.isNotEmpty()) {
            item(key = "discover_creators") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (subscriptions.isEmpty()) "Creators to Follow" else "Discover More Channels",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChillWhite,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(discoverChannels, key = { "disc_${it.id}" }) { ch ->
                            Surface(
                                color = ChillSurface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .width(210.dp)
                                    .border(1.dp, ChillOutline, RoundedCornerShape(18.dp))
                                    .clickable { onChannelClick(ch.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ChillAvatar(ch.logoData, ch.name, size = 52.dp)
                                    Text(
                                        ch.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChillWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "@${ch.handle} • ${MediaUtils.formatCount(ch.subscriberCount)} subs",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChillMuted,
                                        maxLines = 1
                                    )
                                    Button(
                                        onClick = { onToggleSubscribe(ch) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Subscribe", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "feed_label") {
            Text(
                text = "Latest from Channels",
                style = MaterialTheme.typography.titleLarge,
                color = ChillWhite,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (!isGuest && subVideos.isEmpty()) {
            item(key = "empty_subs") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Subscriptions,
                            contentDescription = null,
                            tint = ChillCrimson,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (subscriptions.isEmpty()) {
                                "Subscribe to creators to see their latest drops here."
                            } else {
                                "Your subscribed creators haven't posted public videos yet."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillMuted
                        )
                    }
                }
            }
        } else if (subVideos.isNotEmpty()) {
            items(subVideos, key = { it.id }) { video ->
                VideoFeedCard(
                    video = video,
                    onVideoClick = { onVideoClick(video) },
                    onChannelClick = { onChannelClick(video.channelId) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
