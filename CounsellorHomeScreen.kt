/*
* AUthor: Lee Pei Qi
* Counsellor home dashboard
*/
package com.example.mindspark.counsellor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

//Colors used on the counsellor dashboard (taken from the Figma design)
private val TealPrimary = Color(0xFF1E9BAA)     //Manage Slots button, upload icon
private val TealDark = Color(0xFF0F4C5C)        //Big numbers in the stat cards
private val AccentBlue = Color(0xFF3F7FD9)      //profile circle
private val AlertRed = Color(0xFFDC2E2E)        //risk alert text, border, review button
private val AlertRowBg = Color(0xFFF4C7C7)      //background of a flagged student row
private val SessionRowBg = Color(0xFFD5E8EE)    //background of an upcoming session row
private val ChipBg = Color(0xFF8FB8C0)          //"System Approved" chip
private val ClockBg = Color(0xFFFFF0C2)         //Set time slots icon box
private val ClockTint = Color(0xFFB8860B)

//Temporary hard-coded data, will be loaded from Supabase later
private data class RiskAlert(val studentName: String, val riskLabel: String, val detail: String)
private data class UpcomingSession(
    val studentName: String,
    val studentId: String,
    val date: String,
    val time: String,
    val status: String
)

/**
 * Counsellor dashboard (Home tab).
 * Shows summary numbers, high-risk alerts, upcoming sessions and two quick actions.
 */
@Composable
fun CounsellorHomeScreen(
    counsellorName: String = "Ms.Amy",
    counsellorId: String = "C101",
    onNavigate: (String) -> Unit,
    onOpenHighRisk: () -> Unit  //called when the counsellor taps Review on an alert
){
    //High-riks students come from Supabase (same list as the Students tab)
    LaunchedEffect(Unit) {
        try{
            CounsellorRiskRepository.load()
        }catch (e: Exception){
            //Keep the dashboard usable; the Students tab shows the detailed error and Retry
        }
    }
    val alerts = CounsellorRiskRepository.flaggedStudents
    val sessions = listOf(
        UpcomingSession("Alex Chong Jun Xi", "U101","18/11/2026","14:00-15:00","System Approved"),
        UpcomingSession("Siti Hajar","U104","19/11/2026","11:00-12:00","System Approved")
    )
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFC6EEE8), Color(0xFFE3F6F5))))
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ){
        //Header: welcome text on the left, profile picture on the right
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ){
            Column(Modifier.weight(1f)){
                Text(
                    text = "Welcome back, $counsellorName!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "ID: $counsellorId - Campus Counselling Unit",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            Box(
                Modifier.size(60.dp).background(AccentBlue, CircleShape),
                contentAlignment = Alignment.Center
            ){
                Icon(
                    Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        //Summary numbers
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ){
            StatCard("3","BOOKINGS",TealDark,Modifier.weight(1f))
            StatCard(alerts.size.toString(),"RISK ALERTS",AlertRed,Modifier.weight(1f))
            StatCard("4","VIDEOS",TealDark,Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        //High-Risk (flagged) students
        HighRiskCard(
            alerts = alerts,
            onViewAll = {onNavigate(CounsellorNavItem.Student.route)},
            onReview = onOpenHighRisk
        )
        Spacer(Modifier.height(16.dp))
        //Upcoming sessions
        UpcomingSessionsCard(
            sessions = sessions,
            onManageSlots = {onNavigate(CounsellorNavItem.Schedule.route)}
        )

        Spacer(Modifier.height(16.dp))
        //Quick actions
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ){
            ActionCard(
                title = "Upload Video",
                subtitle = "Relaxation Library",
                icon = Icons.Default.Videocam,
                iconBg = TealPrimary,
                iconTint = Color.White,
                modifier = Modifier.weight(1f),
                onClick = {onNavigate(CounsellorNavItem.Video.route)}
            )
            ActionCard(
                title = "Set Time Slots",
                subtitle = "Available Schedule",
                icon = Icons.Default.AccessTime,
                iconBg = ClockBg,
                iconTint = Color.Black,
                modifier = Modifier.weight(1f),
                onClick = {onNavigate(CounsellorNavItem.Schedule.route)}
            )
        }



    }


}

@Composable
private fun StatCard(number: String,label: String,numberColor: Color,modifier: Modifier = Modifier){
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp),
    ){
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ){
            Text(
                text = number,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = numberColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.DarkGray,
                textAlign = TextAlign.Center
            )
        }
    }
}
@Composable
private fun HighRiskCard(
    alerts: List<FlaggedStudent>,
    onViewAll: () -> Unit,
    onReview: () -> Unit
){
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(4.dp),
    ){
        Column(Modifier.padding(16.dp),verticalArrangement = Arrangement.spacedBy(12.dp)){
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ){
                Text(
                    text = "High-Risk & Flagged Alerts",
                    color = AlertRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Row(
                    Modifier.clickable{ onViewAll() },
                    verticalAlignment = Alignment.CenterVertically
                ){
                    Text(
                        text = "View All",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if(alerts.isEmpty()){
                Text(
                    text = "No high-risk students right now.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            //Show the 3 newest alerts only; View All opens the full list
            alerts.take(3).forEach{ alert ->
                Row(
                    Modifier.fillMaxWidth()
                        .background(AlertRowBg, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp,vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ){
                    Column(Modifier.weight(1f)){
                        Row(verticalAlignment = Alignment.CenterVertically){
                            Text(
                                text = alert.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            //Risk tag
                            Text(
                                text = alert.riskLabel,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF861616),
                                modifier = Modifier
                                    .background(Color(0xFFE88B8B),RoundedCornerShape(8.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = alert.summary,
                            fontSize = 11.sp,
                            color = Color.DarkGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    SmallPillButton("Review",AlertRed,Color.White){ onReview()}
                }
            }
        }
    }
}

@Composable
private fun UpcomingSessionsCard(
    sessions: List<UpcomingSession>,
    onManageSlots: () -> Unit
){
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ){
        Column(Modifier.padding(horizontal = 14.dp,vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)){
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ){
                Text(
                    text = "Upcoming Sessions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                SmallPillButton("Manage Slots",TealPrimary,Color.White, onClick = onManageSlots)
            }

            sessions.forEach{ s ->
                Row(
                    Modifier.fillMaxWidth()
                        .background(SessionRowBg, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ){
                    Column(Modifier.weight(1f)){
                        Text(
                            text = "${s.studentName} (${s.studentId})",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("${s.date} ${s.time}",fontSize = 11.sp, color = Color.DarkGray)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.status,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .background(ChipBg, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

//Card with an icon box on the left and a title + subtitle on the right
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
){
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(4.dp)
    ){
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ){
            Box(
                Modifier.size(40.dp).background(iconBg,RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ){
                Icon(icon,contentDescription = null,tint = iconTint,modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column{
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = Color.Gray,
                    maxLines = 1
                )
            }
        }
    }
}


//Compact round button used for "Review" and "Manage Slots"
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmallPillButton(text: String,bg: Color,fg: Color,onClick: () -> Unit){
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg
    ){
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }

}

@Preview
@Composable
fun CounsellorHomeScreenPreview(){
    CounsellorHomeScreen(onNavigate = {},onOpenHighRisk = {})
}
