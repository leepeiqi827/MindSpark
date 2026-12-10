package com.example.mindspark.counsellor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mindspark.data.VIDEO_CATEGORIES
import com.example.mindspark.data.Video
import com.example.mindspark.data.VideoRepository
import com.example.mindspark.data.youtubeIdOf
import kotlinx.coroutines.launch

private val VideoTeal = Color(0xFF1B8DA3)
private val VideoError = Color(0xFFD32F2F)
private val VideoSuccess = Color(0xFF2E7D32)

//Video Library Manager: upload form on top, list of published videos below
@Composable
fun CounsellorVideoScreen(onBack: (() -> Unit)? = null) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(VIDEO_CATEGORIES.first()) }
    var url by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    //true = message is an error (red), false = success message (green)
    var messageIsError by remember { mutableStateOf(true) }
    var deleteTarget by remember { mutableStateOf<Video?>(null) }
    var isUploading by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    val videos = remember { mutableStateListOf<Video>() }
    val scope = rememberCoroutineScope()

    //Loads the published videos from the Supabase video table
    suspend fun reload() {
        runCatching { VideoRepository.loadVideos() }
            .onSuccess { videos.clear(); videos.addAll(it) }
            .onFailure { messageIsError = true; message = "Could not load the videos." }
        isLoading = false
    }
    LaunchedEffect(Unit) { reload() }

    //Validate the form, then save the video to Supabase
    fun uploadVideo() {
        val cleanUrl = url.trim()
        val cleanDuration = duration.trim()
        when {
            title.isBlank() -> {
                messageIsError = true
                message = "Please enter a video title"
            }
            youtubeIdOf(cleanUrl) == null -> {
                messageIsError = true
                message = "Please enter a valid YouTube video link."
            }
            cleanDuration.isNotEmpty() && !Regex("^\\d{1,2}:\\d{2}$").matches(cleanDuration) -> {
                messageIsError = true
                message = "Duration must look like 5:00"
            }
            else -> scope.launch {
                isUploading = true
                VideoRepository.addVideo(title.trim(), category, cleanUrl, cleanDuration.ifEmpty { null }).fold(
                    onSuccess = {
                        title = ""
                        url = ""
                        duration = ""
                        messageIsError = false
                        message = "Video uploaded successfully."
                        reload()
                    },
                    onFailure = {
                        messageIsError = true
                        message = it.message ?: "Upload failed. Please try again."
                    }
                )
                isUploading = false
            }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFC6EEE8), Color(0xFFE3F6F5))))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(Modifier.fillMaxWidth()) {
                    if (onBack != null) {
                        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart))
                        { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
                    Text(
                        "Video Library Manager",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                        textAlign = TextAlign.Center
                    )
                }
            }

            //Upload card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Upload Relaxation Video",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = "Add guided-meditation or stress-relief videos",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFD4EEF2)
                            ) {
                                Text(
                                    text = "Video Table",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = VideoTeal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Video Title",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; message = null },
                            placeholder = { Text("e.g. 5-Min Calm Breathing Guide", fontSize = 12.sp) },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text("Category", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(8.dp))
                                CategoryDropdown(category) { category = it }
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Video URL", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = url,
                                    onValueChange = { url = it; message = null },
                                    shape = RoundedCornerShape(16.dp),
                                    placeholder = { Text("https://youtube.com/...", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Duration (optional)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = duration,
                            onValueChange = { duration = it; message = null },
                            placeholder = { Text("e.g. 5:00", fontSize = 12.sp) },
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        message?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                it,
                                color = if (messageIsError) VideoError else VideoSuccess,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { uploadVideo() },
                            enabled = !isUploading,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VideoTeal)
                        ) {
                            if (isUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Upload Video Content", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            //Published videos card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Published Relaxation Videos", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        when {
                            isLoading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                            videos.isEmpty() ->
                                Text("No videos published yet.", color = Color.Gray, fontSize = 13.sp)
                        }
                        videos.forEachIndexed { index, video ->
                            VideoRow(index, video) { deleteTarget = video }
                        }
                    }
                }
            }
        }
    }

    //Delete confirmation dialog
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete video?") },
            text = { Text("This video will be removed from the library for all students.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = VideoError),
                    onClick = {
                        deleteTarget = null
                        scope.launch {
                            VideoRepository.deleteVideo(target.id).fold(
                                onSuccess = {
                                    videos.remove(target)
                                    messageIsError = false
                                    message = "Video deleted successfully."
                                },
                                onFailure = {
                                    messageIsError = true
                                    message = "Could not delete the video."
                                }
                            )
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

//One row of the published list: play icon, title,"V001 - Category (duration)" and a delete icon
@Composable
private fun VideoRow(index: Int, video: Video, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF3FBFB),
        border = BorderStroke(1.dp, VideoTeal)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).background(VideoTeal, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Video", tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    video.title,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "V%03d - %s (%s)".format(
                        index + 1, video.category, video.duration.ifBlank { "--:--" }
                    ),
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.DarkGray)
            }
        }
    }
}

//Simple dropdown for the video category
@Composable
private fun CategoryDropdown(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(10.dp)
        ) {
            Text(selected, fontSize = 12.sp, color = Color.Black, modifier = Modifier.weight(1f), maxLines = 1)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Open menu", tint = Color.Black)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            VIDEO_CATEGORIES.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = { onSelect(option); expanded = false }
                )
            }
        }
    }
}

@Preview
@Composable
fun CounsellorVideoScreenPreview() {
    CounsellorVideoScreen()
}
