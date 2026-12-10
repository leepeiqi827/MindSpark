package com.example.mindspark
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mindspark.data.Video
import com.example.mindspark.data.VideoRepository


//Colors used on the home screen (taken from the Figma design)
private val PrimaryButtonColor = Color(0xFF1E9BAA) //button, avatar circles, link text
private val CardHighlightColor = Color(0xFFD5F1EE) //light background inside cards
private val AccentColor = Color(0xFF3F7FD9)  //profile circle, icons, tag text
/**
 * Home screen shown after login.
 * Displays the welcome message, upcoming appointment, module shortcuts,
 * daily mood check-in, relaxation videos and community chat preview.
 *
 * @param userName name shown in the welcome message
 * @param onNavigate called with a route name when the user taps a card or button
 */
@Composable
fun HomeScreen(userName: String = "Alex",onNavigate: (String) -> Unit) {
    //Index of the selected mood (-1 means no mood selected yet)
    var selectedMood by remember { mutableStateOf(-1) }
    //Two random videos for the Relaxation card (a new pair each time Home opens)
    var randomVideos by remember { mutableStateOf<List<Video>>(emptyList()) }
    LaunchedEffect(Unit) {
        randomVideos = runCatching { VideoRepository.loadVideos().shuffled().take(2) }
            .getOrDefault(emptyList())
    }

    //Mood icons paired with their descriptions for accessibility
    val moods = listOf(
        R.drawable.mood_happy to "Happy",
        R.drawable.mood_smile to "Good",
        R.drawable.mood_neutra to "Neutral",
        R.drawable.mood_angry to "Angry",
        R.drawable.mood_sad to "Sad"
    )

    //Scrollable page with a light teal gradient background
    Column(
        Modifier.fillMaxSize()
            .background(Brush.horizontalGradient(listOf(Color(0xFFC6EEE8),Color(0xFFD8F3F1))))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ){
        //Header: welcome text on the left, profile picture on the right
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ){
            Column(
                Modifier.weight(1f)
            ){
                Text(
                    text = "Welcome back, $userName!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold)
                Text(
                    text = "You're logged in as $userName.",
                    color = Color.Gray
                )
            }
            Box(
                Modifier.size(56.dp).background(AccentColor, CircleShape),
                contentAlignment = Alignment.Center
            ){
                Icon(Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp))
            }
        }
        // Upcoming Appointments (hard-code for now, will be loaded from Supabase later
        AppointmentCard(onSchedule = {onNavigate("consultation")})

        //Shortcut to Stress Assessment module
        HomeCard(
            title = "Stress Level Check",
            subtitle = "Quick rating & 10-Q assessment",
            tagText = "Last Log: Today",
            icon = {
                Box(
                    Modifier.size(48.dp).background(CardHighlightColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ){
                    Image(
                        painter = painterResource(R.drawable.heart_running),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        ){
            onNavigate("stress")
        }

        //Shortcut to  Wellness habit Tracking module
        HomeCard(
            title = "Wellness Habit Tracking",
            subtitle = "Daily goal checklist & history",
            tagText = "4 of 5 Completed (80%)",
            icon = {
                Box(
                    Modifier.size(48.dp).background(CardHighlightColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ){
                    Image(
                        painter = painterResource(R.drawable.circle_tick),
                        contentDescription = null,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }){
            onNavigate("habit")
        }

        //Daily mood check-in: the student picks one mood, then taps Check-in
        Text(
            text = "Hi $userName, how are you feeling today?",
            fontWeight = FontWeight.SemiBold
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ){
            moods.forEachIndexed { i, (res,name) ->
                Image(
                    painter = painterResource(res),
                    contentDescription = name,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        //Highlight the selected mood
                        .background(if (i == selectedMood) Color(0xFFB2EBE5) else Color.Transparent)
                        .clickable { selectedMood = i }
                )
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {onNavigate("mood")},
                //The button is disabled until a mood is selected
                enabled = selectedMood >=0,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryButtonColor)
            ){
                Text("Check-in")
            }
        }

        //Relaxation videos preview (2 random videos from the video table)
        WhiteCard{
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Relaxation",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "See All >",
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onNavigate("video") }
                )
            }
            Spacer(Modifier.height(10.dp))
            if (randomVideos.isEmpty()) {
                Text("No videos yet.", color = Color.Gray, fontSize = 13.sp)
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ){
                    randomVideos.forEach { video ->
                        //"Watch Video" opens the Now Playing page of that video
                        VideoThumb(video, Modifier.weight(1f)) {
                            onNavigate("video_play/${video.id}")
                        }
                    }
                    if (randomVideos.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        //Community chat preview
        WhiteCard{
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ){
                Text(
                    text = "Community Chat",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {onNavigate("community")},
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryButtonColor),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(30.dp)
                ){
                    Text(
                        text = "Join Chat",
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ){
                //Member avatars shown as circles with initials
                listOf("S","J","L").forEach{
                    Box(
                        Modifier.padding(end = 4.dp)
                            .size(40.dp)
                            .background(PrimaryButtonColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ){
                        Text(it,color = Color.White,fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column{
                    Text(
                        text = "Recent Messages",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sarah K: Hit my 5/5 habits today!",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        }



    }
}

//Reusable white rounded card. If onClick is given, the whole card is clickable
@Composable
private fun WhiteCard(onClick: (() -> Unit)? = null,content: @Composable ColumnScope.() -> Unit)
{
    Card(
        modifier = Modifier.fillMaxWidth()
            .then(if(onClick != null) Modifier.clickable { onClick()} else Modifier),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFE0E0E0))
    ){
        Column(Modifier.padding(16.dp),content = content)
    }
}

/**
 * Module shortcut card: icon on the left, title, subtitle and optional tag in the
 * middle and arrow on the right.
 *
 * @param icon composable that drwas the icon, so each card can use its own image
 * @param tagText optional small label under the subtitle (e.g. "Last Log: Today")
 */
@Composable
fun HomeCard(
    title: String,
    subtitle: String,
    tagText: String? = null,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
){
    WhiteCard(onClick){
        Row(verticalAlignment = Alignment.CenterVertically){
            icon()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color.Gray,
                    fontSize = 13.sp
                )
                if(tagText != null){
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tagText,
                        color = AccentColor,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .background(Color(0xFFE0F7F5), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,tint = Color.Gray)
        }
    }
}

//Card showing the student's next counselling session and a button to book another one.
@Composable
fun AppointmentCard(onSchedule: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(8.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            Modifier.padding(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming Appointments",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = onSchedule,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryButtonColor),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text(
                        text = "Schedule Google Meet",
                        fontSize = 10.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            //Appointment details box: counsellor initials and session information
            Row(
                Modifier.fillMaxWidth()
                    .background(CardHighlightColor, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(36.dp).background(PrimaryButtonColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MA",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Session with Ms. Amy - Nov 16, 2pm",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Counselor Ms. Amy . Google Meet",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

//Video thumbnail (from the YouTube link) with a "Watch Video" link below it
@Composable
private fun VideoThumb(video: Video, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable{ onClick()}){
        Box(
            Modifier.fillMaxWidth()
                .height(80.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF8FB8C4)),
            contentAlignment = Alignment.Center
        ){
            if (video.thumbnailUrl != null) {
                AsyncImage(
                    model = video.thumbnailUrl,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                //No thumbnail available: show the title on a colored box instead
                Text(
                    text = video.title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Watch Video >",
            fontSize = 11.sp,
            color = PrimaryButtonColor
        )
    }
}
//Preview shown in Android Studio's design view
@Preview
@Composable
fun HomeScreenPreview() {
    HomeScreen("Alex",{})
}
