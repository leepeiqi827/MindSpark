package com.example.mindspark.video

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mindspark.data.FAVOURITES_FILTER
import com.example.mindspark.data.VIDEO_CATEGORIES
import com.example.mindspark.data.Video
import com.example.mindspark.data.VideoRepository
import kotlinx.coroutines.launch

internal val VideoDeepTeal = Color(0xFF0F5C6B)
internal val VideoFilterTeal = Color(0xFF1B8DA3)
internal val VideoCardBg = Color(0xFFCCE7EA)
internal val VideoPageBrush = Brush.linearGradient(listOf(Color(0xFFC9F1F7), Color(0xFFE2F8EE)))

/** Relaxation Video page: search, category filter (incl. Favourites) and a grid of videos. */
@Composable
fun VideoScreen(onBack: () -> Unit, onPlay: (Video) -> Unit) {
    val scope = rememberCoroutineScope()
    var videos by remember { mutableStateOf<List<Video>?>(null) }
    var saved by remember { mutableStateOf<Set<String>>(emptySet()) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        videos = runCatching { VideoRepository.loadVideos() }.getOrDefault(emptyList())
        saved = VideoRepository.savedIds()
    }

    fun toggleFavourite(v: Video) {
        val nowFavourite = v.id !in saved
        saved = if (nowFavourite) saved + v.id else saved - v.id   // update the heart right away
        scope.launch {
            if (VideoRepository.setFavourite(v.id, nowFavourite).isFailure) {
                saved = if (nowFavourite) saved - v.id else saved + v.id   // undo if saving failed
            }
        }
    }

    Box(Modifier.fillMaxSize().background(VideoPageBrush)) {
        val list = videos
        if (list == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            val q = query.trim()
            val shown = list.filter { v ->
                (q.isEmpty() || v.title.contains(q, ignoreCase = true) || v.uploader.contains(q, ignoreCase = true)) &&
                        when (filter) {
                            null -> true
                            FAVOURITES_FILTER -> v.id in saved
                            else -> v.category.equals(filter, ignoreCase = true)
                        }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ----- Top bar -----
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text("Relaxation Video", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // ----- Search -----
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFE3E8E8),
                            unfocusedContainerColor = Color(0xFFE3E8E8),
                            focusedBorderColor = VideoFilterTeal,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                }

                // ----- Filter button + dropdown -----
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box {
                        Button(
                            onClick = { menuOpen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = VideoFilterTeal),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(filter ?: "Filter", fontWeight = FontWeight.SemiBold)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            (listOf(FAVOURITES_FILTER) + VIDEO_CATEGORIES).forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            option,
                                            fontWeight = if (option == filter) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    // tapping the selected option again clears the filter
                                    onClick = { filter = if (option == filter) null else option; menuOpen = false }
                                )
                            }
                        }
                    }
                }

                // ----- Nothing found -----
                if (shown.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = when {
                                filter == FAVOURITES_FILTER -> "No favourite videos yet. Tap a heart to save one."
                                list.isEmpty() -> "No videos yet."
                                else -> "No videos found."
                            },
                            color = Color.Gray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                        )
                    }
                }

                // ----- Videos -----
                items(shown, key = { it.id }) { video ->
                    VideoCard(
                        video = video,
                        favourite = video.id in saved,
                        showHeart = true,
                        onToggleFavourite = { toggleFavourite(video) },
                        onPlay = { onPlay(video) }
                    )
                }
            }
        }
    }
}

/** One video tile: thumbnail with duration + heart, title, uploader and a play button. */
@Composable
internal fun VideoCard(
    video: Video,
    favourite: Boolean,
    showHeart: Boolean,
    onToggleFavourite: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable { onPlay() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = VideoCardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF8FB8C4))) {
                if (video.thumbnailUrl != null) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (video.duration.isNotBlank()) {
                    Text(
                        text = video.duration,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .background(VideoDeepTeal.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (showHeart) {
                    Icon(
                        imageVector = if (favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (favourite) "Remove from favourites" else "Add to favourites",
                        tint = if (favourite) Color(0xFFE53935) else Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clickable { onToggleFavourite() }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = video.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = VideoDeepTeal,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = video.uploader,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF9AA5A8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier.size(38.dp).background(VideoDeepTeal, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White)
                }
            }
        }
    }
}
