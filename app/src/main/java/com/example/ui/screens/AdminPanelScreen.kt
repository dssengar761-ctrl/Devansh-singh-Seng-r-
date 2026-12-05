package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryItem
import com.example.data.model.Channel
import com.example.data.model.ReportItem
import com.example.data.model.ReportStatus
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.model.VideoFormat
import com.example.data.util.MediaUtils
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSuccess
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillWhite

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    users: List<UserProfile>,
    channels: List<Channel>,
    videos: List<Video>,
    reports: List<ReportItem>,
    categories: List<CategoryItem>,
    onBack: () -> Unit,
    onToggleUserSuspended: (String, Boolean) -> Unit,
    onToggleChannelSuspended: (String, Boolean) -> Unit,
    onResolveReport: (ReportItem, ReportStatus, Boolean) -> Unit,
    onUpsertCategory: (String, Boolean, Long) -> Unit,
    onDeleteCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ChillBlack),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Admin access required", style = MaterialTheme.typography.titleLarge, color = ChillCrimson)
                OutlinedButton(onClick = onBack) { Text("Back") }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingReportsCount = remember(reports) {
        reports.count { ReportStatus.fromRaw(it.status) == ReportStatus.PENDING }
    }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ChillWhite)
            }
            Text("Admin Console", style = MaterialTheme.typography.headlineMedium, color = ChillWhite)
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ChillBlack,
            contentColor = ChillWhite,
            edgePadding = 12.dp,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = ChillCrimson
                )
            }
        ) {
            listOf(
                "Analytics",
                "Reports ($pendingReportsCount)",
                "Users (${users.size})",
                "Channels (${channels.size})",
                "Categories"
            ).forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            title,
                            color = if (selectedTab == idx) ChillWhite else ChillMuted,
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val totalPlatformViews = remember(videos) { videos.sumOf { it.viewsCount } }
                val totalShorts = remember(videos) { videos.count { VideoFormat.fromRaw(it.format) == VideoFormat.SHORT } }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminStatRow("Total Registered Users", users.size.toString())
                    }
                    item {
                        AdminStatRow("Total Channels", channels.size.toString())
                    }
                    item {
                        AdminStatRow("Total Videos & Shorts", "${videos.size} ($totalShorts Shorts)")
                    }
                    item {
                        AdminStatRow("Platform Views", MediaUtils.formatCount(totalPlatformViews))
                    }
                    item {
                        AdminStatRow("Pending Reports", pendingReportsCount.toString())
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (reports.isEmpty()) {
                        item { Text("No reports submitted.", color = ChillMuted) }
                    } else {
                        items(reports, key = { it.id }) { rep ->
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
                                        Text(rep.targetTitle, style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                        Text(
                                            rep.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rep.status == "PENDING") ChillCrimson else ChillSuccess
                                        )
                                    }
                                    Text("${rep.targetType} • Reason: ${rep.reason}", color = ChillMuted, style = MaterialTheme.typography.bodyMedium)
                                    if (ReportStatus.fromRaw(rep.status) == ReportStatus.PENDING) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onResolveReport(rep, ReportStatus.DISMISSED, false) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Dismiss", color = ChillWhite)
                                            }
                                            Button(
                                                onClick = { onResolveReport(rep, ReportStatus.REMOVED, true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Remove Content", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(users, key = { it.userId }) { user ->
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
                                    Text(user.username, style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                    Text(
                                        if (user.suspended) "Suspended" else "Active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (user.suspended) ChillCrimson else ChillSuccess
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onToggleUserSuspended(user.userId, !user.suspended) }
                                ) {
                                    Text(if (user.suspended) "Restore" else "Suspend", color = ChillWhite)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(channels, key = { it.id }) { ch ->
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
                                    Text("${ch.name} (@${ch.handle})", style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                    Text(
                                        "${MediaUtils.formatCount(ch.subscriberCount)} subs • ${if (ch.suspended) "Suspended" else "Active"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ch.suspended) ChillCrimson else ChillMuted
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onToggleChannelSuspended(ch.id, !ch.suspended) }
                                ) {
                                    Text(if (ch.suspended) "Restore" else "Suspend", color = ChillWhite)
                                }
                            }
                        }
                    }
                }
            }

            4 -> {
                var newCatName by remember { mutableStateOf("") }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCatName,
                                onValueChange = { newCatName = it },
                                label = { Text("New Category") },
                                singleLine = true,
                                colors = chillFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newCatName.isNotBlank()) {
                                        onUpsertCategory(newCatName, true, (categories.size + 1).toLong())
                                        newCatName = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add category")
                            }
                        }
                    }
                    items(categories, key = { it.id }) { cat ->
                        Surface(
                            color = ChillSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ChillOutline, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.name, color = ChillWhite, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = cat.enabled,
                                    onCheckedChange = { onUpsertCategory(cat.name, it, cat.sortOrder) }
                                )
                                Spacer(Modifier.width(4.dp))
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete category", tint = ChillCrimson)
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
private fun AdminStatRow(label: String, value: String) {
    Surface(
        color = ChillSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = ChillMuted)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = ChillWhite, fontWeight = FontWeight.Bold)
        }
    }
}
