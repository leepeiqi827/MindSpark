package com.example.mindspark.mood

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mindspark.BuildConfig
import com.example.mindspark.MoodEntry
import com.example.mindspark.containsSensitiveContent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlin.collections.indexOfFirst


// =====================================================================
// 1) Supabase client (one shared instance for the whole app)
// =====================================================================
object SupabaseProvider {
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY
        ) {
            install(Postgrest)
        }
    }
}

// =====================================================================
// 2) Row shapes that match the MoodLog columns
// =====================================================================
private val MOOD_TYPES = listOf("Happy", "Good", "Neutral", "Angry", "Sad")

// date_logged can be a timestamp ("2026-12-04T00:00:00+00:00") or a plain date ("2026-12-04")
private fun parseLogDate(value: String): LocalDate =
    try {
        OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
    } catch (e: Exception) {
        LocalDate.parse(value.take(10))
    }

@Serializable
private data class MoodRow(
    @SerialName("mood_id") val moodId: String,
    @SerialName("mood_type") val moodType: String,
    val description: String,
    @SerialName("is_flagged") val isFlagged: Boolean,
    @SerialName("date_logged") val dateLogged: String      // "2026-12-04T00:00:00+00:00"
) {
    fun toEntry() = MoodEntry(
        id = moodId,
        moodIndex = MOOD_TYPES.indexOf(moodType).coerceAtLeast(0),
        note = description,
        date = parseLogDate(dateLogged),
        flagged = isFlagged
    )
}

@Serializable
private data class MoodInsert(
    @SerialName("mood_type") val moodType: String,
    val description: String,
    @SerialName("is_flagged") val isFlagged: Boolean,
    @SerialName("date_logged") val dateLogged: String
)

// =====================================================================
// 3) Repository: the only place that talks to Supabase
// =====================================================================
class MoodRepository(
    private val client: SupabaseClient = SupabaseProvider.client
) {
    private val table = "mood_log"

    suspend fun fetchAll(): List<MoodEntry> {
        val result = client.from(table).select { order("date_logged", Order.DESCENDING) }  // newest first
        Log.d("MoodRepository", "raw response: ${result.data}")   // helps debugging
        return result.decodeList<MoodRow>().map { it.toEntry() }
    }

      suspend fun insert(moodIndex: Int, note: String, flagged: Boolean) {
        client.from(table)
            .insert(MoodInsert(MOOD_TYPES[moodIndex], note, flagged, Instant.now().toString()))
    }

    suspend fun update(id: String, moodIndex: Int, note: String, flagged: Boolean) {
        client.from(table).update({
            set("mood_type", MOOD_TYPES[moodIndex])
            set("description", note)
            set("is_flagged", flagged)
        }) {
            filter { eq("mood_id", id) }
        }
    }

    suspend fun delete(id: String) {
        client.from(table).delete {
            filter { eq("mood_id", id) }
        }
    }
}

// =====================================================================
// 4) MoodViewModel
// =====================================================================
class MoodViewModel(
    private val repo: MoodRepository = MoodRepository()
) : ViewModel() {

    val entries: SnapshotStateList<MoodEntry> = mutableStateListOf()

    var error by mutableStateOf<String?>(null)

    init { load() }

    private suspend fun refresh() {
        val fromDb = repo.fetchAll()
        entries.clear()
        entries.addAll(fromDb)
    }

    private fun load() {
        viewModelScope.launch {
            try {
                refresh()
            } catch (e: Exception) {
                Log.e("MoodViewModel", "load failed", e)
                error = "Could not load: ${e.message}"
            }
        }
    }

    /** Returns true if the note is flagged (UI shows the support dialog immediately). */
    fun add(moodIndex: Int, note: String): Boolean {
        val flagged = containsSensitiveContent(note)
        viewModelScope.launch {
            try {
                repo.insert(moodIndex, note.trim(), flagged)
                refresh()                      // reload so History shows the saved row
            } catch (e: Exception) {
                Log.e("MoodViewModel", "add failed", e)
                error = "Could not save: ${e.message}"
            }
        }
        return flagged
    }

    /** Returns true if this edit newly flagged the entry. */
    fun update(id: String, moodIndex: Int, note: String): Boolean {
        val old = entries.firstOrNull { it.id == id } ?: return false
        // Once flagged, an entry stays flagged
        val flagged = old.flagged || containsSensitiveContent(note)
        viewModelScope.launch {
            try {
                repo.update(id, moodIndex, note.trim(), flagged)
                val i = entries.indexOfFirst { it.id == id }
                if (i >= 0) {
                    entries[i] = old.copy(moodIndex = moodIndex, note = note.trim(), flagged = flagged)
                }
            } catch (e: Exception) {
                Log.e("MoodViewModel", "update failed", e)
                error = "Could not update your entry."
            }
        }
        return flagged && !old.flagged
    }

    fun delete(id: String) {
        viewModelScope.launch {
            try {
                repo.delete(id)
                entries.removeAll { it.id == id }
            } catch (e: Exception) {
                Log.e("MoodViewModel", "delete failed", e)
                error = "Could not delete your entry."
            }
        }
    }
}
