package com.example.mindspark.data

import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One category list shared by the counsellor upload form and the student filter. */
val VIDEO_CATEGORIES = listOf("Meditation", "Relaxation Music", "Yoga", "Stress")
const val FAVOURITES_FILTER = "Favourites"

/** Pulls the 11-character YouTube id out of watch / youtu.be / embed / shorts links. */
fun youtubeIdOf(url: String): String? =
    Regex("""(?:youtube\.com/(?:watch\?(?:.*&)?v=|embed/|shorts/|live/)|youtu\.be/)([A-Za-z0-9_-]{11})""")
        .find(url)?.groupValues?.get(1)

data class Video(
    val id: String,
    val title: String,
    val category: String,
    val url: String,
    val duration: String,    // empty when the counsellor did not enter one
    val uploader: String
) {
    val youtubeId: String? get() = youtubeIdOf(url)
    val thumbnailUrl: String? get() = youtubeId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
}

@Serializable
private data class VideoRow(
    @SerialName("video_id") val videoId: String,
    val title: String,
    val category: String,
    @SerialName("video_url") val videoUrl: String,
    val duration: String? = null,
    @SerialName("uploaded_by") val uploadedBy: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
private data class NewVideo(
    val title: String,
    val category: String,
    @SerialName("video_url") val videoUrl: String,
    val duration: String? = null
)

@Serializable
private data class SavedRow(
    @SerialName("user_id") val userId: String,
    @SerialName("video_id") val videoId: String
)

object VideoRepository {

    suspend fun loadVideos(): List<Video> {
        val names = supabase.from("profiles").select().decodeList<ProfileRow>()
            .associate { it.id to (it.username ?: "Counsellor") }
        return supabase.from("video").select().decodeList<VideoRow>()
            .sortedBy { it.createdAt ?: "" }
            .map {
                Video(
                    id = it.videoId,
                    title = it.title,
                    category = it.category,
                    url = it.videoUrl,
                    duration = it.duration ?: "",
                    uploader = names[it.uploadedBy] ?: "Counsellor"
                )
            }
    }

    // ---------------- Favourites ----------------

    suspend fun savedIds(): Set<String> {
        val me = ProfileRepository.currentUserId() ?: return emptySet()
        return runCatching {
            supabase.from("saved_video").select { filter { eq("user_id", me) } }
                .decodeList<SavedRow>().map { it.videoId }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun setFavourite(videoId: String, favourite: Boolean): Result<Unit> = runCatching {
        val me = ProfileRepository.currentUserId() ?: error("Not logged in")
        if (favourite) {
            supabase.from("saved_video").insert(SavedRow(me, videoId))
        } else {
            supabase.from("saved_video").delete {
                filter { eq("user_id", me); eq("video_id", videoId) }
            }
        }
        Unit
    }

    // ---------------- Counsellor side ----------------

    suspend fun addVideo(
        title: String,
        category: String,
        url: String,
        duration: String?
    ): Result<Unit> = runCatching {
            supabase.from("video").insert(NewVideo(title, category, url, duration))
            Unit
        }
    suspend fun updateVideo(
        videoId: String,
        title: String,
        category: String,
        url: String,
        duration: String?
    ): Result<Unit> = runCatching {
        supabase.from("video").update({
            set("title", title)
            set("category", category)
            set("video_url", url)
            set("duration", duration)
        }) { filter { eq("video_id", videoId) } }
        Unit
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> = runCatching {
        supabase.from("video").delete { filter { eq("video_id", videoId) } }
        Unit
    }
}
