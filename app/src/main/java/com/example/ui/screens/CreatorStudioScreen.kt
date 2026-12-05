package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.Subscription
import com.example.data.model.Video
import com.example.data.model.VideoVisibility
import com.example.data.util.MediaUtils
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSuccess
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

@Composable
fun CreatorStudioScreen(
    channel: Channel?,
    myVideos: List<Video>,
    mySubscribers: List<Subscription>,
    categories: List<String>,
    onBack: () -> Unit,
    onUpdateVideo: (String, String, String, String, String, VideoVisibility) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onUpdateChannel: (String, String, String, Uri?, Uri?) -> Unit,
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
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create a channel to access Creator Studio", color = ChillWhite)
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingVideo by remember { mutableStateOf<Video?>(null) }

    val totalViews = remember(myVideos, channel) {
        maxOf(channel.totalViews, myVideos.sumOf { it.viewsCount })
    }
    val totalWatchSec = remember(myVideos, channel) {
        maxOf(channel.totalWatchSeconds, myVideos.sumOf { it.watchSeconds })
    }
    val totalLikes = remember(myVideos) { myVideos.sumOf { it.likesCount } }
    val totalComments = remember(myVideos) { myVideos.sumOf { it.commentsCount } }
    val maxVideoViews = remember(myVideos) { (myVideos.maxOfOrNull { it.viewsCount } ?: 1L).coerceAtLeast(1L) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ChillWhite)
            }
            Column {
                Text("Creator Studio", style = MaterialTheme.typography.headlineMedium, color = ChillWhite)
                Text(channel.name, style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
            }
        }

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
            listOf("Analytics", "Uploads", "Audience", "Channel").forEachIndexed { idx, label ->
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
                    modifier = Modifier.testTag("studio_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Overview + Video Analytics
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "kpi_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioMetricCard(
                                    icon = Icons.Default.Visibility,
                                    label = "Total Views",
                                    value = MediaUtils.formatCount(totalViews),
                                    modifier = Modifier.weight(1f)
                                )
                                StudioMetricCard(
                                    icon = Icons.Default.Group,
                                    label = "Subscribers",
                                    value = MediaUtils.formatCount(channel.subscriberCount),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioMetricCard(
                                    icon = Icons.Default.Schedule,
                                    label = "Watch Time",
                                    value = MediaUtils.formatWatchTime(totalWatchSec),
                                    modifier = Modifier.weight(1f)
                                )
                                StudioMetricCard(
                                    icon = Icons.Default.VideoLibrary,
                                    label = "Uploads",
                                    value = myVideos.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item(key = "video_perf_header") {
                        Text("Video Analytics", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                    }

                    if (myVideos.isEmpty()) {
                        item {
                            Text("Upload videos or Shorts to track views and engagement.", color = ChillMuted)
                        }
                    } else {
                        items(myVideos, key = { "ana_${it.id}" }) { vid ->
                            Surface(
                                color = ChillSurface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            vid.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ChillWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            vid.format,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChillCrimson
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (vid.viewsCount.toFloat() / maxVideoViews.toFloat()).coerceIn(0.05f, 1f) },
                                        color = ChillCrimson,
                                        trackColor = ChillSurfaceElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    Text(
                                        "${MediaUtils.formatCount(vid.viewsCount)} views  •  ${
                                            MediaUtils.formatWatchTime(vid.watchSeconds)
                                        } watch time  •  ${vid.likesCount} likes  •  ${vid.commentsCount} comments",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChillMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Upload Management
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myVideos.isEmpty()) {
                        item { Text("No uploads yet.", color = ChillMuted) }
                    } else {
                        items(myVideos, key = { "mgr_${it.id}" }) { vid ->
                            Surface(
                                color = ChillSurface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vid.title, style = MaterialTheme.typography.titleMedium, color = ChillWhite, maxLines = 1)
                                        Text(
                                            "${vid.visibilityEnum.label} • ${vid.category} • ${MediaUtils.formatCount(vid.viewsCount)} views",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ChillMuted
                                        )
                                    }
                                    IconButton(onClick = { editingVideo = vid }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit video", tint = ChillWhite)
                                    }
                                    IconButton(onClick = { onDeleteVideo(vid.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete video", tint = ChillCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Audience Analytics
                val categoryBreakdown = remember(myVideos) {
                    myVideos.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.viewsCount } }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            color = ChillSurface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChillOutline, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Engagement Summary", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                                Text(
                                    "Total Likes: $totalLikes  •  Total Comments: $totalComments",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ChillSuccess
                                )
                                Text(
                                    "Active Subscribers: ${mySubscribers.size}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChillMuted
                                )
                            }
                        }
                    }
                    item {
                        Text("Views by Category", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                    }
                    items(categoryBreakdown.entries.toList(), key = { it.key }) { (cat, views) ->
                        Surface(
                            color = ChillSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChillOutline, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, color = ChillWhite, style = MaterialTheme.typography.titleMedium)
                                Text("${MediaUtils.formatCount(views)} views", color = ChillCrimson, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            3 -> {
                // Channel Customization
                var chName by remember(channel.id) { mutableStateOf(channel.name) }
                var chDesc by remember(channel.id) { mutableStateOf(channel.description) }
                var logoUri by remember { mutableStateOf<Uri?>(null) }
                var bannerUri by remember { mutableStateOf<Uri?>(null) }
                val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
                    if (it != null) logoUri = it
                }
                val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
                    if (it != null) bannerUri = it
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Customize Channel", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                    OutlinedTextField(
                        value = chName,
                        onValueChange = { chName = it },
                        label = { Text("Channel Name") },
                        singleLine = true,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chDesc,
                        onValueChange = { chDesc = it },
                        label = { Text("Channel Description") },
                        minLines = 3,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (logoUri != null) "New Logo ✓" else "Update Logo", color = ChillWhite)
                        }
                        OutlinedButton(
                            onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (bannerUri != null) "New Banner ✓" else "Update Banner", color = ChillWhite)
                        }
                    }
                    Button(
                        onClick = { onUpdateChannel(channel.id, chName, chDesc, logoUri, bannerUri) },
                        colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_save_channel_button")
                    ) {
                        Text("Save Customization", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    editingVideo?.let { vid ->
        var editTitle by remember { mutableStateOf(vid.title) }
        var editDesc by remember { mutableStateOf(vid.description) }
        var editCat by remember { mutableStateOf(vid.category) }
        var editTags by remember { mutableStateOf(vid.tags.joinToString(", ")) }
        var editVis by remember { mutableStateOf(vid.visibilityEnum) }

        AlertDialog(
            onDismissRequest = { editingVideo = null },
            containerColor = ChillSurface,
            title = { Text("Edit Video", color = ChillWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title") },
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Description") },
                        minLines = 2,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCat,
                        onValueChange = { editCat = it },
                        label = { Text("Category") },
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editTags,
                        onValueChange = { editTags = it },
                        label = { Text("Tags") },
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VideoVisibility.entries.forEach { vis ->
                            OutlinedButton(
                                onClick = { editVis = vis },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (editVis == vis) ChillCrimson else ChillBlack
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(vis.label, color = ChillWhite, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateVideo(vid.id, editTitle, editDesc, editCat, editTags, editVis)
                        editingVideo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingVideo = null }) { Text("Cancel", color = ChillMuted) }
            }
        )
    }
}

@Composable
private fun StudioMetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ChillSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, ChillOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ChillCrimson, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = ChillWhite, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = ChillMuted)
        }
    }
}
