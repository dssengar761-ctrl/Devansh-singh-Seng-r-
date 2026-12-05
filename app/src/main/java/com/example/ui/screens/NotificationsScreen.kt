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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ChillWhite)
                }
                Text("Notifications", style = MaterialTheme.typography.headlineMedium, color = ChillWhite)
            }
            if (notifications.any { !it.read }) {
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("notifications_mark_all_read")
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, tint = ChillCrimson, modifier = Modifier.size(18.dp))
                    Text(" Mark all read", color = ChillCrimson)
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.NotificationsNone,
                        contentDescription = null,
                        tint = ChillCrimson,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("You're all caught up!", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                    Text(
                        "New subscribers, likes, comments, video drops, and story views appear here in real time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChillMuted
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    val typeLabel = when (NotificationType.fromRaw(item.type)) {
                        NotificationType.SUBSCRIBER -> "Subscriber"
                        NotificationType.LIKE -> "Like"
                        NotificationType.COMMENT -> "Comment"
                        NotificationType.NEW_VIDEO -> "New Video"
                        NotificationType.STORY_VIEW -> "Story"
                    }
                    Surface(
                        color = if (item.read) ChillSurface else ChillSurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (item.read) ChillOutline else ChillCrimson.copy(alpha = 0.55f),
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onNotificationClick(item) }
                            .testTag("notification_item_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChillAvatar(item.actorAvatar, item.actorName, size = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.message, style = MaterialTheme.typography.bodyLarge, color = ChillWhite)
                                Text(
                                    "$typeLabel  •  ${MediaUtils.formatRelativeTime(item.createdAt)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChillMuted
                                )
                            }
                            if (!item.read) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ChillCrimson)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
