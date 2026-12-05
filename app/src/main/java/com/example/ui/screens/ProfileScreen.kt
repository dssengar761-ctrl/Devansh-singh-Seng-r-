package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.model.Channel
import com.example.data.model.Playlist
import com.example.data.model.UserProfile
import com.example.data.model.Video
import com.example.data.repository.AuthManager
import com.example.data.util.MediaUtils
import com.example.ui.components.ChillAvatar
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillWhite

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    myChannel: Channel?,
    playlists: List<Playlist>,
    allPublicVideos: List<Video>,
    unreadNotificationCount: Int,
    isAdmin: Boolean,
    showCreateChannelInitially: Boolean = false,
    onUpdateProfile: (String, String, Uri?) -> Unit,
    onCreateChannel: (String, String, String, Uri?, Uri?) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenCreatorStudio: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onVideoClick: (Video) -> Unit,
    isGuest: Boolean = false,
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var showEditProfile by remember { mutableStateOf(false) }
    var showCreateChannel by remember(showCreateChannelInitially) { mutableStateOf(showCreateChannelInitially) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isGuest) {
            item(key = "guest_profile_card") {
                Surface(
                    color = ChillSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChillCrimson.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ChillAvatar(
                                imageSource = null,
                                name = "Guest Viewer",
                                size = 68.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Watching as Guest",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChillWhite
                                )
                                Text(
                                    text = "Public browsing mode",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChillMuted
                                )
                            }
                        }
                        Text(
                            text = "Sign in with Google to create your channel, upload Videos, Shorts & Stories, save playlists, and follow creators.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillMuted
                        )
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_profile_signin_button")
                        ) {
                            Text("Sign in with Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@LazyColumn
        }

        item(key = "profile_card") {
            Surface(
                color = ChillSurface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ChillOutline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChillAvatar(
                            imageSource = userProfile?.avatarData,
                            name = userProfile?.username ?: "Chill User",
                            size = 68.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile?.username ?: "Chill Creator",
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChillWhite
                            )
                            Text(
                                text = userProfile?.bio?.ifBlank { "No bio added yet" } ?: "Welcome to Chill Hub",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChillMuted
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showEditProfile = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = ChillWhite)
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile", color = ChillWhite)
                        }
                        OutlinedButton(
                            onClick = { AuthManager.signOut(credentialManager, scope) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = ChillCrimson)
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", color = ChillCrimson)
                        }
                    }
                }
            }
        }

        // Channel Card
        item(key = "channel_card") {
            Surface(
                color = ChillSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ChillOutline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myChannel == null) {
                        Text("Launch Your Channel", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                        Text(
                            "Claim a unique @handle, upload your logo & banner, and publish Videos, Shorts, and Stories.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChillMuted
                        )
                        Button(
                            onClick = { showCreateChannel = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_create_channel_button")
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create Channel", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChillAvatar(myChannel.logoData, myChannel.name, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(myChannel.name, style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                                Text(
                                    "@${myChannel.handle}  •  ${MediaUtils.formatCount(myChannel.subscriberCount)} subs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChillMuted
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onOpenChannel(myChannel.id) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_view_channel_button")
                            ) {
                                Icon(Icons.Default.Tv, contentDescription = null, tint = ChillWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Channel", color = ChillWhite)
                            }
                            Button(
                                onClick = onOpenCreatorStudio,
                                colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_studio_button")
                            ) {
                                Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Studio", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Quick Tools: Notifications & Admin Panel
        item(key = "tools") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = ChillSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenNotifications)
                        .testTag("profile_notifications_row")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = ChillCrimson)
                            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                        }
                        if (unreadNotificationCount > 0) {
                            Surface(color = ChillCrimson, shape = RoundedCornerShape(50)) {
                                Text(
                                    "$unreadNotificationCount new",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChillWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (isAdmin) {
                    Surface(
                        color = ChillSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, ChillCrimson.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAdminPanel)
                            .testTag("profile_admin_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = ChillCrimson)
                            Column {
                                Text("Admin Moderation Panel", style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                                Text("Manage users, channels, categories & reported content", style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
                            }
                        }
                    }
                }
            }
        }

        // Playlists Section
        item(key = "playlists_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved Playlists", style = MaterialTheme.typography.titleLarge, color = ChillWhite)
                TextButton(
                    onClick = { showCreatePlaylist = true },
                    modifier = Modifier.testTag("profile_new_playlist_button")
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, tint = ChillCrimson)
                    Spacer(Modifier.width(4.dp))
                    Text("New", color = ChillCrimson)
                }
            }
        }

        if (playlists.isEmpty()) {
            item(key = "no_playlists") {
                Text(
                    "Save videos while watching to organize your Chill Hub playlists.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChillMuted
                )
            }
        } else {
            items(playlists, key = { it.id }) { pl ->
                Surface(
                    color = ChillSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
                        .clickable { selectedPlaylist = pl }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = ChillCrimson, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.title, style = MaterialTheme.typography.titleMedium, color = ChillWhite)
                            Text("${pl.videoIds.size} videos", style = MaterialTheme.typography.bodyMedium, color = ChillMuted)
                        }
                    }
                }
            }
        }
    }

    // Edit Profile Dialog
    if (showEditProfile) {
        var name by remember { mutableStateOf(userProfile?.username ?: "") }
        var bio by remember { mutableStateOf(userProfile?.bio ?: "") }
        var avatarUri by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
            if (it != null) avatarUri = it
        }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            containerColor = ChillSurface,
            title = { Text("Edit Profile", color = ChillWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (avatarUri != null) "Photo Selected ✓" else "Change Profile Photo", color = ChillWhite)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        minLines = 2,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, bio, avatarUri)
                        showEditProfile = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel", color = ChillMuted) }
            }
        )
    }

    // Create Channel Dialog
    if (showCreateChannel) {
        var chName by remember { mutableStateOf("") }
        var chHandle by remember { mutableStateOf("") }
        var chDesc by remember { mutableStateOf("") }
        var logoUri by remember { mutableStateOf<Uri?>(null) }
        var bannerUri by remember { mutableStateOf<Uri?>(null) }
        val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
            if (it != null) logoUri = it
        }
        val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
            if (it != null) bannerUri = it
        }

        AlertDialog(
            onDismissRequest = { showCreateChannel = false },
            containerColor = ChillSurface,
            title = { Text("Create Your Channel", color = ChillWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = chName,
                        onValueChange = { chName = it },
                        label = { Text("Channel Name *") },
                        singleLine = true,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chHandle,
                        onValueChange = { chHandle = it },
                        label = { Text("Unique Handle (@name) *") },
                        singleLine = true,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = chDesc,
                        onValueChange = { chDesc = it },
                        label = { Text("Description") },
                        minLines = 2,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (logoUri != null) "Logo ✓" else "Logo", color = ChillWhite)
                        }
                        OutlinedButton(
                            onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (bannerUri != null) "Banner ✓" else "Banner", color = ChillWhite)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateChannel(chName, chHandle, chDesc, logoUri, bannerUri)
                        showCreateChannel = false
                    },
                    enabled = chName.trim().length >= 2 && chHandle.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateChannel = false }) { Text("Cancel", color = ChillMuted) }
            }
        )
    }

    // Create Playlist Dialog
    if (showCreatePlaylist) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = ChillSurface,
            title = { Text("New Playlist", color = ChillWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Playlist Title") },
                        singleLine = true,
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        colors = chillFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreatePlaylist(title, desc)
                            showCreatePlaylist = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = ChillMuted) }
            }
        )
    }

    // Playlist Videos Viewer Dialog
    selectedPlaylist?.let { pl ->
        val items = allPublicVideos.filter { it.id in pl.videoIds }
        AlertDialog(
            onDismissRequest = { selectedPlaylist = null },
            containerColor = ChillSurface,
            title = { Text(pl.title, color = ChillWhite) },
            text = {
                if (items.isEmpty()) {
                    Text("No public videos currently in this playlist.", color = ChillMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items.forEach { vid ->
                            Surface(
                                color = ChillBlack,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPlaylist = null
                                        onVideoClick(vid)
                                    }
                            ) {
                                Text(
                                    text = "${vid.title} • ${vid.channelName}",
                                    color = ChillWhite,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPlaylist = null }) { Text("Close", color = ChillCrimson) }
            }
        )
    }
}
