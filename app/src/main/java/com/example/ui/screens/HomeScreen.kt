package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.ui.components.AddStoryBubbleItem
import com.example.ui.components.ChillHubLogoMark
import com.example.ui.components.ShortShelfCard
import com.example.ui.components.StoryBubbleItem
import com.example.ui.components.VideoFeedCard
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

@Composable
fun HomeScreen(
    videosState: UiState<List<Video>>,
    stories: List<Story>,
    categories: List<String>,
    selectedCategory: String,
    searchQuery: String,
    searchSuggestions: List<String>,
    unreadNotificationCount: Int,
    userProfile: UserProfile?,
    isAdmin: Boolean,
    isWideScreen: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onVideoClick: (Video) -> Unit,
    onShortClick: (Video, Int) -> Unit,
    onChannelClick: (String) -> Unit,
    onStoryClick: (Story) -> Unit,
    onAddStoryClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onAdminClick: () -> Unit,
    onUploadClick: () -> Unit,
    isGuest: Boolean = false,
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack)
    ) {
        // Branded Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ChillHubLogoMark()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isAdmin) {
                    IconButton(
                        onClick = onAdminClick,
                        modifier = Modifier.testTag("home_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin Panel",
                            tint = ChillCrimson
                        )
                    }
                }
                IconButton(
                    onClick = { searchExpanded = !searchExpanded },
                    modifier = Modifier.testTag("home_search_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search videos",
                        tint = ChillWhite
                    )
                }
                if (isGuest) {
                    Surface(
                        color = ChillCrimson.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .border(1.dp, ChillCrimson, RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSignInClick)
                            .testTag("home_guest_signin_button")
                    ) {
                        Text(
                            text = "Sign In",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChillWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationCount > 0) {
                                    Badge(containerColor = ChillCrimson, contentColor = ChillWhite) {
                                        Text(unreadNotificationCount.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Notifications",
                                tint = ChillWhite
                            )
                        }
                    }
                }
            }
        }

        // Search Bar with Live Suggestions
        AnimatedVisibility(visible = searchExpanded || searchQuery.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search videos, channels, tags...", color = ChillMuted) },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = ChillMuted)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = ChillWhite)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChillCrimson,
                        unfocusedBorderColor = ChillOutline,
                        focusedContainerColor = ChillSurface,
                        unfocusedContainerColor = ChillSurface,
                        focusedTextColor = ChillWhite,
                        unfocusedTextColor = ChillWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )

                if (searchSuggestions.isNotEmpty()) {
                    Surface(
                        color = ChillSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .border(1.dp, ChillOutline, RoundedCornerShape(14.dp))
                    ) {
                        Column {
                            searchSuggestions.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSearchQueryChange(suggestion)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = ChillMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChillWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Bar
        val allCats = remember(categories) { listOf("All") + categories }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allCats, key = { it }) { cat ->
                val selected = selectedCategory == cat
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelected(cat) },
                    label = {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ChillSurface,
                        labelColor = ChillMuted,
                        selectedContainerColor = ChillWhite,
                        selectedLabelColor = ChillBlack
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ChillOutline,
                        selectedBorderColor = ChillWhite
                    ),
                    modifier = Modifier.testTag("category_chip_$cat")
                )
            }
        }

        // Main Feed
        when (videosState) {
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
                    Text(
                        text = videosState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ChillCrimson
                    )
                }
            }

            is UiState.Success -> {
                val allVideos = videosState.data
                val q = searchQuery.trim().lowercase()
                val filtered = remember(allVideos, selectedCategory, q) {
                    allVideos.filter { v ->
                        val catMatch = selectedCategory == "All" ||
                            v.category.equals(selectedCategory, ignoreCase = true)
                        val queryMatch = q.isBlank() ||
                            v.title.lowercase().contains(q) ||
                            v.channelName.lowercase().contains(q) ||
                            v.description.lowercase().contains(q) ||
                            v.tags.any { it.lowercase().contains(q) }
                        catMatch && queryMatch
                    }
                }

                val longVideos = remember(filtered) {
                    filtered.filter { VideoFormat.fromRaw(it.format) == VideoFormat.VIDEO }
                }
                val shorts = remember(filtered) {
                    filtered.filter { VideoFormat.fromRaw(it.format) == VideoFormat.SHORT }
                }
                val trending = remember(longVideos) {
                    longVideos
                        .sortedByDescending { it.viewsCount + it.likesCount * 3L }
                        .take(5)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Stories Row
                    item(key = "stories_row") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Stories",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChillWhite,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "add_story") {
                                    AddStoryBubbleItem(
                                        avatarData = userProfile?.avatarData,
                                        onClick = onAddStoryClick
                                    )
                                }
                                items(stories, key = { it.id }) { story ->
                                    StoryBubbleItem(
                                        story = story,
                                        onClick = { onStoryClick(story) }
                                    )
                                }
                            }
                        }
                    }

                    // Trending Carousel
                    if (trending.isNotEmpty() && q.isBlank() && selectedCategory == "All") {
                        item(key = "trending_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = ChillCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Trending Now",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChillWhite
                                    )
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    items(trending, key = { "trend_${it.id}" }) { video ->
                                        VideoFeedCard(
                                            video = video,
                                            onVideoClick = { onVideoClick(video) },
                                            onChannelClick = { onChannelClick(video.channelId) },
                                            modifier = Modifier.width(308.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Shorts Horizontal Shelf
                    if (shorts.isNotEmpty()) {
                        item(key = "shorts_shelf") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = ChillCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Shorts & Reels",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChillWhite
                                    )
                                }
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(shorts, key = { _, v -> "short_${v.id}" }) { index, shortVid ->
                                        ShortShelfCard(
                                            video = shortVid,
                                            onClick = { onShortClick(shortVid, index) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Recommended / Filtered Feed Header
                    item(key = "feed_header") {
                        Text(
                            text = if (q.isNotBlank()) "Search Results" else "Recommended for You",
                            style = MaterialTheme.typography.titleLarge,
                            color = ChillWhite,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    if (longVideos.isEmpty() && shorts.isEmpty()) {
                        item(key = "empty_feed") {
                            Surface(
                                color = ChillSurface,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .border(1.dp, ChillOutline, RoundedCornerShape(22.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(ChillCrimson.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Upload,
                                            contentDescription = null,
                                            tint = ChillCrimson,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = if (q.isNotBlank()) "No matching videos found" else "Be the first to stream on Chill Hub",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ChillWhite
                                    )
                                    Text(
                                        text = if (q.isNotBlank()) {
                                            "Try another keyword or clear your category filter."
                                        } else {
                                            "Create your channel and upload a video, Short, or Story to kick off the live community feed."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ChillMuted
                                    )
                                    if (q.isBlank()) {
                                        Button(
                                            onClick = onUploadClick,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ChillCrimson,
                                                contentColor = ChillWhite
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.testTag("empty_upload_cta")
                                        ) {
                                            Text("Upload Now", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isWideScreen) {
                        val rows = longVideos.chunked(2)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { video ->
                                    VideoFeedCard(
                                        video = video,
                                        onVideoClick = { onVideoClick(video) },
                                        onChannelClick = { onChannelClick(video.channelId) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(longVideos, key = { it.id }) { video ->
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
        }
    }
}
