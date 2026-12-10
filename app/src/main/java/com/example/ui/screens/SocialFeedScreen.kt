package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.PostComment
import com.example.data.model.SocialPost
import com.example.data.model.UiState
import com.example.i18n.LocalStrings
import com.example.ui.components.CrownAvatarFrame
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonMagenta
import com.example.utils.MediaUtils
import kotlinx.coroutines.launch

@Composable
fun SocialFeedScreen(
    postsState: UiState<List<SocialPost>>,
    comments: List<PostComment>,
    activeCommentsPostId: String?,
    onCreatePost: (caption: String, mediaType: String, mediaPreviewData: String?, videoDurationSec: Long) -> Unit,
    onToggleLike: (String) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onSharePost: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current

    var caption by remember { mutableStateOf("") }
    var selectedMediaType by remember { mutableStateOf("TEXT") }
    var mediaPreviewData by remember { mutableStateOf<String?>(null) }
    var localVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoDurationSec by remember { mutableLongStateOf(0L) }
    var mediaWarning by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = MediaUtils.compressImageUriToDataUrl(context, uri)
                if (compressed != null) {
                    selectedMediaType = "PHOTO"
                    mediaPreviewData = compressed
                    localVideoUri = null
                    videoDurationSec = 0L
                    mediaWarning = null
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = MediaUtils.extractShortVideoInfo(context, uri)
                if (info != null) {
                    selectedMediaType = "VIDEO"
                    mediaPreviewData = info.previewBase64
                    localVideoUri = uri
                    videoDurationSec = info.durationSec
                    mediaWarning = if (!info.isValidDuration) {
                        "Clip trimmed to 5–10s preview window (${info.durationSec}s)"
                    } else null
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.createPost, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = { Text(strings.postPlaceholder) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_caption_input")
                    )

                    if (localVideoUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(localVideoUri)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                        }
                                    }
                                }
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonMagenta,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "${videoDurationSec}s CLIP",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else if (!mediaPreviewData.isNullOrBlank()) {
                        val bmp = remember(mediaPreviewData) { MediaUtils.decodeDataUrlToBitmap(mediaPreviewData) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected post photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }

                    if (mediaWarning != null) {
                        Text(mediaWarning!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pickPhoto)
                        }
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pickVideoShort)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (caption.isNotBlank() || mediaPreviewData != null) {
                                    onCreatePost(
                                        caption.ifBlank { "New moment on RAZIB PLACE!" },
                                        selectedMediaType,
                                        mediaPreviewData,
                                        videoDurationSec
                                    )
                                    caption = ""
                                    selectedMediaType = "TEXT"
                                    mediaPreviewData = null
                                    localVideoUri = null
                                    videoDurationSec = 0L
                                    mediaWarning = null
                                }
                            },
                            modifier = Modifier.testTag("publish_post_button")
                        ) {
                            Text(strings.publishPost)
                        }
                    }
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(postsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val posts = postsState.data
                if (posts.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Be the first to share a photo or 5–10s gaming clip on RAZIB PLACE!",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        SocialPostCard(
                            post = post,
                            likeLabel = strings.likeLabel,
                            commentLabel = strings.commentLabel,
                            shareLabel = strings.shareLabel,
                            onLike = { onToggleLike(post.id) },
                            onComment = { onOpenComments(post.id) },
                            onShare = { onSharePost(post.id) }
                        )
                    }
                }
            }
        }
    }

    if (activeCommentsPostId != null) {
        var commentText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { onOpenComments(null) },
            title = { Text(strings.commentLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (comments.isEmpty()) {
                        Text("No comments yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        comments.forEach { c ->
                            Column {
                                Text(c.authorName, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                Text(c.text, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            placeholder = { Text("Write a comment...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (commentText.isNotBlank()) {
                                onAddComment(activeCommentsPostId, commentText)
                                commentText = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post Comment", tint = ElectricCyan)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onOpenComments(null) }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SocialPostCard(
    post: SocialPost,
    likeLabel: String,
    commentLabel: String,
    shareLabel: String,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit
) {
    val bmp = remember(post.mediaPreviewData) { MediaUtils.decodeDataUrlToBitmap(post.mediaPreviewData) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CrownAvatarFrame(
                    displayName = post.authorName,
                    avatarDataUrl = post.authorAvatarUrl,
                    crownStyleRaw = post.authorCrown,
                    verified = post.authorVerified,
                    size = 42.dp
                )
                Column {
                    Text(post.authorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (post.mediaType == "VIDEO") "🎬 ${post.videoDurationSec}s Short Clip" else post.mediaType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                Text(post.caption, style = MaterialTheme.typography.bodyLarge)
            }

            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Post media",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (post.mediaType == "VIDEO") {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = "Video clip",
                                tint = ElectricCyan,
                                modifier = Modifier.size(54.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonMagenta,
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                        ) {
                            Text(
                                text = "${post.videoDurationSec}s VIDEO",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onLike).padding(8.dp)
                ) {
                    Icon(Icons.Filled.Favorite, contentDescription = likeLabel, tint = NeonMagenta, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("${post.likesCount} $likeLabel", style = MaterialTheme.typography.labelMedium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onComment).padding(8.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = commentLabel, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("${post.commentsCount} $commentLabel", style = MaterialTheme.typography.labelMedium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onShare).padding(8.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = shareLabel, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("${post.sharesCount} $shareLabel", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
