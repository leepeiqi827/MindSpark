package com.example.mindspark


import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.White
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.window.DialogProperties
import com.example.mindspark.mood.MoodViewModel
import androidx.compose.ui.platform.LocalConfiguration

// Colors
private val Teal = Color(0xFF1A9BB5)
private val TealDark = Color(0xFF0E7C93)
private val BgTop = Color(0xFFE6F6F4)
private val BgBottom = Color(0xFFBFEAF0)
private val Red = Color(0xFFE53935)

// Data
data class Mood(
    @DrawableRes val imageRes: Int,
    val label: String,
    val color: Color,
    val encouragement: String
)

private val moods = listOf(
    Mood(
        R.drawable.mood_happy,
        "Happy",
        Color(0xFFFFBE91),
        "It's wonderful to see you doing well!\nTake a moment to enjoy what made today good."
    ),
    Mood(
        R.drawable.mood_smile,
        "Good",
        Color(0xFFFFE39A),
        "Glad you're having a good day! Keep doing the things that lift you up."
    ),
    Mood(
        R.drawable.mood_neutral,
        "Neutral",
        Color(0xFFBCE3BE),
        "An okay day is still a day you showed up. A short break or some rest can help."
    ),
    Mood(
        R.drawable.mood_angry,
        "Angry",
        Color(0xFFF5A4A4),
        "Feeling frustrated is valid. Try a few slow breaths or a short walk and be kind to yourself."
    ),
    Mood(
        R.drawable.mood_sad,
        "Sad",
        Color(0xFFADCFF0),
        "It's okay to have a hard day. You're not alone and talking to a friend or counsellor can help."
    ),
)
private const val ANGRY = 3
private const val SAD = 4

data class MoodEntry(
    val id: String,
    val moodIndex: Int,
    val note: String,
    val date: LocalDate,
    val flagged: Boolean    // true = visible to authorized counsellors
)

// Sensitive content detection
private enum class MoodDialog { None, Positive, Sensitive }

private val sensitivePhrases = listOf(
    "die", "dying", "suicide", "suicidal", "kill", "end my life",
    "end it all", "want to die", "hurt myself", "harm myself", "self harm",
    "self-harm", "cut my", "better off dead", "don't want to live",
    "do not want to live", "no reason to live", "give up on life"
)

// \b = whole-word match, so "die" matches but "diet" or "studied" do not
private val sensitiveRegex = Regex(
    sensitivePhrases.joinToString("|") { "\\b" + Regex.escape(it) + "\\b" },
    RegexOption.IGNORE_CASE
)

fun containsSensitiveContent(note: String): Boolean =
    sensitiveRegex.containsMatchIn(note.replace('’', '\'')) // normalise curly apostrophes

// ====================
//     Main Screen
// ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodTrackerScreen(
    viewModel: MoodViewModel = viewModel(),
    onBack: () -> Unit = {},
    onBookCounsellor: () -> Unit = {},
    onWatchVideos: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    LaunchedEffect(viewModel.error) {
        viewModel.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.error = null
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.background(Brush.verticalGradient(listOf(BgTop, BgBottom))),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mood Tracker", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent)
            )
        },

    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .fillMaxSize()
        ) {
            Spacer(Modifier.height(8.dp))
            SegmentedTabs(listOf("Log", "History", "Report"), selectedTab) {
                selectedTab = it
            }
            Spacer(Modifier.height(16.dp))

            when (selectedTab) {
                0 -> LogTab(
                    onSave = { mood, note -> viewModel.add(mood, note) },
                    onBookCounsellor = onBookCounsellor,
                    onWatchVideos = onWatchVideos,
                    modifier = Modifier.weight(1f)
                )

                1 -> HistoryTab(
                    entries = viewModel.entries,
                    onUpdate = { id, mood, note -> viewModel.update(id, mood, note) },
                    onDelete = { viewModel.delete(it) },
                    onBookCounsellor = onBookCounsellor,
                    onWatchVideos = onWatchVideos,
                    modifier = Modifier.weight(1f)
                )

                else -> ReportTab(
                    entries = viewModel.entries,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ====================
//     Log Tab
// ====================
private data class SaveResult(val moodIndex: Int, val flagged: Boolean)

@Composable
private fun LogTab(
    onSave: (moodIndex: Int, note: String) -> Boolean,
    onBookCounsellor: () -> Unit,
    onWatchVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMood by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<SaveResult?>(null) }

    val locale = LocalConfiguration.current.locales[0]
    val today = remember(locale) {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale))
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("How are you feeling today?", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(
            today,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            color = Color.Gray,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(12.dp))
        MoodCard(selectedMood) { selectedMood = it }

        Spacer(Modifier.height(16.dp))
        Text("Note", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            placeholder = { Text("Note: Describe why...") },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            colors = noteFieldColors()
        )

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val flagged = onSave(selectedMood, note)
                result = SaveResult(selectedMood, flagged)
                note = ""
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Teal)
        ) {
            Text("Save Mood Entry", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "Entries with sensitive content may be shared with authorised counsellors, " + "as described in the privacy notice you accepted.",
            fontSize = 11.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
    }
    result?.let { r ->
        if (r.flagged) {
            SensitiveDialog(
                onDismiss = { result = null },
                onBookCounsellor = { result = null; onBookCounsellor() },
                onWatchVideos = { result = null; onWatchVideos() }
            )
        } else {
            EncouragementDialog(r.moodIndex) { result = null }
        }
    }
}

// ====================
//     History Tab
// ====================
@Composable
private fun HistoryTab(
    entries: List<MoodEntry>,
    onUpdate: (id: String, moodIndex: Int, note: String) -> Boolean,
    onDelete: (id: String) -> Unit,
    onBookCounsellor: () -> Unit,
    onWatchVideos: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<MoodEntry?>(null) }
    var deleting by remember { mutableStateOf<MoodEntry?>(null) }
    var showSensitive by remember { mutableStateOf(false) }

    if (entries.isEmpty()) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("No entries yet. Log your first mood!", color = Color.Gray)
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                EntryCard(
                    entry = entry,
                    onEdit = { editing = entry },
                    onDelete = { deleting = entry }
                )
            }
        }
    }
    editing?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { editing = null },
            onSave = { mood, note ->
                val newlyFlagged = onUpdate(entry.id, mood, note)
                editing = null
                if (newlyFlagged) showSensitive = true
            }
        )
    }

    deleting?.let { entry ->
       DeleteConfirmDialog(
           onConfirm={onDelete(entry.id);deleting=null},
           onDismiss={deleting=null}
       )
    }

    if (showSensitive) {
        SensitiveDialog(
            onDismiss = { showSensitive = false },
            onBookCounsellor = { showSensitive = false; onBookCounsellor() },
            onWatchVideos = { showSensitive = false; onWatchVideos() }
        )
    }
}

