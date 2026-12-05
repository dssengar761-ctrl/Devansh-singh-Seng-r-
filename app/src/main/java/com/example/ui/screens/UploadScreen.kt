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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Channel
import com.example.data.model.StoryMediaType
import com.example.data.model.UploadProgressState
import com.example.data.model.VideoFormat
import com.example.data.model.VideoVisibility
import com.example.ui.theme.ChillBlack
import com.example.ui.theme.ChillCrimson
import com.example.ui.theme.ChillMuted
import com.example.ui.theme.ChillOutline
import com.example.ui.theme.ChillSuccess
import com.example.ui.theme.ChillSurface
import com.example.ui.theme.ChillSurfaceElevated
import com.example.ui.theme.ChillWhite

enum class CreateMode { VIDEO, SHORT, STORY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    myChannel: Channel?,
    categories: List<String>,
    uploadState: UploadProgressState,
    initialMode: CreateMode = CreateMode.VIDEO,
    onCreateChannelClick: () -> Unit,
    onUploadVideo: (
        title: String,
        description: String,
        category: String,
        tagsRaw: String,
        format: VideoFormat,
        visibility: VideoVisibility,
        localUri: Uri?,
        remoteUrl: String,
        thumbnailUri: Uri?
    ) -> Unit,
    onUploadStory: (
        mediaType: StoryMediaType,
        localUri: Uri?,
        remoteUrl: String,
        caption: String
    ) -> Unit,
    onResetUploadState: () -> Unit,
    isGuest: Boolean = false,
    onSignInClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    // Video/Short fields
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember(categories) {
        mutableStateOf(categories.firstOrNull() ?: "Entertainment")
    }
    var tagsRaw by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf(VideoVisibility.PUBLIC) }
    var sourceTab by remember { mutableIntStateOf(0) } // 0 = Device Gallery, 1 = Cloud/PC URL
    var localVideoUri by remember { mutableStateOf<Uri?>(null) }
    var remoteVideoUrl by remember { mutableStateOf("") }
    var customThumbnailUri by remember { mutableStateOf<Uri?>(null) }

    // Story fields
    var storyMediaType by remember { mutableStateOf(StoryMediaType.PHOTO) }
    var storyLocalUri by remember { mutableStateOf<Uri?>(null) }
    var storyRemoteUrl by remember { mutableStateOf("") }
    var storyCaption by remember { mutableStateOf("") }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) localVideoUri = uri }

    val thumbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) customThumbnailUri = uri }

    val storyPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) storyLocalUri = uri }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChillBlack)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Create Studio",
            style = MaterialTheme.typography.headlineLarge,
            color = ChillWhite
        )

        if (isGuest) {
            Surface(
                color = ChillSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ChillCrimson.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = ChillCrimson,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Sign In to Create & Upload",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChillWhite
                    )
                    Text(
                        text = "You're watching as a guest. Sign in with Google to create your Chill Hub channel and publish Videos, Shorts, and 24h Stories.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChillMuted
                    )
                    Button(
                        onClick = onSignInClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guest_upload_signin_button")
                    ) {
                        Text("Sign in with Google", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        // Mode Switcher: Video / Short / Story
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CreateMode.entries.forEachIndexed { idx, item ->
                SegmentedButton(
                    selected = mode == item,
                    onClick = {
                        mode = item
                        onResetUploadState()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = CreateMode.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ChillCrimson,
                        activeContentColor = ChillWhite,
                        inactiveContainerColor = ChillSurface,
                        inactiveContentColor = ChillMuted
                    ),
                    modifier = Modifier.testTag("create_mode_${item.name}")
                ) {
                    Text(
                        text = when (item) {
                            CreateMode.VIDEO -> "Video"
                            CreateMode.SHORT -> "Short / Reel"
                            CreateMode.STORY -> "24h Story"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Upload Progress Card
        if (uploadState.active || uploadState.completedVideoId != null || uploadState.error != null) {
            Surface(
                color = ChillSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ChillOutline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uploadState.error ?: uploadState.stageLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            uploadState.error != null -> ChillCrimson
                            uploadState.completedVideoId != null -> ChillSuccess
                            else -> ChillWhite
                        }
                    )
                    if (uploadState.active) {
                        LinearProgressIndicator(
                            progress = { uploadState.progress.coerceIn(0f, 1f) },
                            color = ChillCrimson,
                            trackColor = ChillOutline,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }

        if (mode != CreateMode.STORY && myChannel == null) {
            Surface(
                color = ChillSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ChillCrimson.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Create Your Channel First",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChillWhite
                    )
                    Text(
                        text = "Videos and Shorts publish under your unique Chill Hub channel handle. Set up your channel in seconds.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChillMuted
                    )
                    Button(
                        onClick = onCreateChannelClick,
                        colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("upload_create_channel_cta")
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Create Channel", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Column
        }

        if (mode == CreateMode.STORY) {
            // Story Upload Flow
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                StoryMediaType.entries.forEachIndexed { idx, item ->
                    SegmentedButton(
                        selected = storyMediaType == item,
                        onClick = {
                            storyMediaType = item
                            storyLocalUri = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ChillWhite,
                            activeContentColor = ChillBlack,
                            inactiveContainerColor = ChillSurface,
                            inactiveContentColor = ChillMuted
                        )
                    ) {
                        Text(if (item == StoryMediaType.PHOTO) "Photo Story" else "Video Story")
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    val req = if (storyMediaType == StoryMediaType.PHOTO) {
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    } else {
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    }
                    storyPicker.launch(req)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("story_pick_media_button")
            ) {
                Icon(
                    imageVector = if (storyMediaType == StoryMediaType.PHOTO) Icons.Default.Image else Icons.Default.VideoFile,
                    contentDescription = null,
                    tint = ChillCrimson
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (storyLocalUri != null) "Media Selected ✓" else "Pick ${storyMediaType.name.lowercase()} from Device",
                    color = ChillWhite
                )
            }

            OutlinedTextField(
                value = storyRemoteUrl,
                onValueChange = { storyRemoteUrl = it },
                label = { Text("Or paste HTTPS media URL (optional)") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = ChillMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = chillFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = storyCaption,
                onValueChange = { storyCaption = it },
                label = { Text("Story Caption") },
                placeholder = { Text("What are you working on today?") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = chillFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_caption_input")
            )

            Button(
                onClick = {
                    onUploadStory(storyMediaType, storyLocalUri, storyRemoteUrl, storyCaption)
                    storyCaption = ""
                    storyLocalUri = null
                    storyRemoteUrl = ""
                },
                enabled = !uploadState.active && (storyLocalUri != null || storyRemoteUrl.isNotBlank()),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_story_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Share 24h Story", fontWeight = FontWeight.Bold)
            }
        } else {
            // Video / Short Upload Flow
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Mobile Gallery", "PC / Cloud URL").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = sourceTab == idx,
                        onClick = { sourceTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = ChillWhite,
                            activeContentColor = ChillBlack,
                            inactiveContainerColor = ChillSurface,
                            inactiveContentColor = ChillMuted
                        )
                    ) {
                        Text(label)
                    }
                }
            }

            if (sourceTab == 0) {
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Default.VideoFile, contentDescription = null, tint = ChillCrimson)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (localVideoUri != null) {
                            "Video Selected ✓ (${localVideoUri?.lastPathSegment ?: "Ready"})"
                        } else {
                            "Select ${if (mode == CreateMode.SHORT) "Vertical Short" else "Video"} from Device"
                        },
                        color = ChillWhite
                    )
                }
            } else {
                OutlinedTextField(
                    value = remoteVideoUrl,
                    onValueChange = { remoteVideoUrl = it },
                    label = { Text("Direct Video Stream URL (MP4 / HLS)") },
                    placeholder = { Text("https://.../video.mp4") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = ChillMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = chillFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remote_video_url_input")
                )
            }

            OutlinedButton(
                onClick = {
                    thumbPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pick_thumbnail_button")
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = ChillWhite)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (customThumbnailUri != null) "Custom Thumbnail Selected ✓" else "Upload Custom Thumbnail (Optional)",
                    color = ChillWhite
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title *") },
                placeholder = { Text("Give your ${if (mode == CreateMode.SHORT) "Short" else "video"} a catchy title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = chillFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_title_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                placeholder = { Text("Tell viewers about your video...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                colors = chillFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_description_input")
            )

            Text("Category", style = MaterialTheme.typography.titleMedium, color = ChillWhite)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ChillSurface,
                            labelColor = ChillMuted,
                            selectedContainerColor = ChillCrimson,
                            selectedLabelColor = ChillWhite
                        )
                    )
                }
            }

            OutlinedTextField(
                value = tagsRaw,
                onValueChange = { tagsRaw = it },
                label = { Text("Tags (comma separated)") },
                placeholder = { Text("gaming, chill, vlog, 4k") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = chillFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_tags_input")
            )

            Text("Visibility", style = MaterialTheme.typography.titleMedium, color = ChillWhite)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VideoVisibility.entries.forEach { vis ->
                    val selected = visibility == vis
                    Surface(
                        color = if (selected) ChillCrimson else ChillSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, if (selected) ChillCrimson else ChillOutline, RoundedCornerShape(12.dp))
                            .clickable { visibility = vis }
                            .testTag("visibility_${vis.name}")
                    ) {
                        Text(
                            text = vis.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = ChillWhite,
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val format = if (mode == CreateMode.SHORT) VideoFormat.SHORT else VideoFormat.VIDEO
                    onUploadVideo(
                        title,
                        description,
                        selectedCategory,
                        tagsRaw,
                        format,
                        visibility,
                        if (sourceTab == 0) localVideoUri else null,
                        if (sourceTab == 1) remoteVideoUrl else "",
                        customThumbnailUri
                    )
                },
                enabled = !uploadState.active &&
                    title.isNotBlank() &&
                    ((sourceTab == 0 && localVideoUri != null) || (sourceTab == 1 && remoteVideoUrl.isNotBlank())),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ChillCrimson),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("publish_video_button")
            ) {
                Icon(
                    imageVector = if (mode == CreateMode.SHORT) Icons.Default.Bolt else Icons.Default.CloudUpload,
                    contentDescription = null
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (mode == CreateMode.SHORT) "Publish Short" else "Publish Video",
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun chillFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ChillCrimson,
    unfocusedBorderColor = ChillOutline,
    focusedContainerColor = ChillSurface,
    unfocusedContainerColor = ChillSurface,
    focusedTextColor = ChillWhite,
    unfocusedTextColor = ChillWhite,
    focusedLabelColor = ChillCrimson,
    unfocusedLabelColor = ChillMuted
)