@Composable
private fun EntryCard(entry: MoodEntry, onEdit: () -> Unit, onDelete: () -> Unit) {
    val mood = moods[entry.moodIndex]
    val locale = LocalConfiguration.current.locales[0]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .background(White, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Image(
            painter = painterResource(mood.imageRes),
            contentDescription = mood.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(mood.label, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    entry.date.format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale)),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Spacer(Modifier.height(6.dp))
            Text("Description:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    entry.note.ifBlank { "(no description)" },
                    modifier = Modifier.weight(1f),
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Red)
                }
            }
        }
    }
}

@Composable
private fun EditEntryDialog(
    entry: MoodEntry,
    onDismiss: () -> Unit,
    onSave:(moodIndex:Int, note:String)->Unit
) {
    var mood by remember{mutableIntStateOf(entry.moodIndex)}
    var note by remember{mutableStateOf(entry.note)}

    Dialog(onDismissRequest = onDismiss){
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(White, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ){
            Text("Edit entry", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            MoodPicker(mood){mood = it}
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = note,
                onValueChange ={note = it},
                modifier = Modifier.fillMaxWidth().height(140.dp),
                shape = RoundedCornerShape(16.dp),
                colors = noteFieldColors()
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End){
                TextButton(onClick = onDismiss){Text("Cancel", color = Color.Gray)}
                Button(
                    onClick = {onSave(mood, note)},
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)){
                    Text("Save")
                }
            }
        }
    }
}

// ====================
//      Report tab
// ====================
@Composable
private fun ReportTab(entries:List<MoodEntry>, modifier:Modifier = Modifier){
    var days by remember {mutableIntStateOf(7)}
    val today = remember {LocalDate.now()}
    val start = today.minusDays((days - 1).toLong())
    val periodLabel = if(days == 7) "week" else "month"

    // Only entries inside the selected period
    val filtered = entries.filter{!it.date.isBefore(start)&&!it.date.isAfter(today)}
    val counts = moods.indices.map{i->filtered.count{it.moodIndex==i}}
    val maxCount = (counts.maxOrNull()?:0).coerceAtLeast(1)
    val locale = LocalConfiguration.current.locales[0]
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", locale)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())){
        PeriodToggle(selectedDays = days){days=it}

        Spacer(Modifier.height(14.dp))
        Text("Mood Distribution", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "${start.format(rangeFmt)} - ${today.format(rangeFmt)}",
            color = Color.Gray,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
        // Bar Chart
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceEvenly
        ){
            moods.forEachIndexed { i, mood ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height((counts[i].toFloat() / maxCount * 140f).dp)
                            .background(
                                mood.color,
                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    )
                }
            }
        }
        // x-axis line
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Gray))
        Spacer(Modifier.height(10.dp))
        // emoji + label under each bar
        Row(modifier = Modifier.fillMaxWidth()){
            moods.forEach{mood->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ){
                    Image(
                        painter = painterResource(mood.imageRes),
                        contentDescription = mood.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(30.dp).clip(CircleShape)
                    )
                    Text(mood.label, fontSize = 10.sp, color = Color.DarkGray)
                }
            }
        }
        // Analysis summary
        Spacer(Modifier.height(20.dp))
        Text("Analysis Summary", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFDDF1F0), RoundedCornerShape(8.dp))
                .border(1.dp, Teal, RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Text(
                if (days == 7) "Weekly Summary" else "Monthly Summary",
                color = TealDark,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(buildSummary(filtered, periodLabel), fontSize = 12.sp, color = Color.DarkGray)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PeriodToggle(selectedDays: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFE3EEEE), RoundedCornerShape(20.dp))
            .padding(3.dp)
    ) {
        listOf(7 to "7 Days", 30 to "30 Days").forEach { (value, label) ->
            val isSelected = value == selectedDays
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .background(
                        if (isSelected) Color.White else Color.Transparent,
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelect(value) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = TealDark, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}



private fun buildSummary(entries: List<MoodEntry>, period: String): String {
    if (entries.isEmpty()) return "No entries this $period. Log your mood to see your analysis."

    val counts = moods.indices.map { i -> entries.count { it.moodIndex == i } }
    val topIdx = counts.indices.maxByOrNull { counts[it] } ?: 0
    val pct = counts[topIdx] * 100 / entries.size
    val positive = counts[0] + counts[1]          // Happy + Good
    val low = counts[ANGRY] + counts[SAD]

    return buildString {
        when {
            positive > low ->
                append("You maintained a steady positive mood this $period with $positive Happy or Good days. ")
            low > positive ->
                append("This $period had more difficult days than good ones. ")
            else ->
                append("Your mood was mixed this $period. ")
        }
        append("Your most common mood was ${moods[topIdx].label} ($pct%). ")
        if (low > 0) append("$low ${if (low == 1) "entry was" else "entries were"} Angry or Sad. ")

    }.trim()
}

// Dialogs
@Composable
private fun EncouragementDialog(moodIndex: Int, onDismiss: () -> Unit) {
    val mood = moods[moodIndex]
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(2.dp, Teal, RoundedCornerShape(12.dp))
                .padding(20.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Teal)
            }
            Column(modifier = Modifier.padding(top = 16.dp)) {
                Text(mood.encouragement, fontSize = 14.sp)
                Spacer(Modifier.height(20.dp))
                Text("Thank you for checking in today!", fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SensitiveDialog(
    onDismiss: () -> Unit,
    onBookCounsellor: () -> Unit,
    onWatchVideos: () -> Unit
) {
    val context = LocalContext.current
    val linkBlue = Color(0xFF2F7BEA)

    // Opens the phone dialer with the number filled in
    fun dial(number: String) {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(12.dp))
                .border(2.dp, Red, RoundedCornerShape(12.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Red)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Sensitive keyword detected",
                    color = Red,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "It sounds like you may be going through a really hard time.\n" +
                        "Your entry has been saved, and support is available.",
                fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "• Befrienders KL: 03-7627 2929 (24 hours)",
                color = linkBlue,
                fontSize = 14.sp,
                modifier = Modifier.clickable { dial("0376272929") }
            )
            Text(
                "• Talian Kasih: 15999",
                color = linkBlue,
                fontSize = 14.sp,
                modifier = Modifier.clickable { dial("15999") }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "This entry will be visible to authorised counsellors so they can support you.",
                fontSize = 12.sp,
                color = Color.Gray
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onBookCounsellor,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) { Text("Book a counselling session") }
            OutlinedButton(
                onClick = onWatchVideos,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Watch relaxation videos", color = TealDark) }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) { Text("Close", color = Color.Gray) }
        }
    }
}

// =====================================================================
// Shared UI pieces
// =====================================================================
@Composable
private fun noteFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = White,
    unfocusedContainerColor = White,
    focusedBorderColor = Teal,
    unfocusedBorderColor = Teal
)

@Composable
private fun SegmentedTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFCDEBEA), RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        items.forEachIndexed { i, label ->
            val isSelected = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .background(
                        if (isSelected) Color.White else Color.Transparent,
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = TealDark, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MoodPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        moods.forEachIndexed { i, mood ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .then(
                        if (i == selected) Modifier.border(2.dp, mood.color, CircleShape)
                        else Modifier
                    )
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(mood.imageRes),
                    contentDescription = mood.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MoodCard(selected: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .background(White, RoundedCornerShape(20.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("How was your day?", color = Color.DarkGray, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        MoodPicker(selected, onSelect)
    }
}

@Composable
private fun DeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    title: String = "Delete Mood Entry?",
    message: String = "Remove this mood log from your history and report?"
) {
    val deleteRed = Color(0xFFE53935)

    Dialog(
        onDismissRequest = onDismiss,
        // lets the card be wider than the default dialog width
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Red-tinted square with trash icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFFFFE3E3), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = deleteRed,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp)

            Spacer(Modifier.height(8.dp))
            Text(
                message,
                fontSize = 13.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDADADA),
                        contentColor = Color.DarkGray
                    )
                ) { Text("Cancel", fontWeight = FontWeight.Bold) }

                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = deleteRed,
                        contentColor = Color.White
                    )
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
private fun MoodTrackerPreview() {
    MaterialTheme { MoodTrackerScreen() }
}





