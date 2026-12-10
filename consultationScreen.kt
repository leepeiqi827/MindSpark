package com.example.mindspark.consultation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Teal = Color(0xFF0E7C93)
private val TealLight = Color(0xFFD4EFF0)
private val BgTop = Color(0xFFE6F6F4)
private val BgBottom = Color(0xFFBFEAF0)
private val Grey = Color(0xFFE3E8E8)
private val DangerRed = Color(0xFFA94438)
private val WarningBg = Color(0xFFFBE9E7)

data class Counsellor(
    val id: String,
    val name: String,
    val focus: String,
    val trainedPeer: Boolean = true
)

enum class ConsultType(val label: String, val dbValue: String) {
    MEET("Google Meet", "meet"),
    DIRECT("Direct message", "direct")
}

data class Slot(val time: LocalTime, val available: Boolean)

/**
 * Represents a booked consultation appointment.
 *
 * Google Meet sessions store a meet link.
 * Direct Message sessions store the alias using:
 * "direct:<alias>"
 */
data class AppointmentItem(
    val appointmentId: String,
    val counsellorId: String,
    val counsellorName: String,
    val timeslot: Instant,
    val meetLink: String?,
    val status: String
) {
    val isDirectMessage: Boolean
        get() = meetLink?.startsWith("direct:") == true

    val alias: String
        get() = if (isDirectMessage) {
            meetLink?.removePrefix("direct:")?.ifBlank { "Anonymous" } ?: "Anonymous"
        } else {
            "Google Account"
        }

    val displayType: String
        get() = if (isDirectMessage) "Direct message" else "Google Meet"

    val shortBookingId: String
        get() = "B" + (appointmentId.hashCode().let { if (it < 0) -it else it } % 900 + 100)
}

data class ChatMessage(
    val id: String,
    val text: String,
    val timeText: String,
    val isFromUser: Boolean,
    val senderName: String
)

fun generateSlots(start: LocalTime, end: LocalTime): List<LocalTime> {
    val result = mutableListOf<LocalTime>()
    var t = start
    while (t.plusHours(1).isAfter(t) && !t.plusHours(1).isAfter(end)) {
        result.add(t)
        t = t.plusHours(1)
    }
    return result
}

fun buildSlots(
    date: LocalDate,
    workStart: LocalTime,
    workEnd: LocalTime,
    booked: Set<LocalTime>
): List<Slot> {
    val now = java.time.LocalDateTime.now(CAMPUS_ZONE)
    return generateSlots(workStart, workEnd).map { t ->
        val inPast = date.isBefore(now.toLocalDate()) ||
                (date == now.toLocalDate() && !t.isAfter(now.toLocalTime()))
        Slot(t, available = t !in booked && !inPast)
    }
}

// =====================================================================
// Screen 1 & Screen 5: Peer Support + My Appointments
// =====================================================================
@Composable
fun PeerSupportScreen(
    counsellors: List<Counsellor>,
    appointments: List<AppointmentItem>,
    initialTab: Int = 0,
    onBack: () -> Unit = {},
    onViewTimes: (Counsellor) -> Unit = {},
    onOpenChat: (AppointmentItem) -> Unit = {},
    onOpenReschedule: (AppointmentItem) -> Unit = {},
    onOpenCancel: (AppointmentItem) -> Unit = {}
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var apptSubTab by remember { mutableIntStateOf(0) } // 0 = Upcoming, 1 = Past & canceled
    val context = LocalContext.current

    val now = remember { Instant.now() }
    val upcomingList = appointments.filter {
        it.timeslot.isAfter(now) && it.status.equals("booked", ignoreCase = true)
    }.sortedBy { it.timeslot }

    val pastOrCanceledList = appointments.filter {
        !it.timeslot.isAfter(now) || !it.status.equals("booked", ignoreCase = true)
    }.sortedByDescending { it.timeslot }

    SupportScaffold(
        title = if (tab == 0) "Peer Support" else "My appointments",
        onBack = onBack
    ) {
        if (tab == 0) {
            PrivacyBanner()
            Spacer(Modifier.height(12.dp))
            TabSwitch(listOf("Find a peer", "My appointments"), tab) { tab = it }
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available peer counselors", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("${counsellors.size} peers", fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(Modifier.height(8.dp))
            if (counsellors.isEmpty()) {
                Text("No counsellors available yet.", color = Color.Gray, fontSize = 13.sp)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(counsellors, key = { it.id }) { c ->
                    CounsellorCard(c) { onViewTimes(c) }
                }
            }
        } else {
            TabSwitch(listOf("Find a peer", "My appointments"), tab) { tab = it }
            Spacer(Modifier.height(14.dp))
            Text("Your space to check in", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Spacer(Modifier.height(10.dp))

            TabSwitch(
                items = listOf("Upcoming · ${upcomingList.size}", "Past & canceled"),
                selected = apptSubTab,
                onSelect = { apptSubTab = it }
            )
            Spacer(Modifier.height(12.dp))

            val shownList = if (apptSubTab == 0) upcomingList else pastOrCanceledList

            if (shownList.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (apptSubTab == 0) "No upcoming appointments." else "No past or canceled appointments.",
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(shownList, key = { it.appointmentId }) { appt ->
                        AppointmentCard(
                            item = appt,
                            isUpcoming = apptSubTab == 0,
                            onPrimaryAction = {
                                if (appt.isDirectMessage) {
                                    onOpenChat(appt)
                                } else if (!appt.meetLink.isNullOrBlank()) {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(appt.meetLink)))
                                    } catch (_: Exception) { }
                                }
                            },
                            onReschedule = { onOpenReschedule(appt) },
                            onCancel = { onOpenCancel(appt) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppointmentCard(
    item: AppointmentItem,
    isUpcoming: Boolean,
    onPrimaryAction: () -> Unit,
    onReschedule: () -> Unit,
    onCancel: () -> Unit
) {
    val zoned = item.timeslot.atZone(CAMPUS_ZONE)
    val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
    val endZoned = zoned.plusHours(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                item.displayType.uppercase(),
                fontSize = 10.sp,
                color = Teal,
                fontWeight = FontWeight.Bold
            )
            if (!isUpcoming) {
                Text(
                    item.status.replaceFirstChar { it.uppercase() },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.status.equals("cancelled", true)) DangerRed else Color.Gray
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(item.counsellorName, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Spacer(Modifier.height(4.dp))
        Text(zoned.format(dateFmt), fontSize = 13.sp, color = Color.DarkGray)
        Text("${zoned.format(timeFmt)}–${endZoned.format(timeFmt)}", fontSize = 13.sp, color = Color.DarkGray)
        Text("1 hour", fontSize = 12.sp, color = Color.Gray)

        if (isUpcoming) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFEEEEEE))
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text(
                    if (item.isDirectMessage) "Open private chat" else "Open Google Meet",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Reschedule",
                    color = Teal,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onReschedule() }.padding(vertical = 4.dp)
                )
                Text(
                    "Cancel appointment",
                    color = DangerRed,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { onCancel() }.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PrivacyBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Teal, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "Use an alias. Your identity stays private within the app.",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CounsellorCard(c: Counsellor, onViewTimes: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, RoundedCornerShape(16.dp))
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(c.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (c.trainedPeer) Text("Trained peer", color = Teal, fontSize = 11.sp)
        }
        Text(c.focus, fontSize = 12.sp, color = Color.DarkGray)
        Spacer(Modifier.height(6.dp))
        Text("Meet or direct message", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "View Times",
            color = Teal,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            modifier = Modifier
                .background(TealLight, RoundedCornerShape(6.dp))
                .clickable { onViewTimes() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

// =====================================================================
// Screen 2 & 3: Book a consultation + Confirmation Dialog
// =====================================================================
@Composable
fun BookConsultationScreen(
    counsellor: Counsellor,
    slotsFor: (LocalDate) -> List<Slot>,
    onBack: () -> Unit = {},
    onConfirm: (ConsultType, LocalDate, LocalTime, alias: String) -> Unit = { _, _, _, _ -> }
) {
    val today = remember { LocalDate.now() }
    var type by remember { mutableStateOf(ConsultType.MEET) }
    var windowStart by remember { mutableStateOf(today) }
    var date by remember { mutableStateOf(today) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var alias by remember { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }

    val days = (0L..4L).map { windowStart.plusDays(it) }
    val slots = slotsFor(date)
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }

    SupportScaffold(title = "Book a consultation", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text("YOUR PEER COUNSELOR", fontSize = 9.sp, color = Teal, fontWeight = FontWeight.SemiBold)
                Text(counsellor.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            Spacer(Modifier.height(14.dp))
            Text("How would you like to talk?", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ConsultType.entries.forEach { option ->
                    val selected = option == type
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (selected) TealLight else Color.White, RoundedCornerShape(12.dp))
                            .border(1.dp, if (selected) Teal else Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                            .clickable { type = option }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(option.label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("1 hour", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            DateSelectorCard(
                windowStart = windowStart,
                selectedDate = date,
                today = today,
                days = days,
                onWindowChange = { newStart ->
                    windowStart = newStart
                    date = newStart
                    time = null
                },
                onDateSelect = { d ->
                    date = d
                    time = null
                }
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available times", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("Session is only one hour", fontSize = 11.sp, color = Color.Gray)
            }
            Spacer(Modifier.height(8.dp))

            if (slots.isEmpty()) {
                Text("No sessions on this day.", color = Color.Gray, fontSize = 13.sp)
            }
            slots.chunked(3).forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSlots.forEach { slot ->
                        SlotCell(
                            text = slot.time.format(timeFmt),
                            available = slot.available,
                            selected = slot.time == time,
                            modifier = Modifier.weight(1f)
                        ) { time = slot.time }
                    }
                    repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Alias", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = alias,
                onValueChange = { if (it.length <= 30) alias = it },
                placeholder = { Text("e.g. Kiwi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Teal,
                    unfocusedBorderColor = Color.Transparent
                )
            )
            Text(
                "Your Google name may be visible in Meet.\nChoose direct message to use only your alias.",
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { showConfirm = true },
                enabled = time != null && alias.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) { Text("Confirm booking", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            Text(
                if (alias.isBlank()) "Enter an alias to continue  ·  Only available slots can be booked."
                else "Your alias: ${alias.trim()}  ·  Only available slots can be booked.",
                fontSize = 10.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    }

    val chosen = time
    if (showConfirm && chosen != null) {
        BookingConfirmDialog(
            timeRange = "${chosen.format(timeFmt)} - ${chosen.plusHours(1).format(timeFmt)}",
            onCancel = { showConfirm = false },
            onConfirm = {
                showConfirm = false
                onConfirm(type, date, chosen, alias.trim())
            }
        )
    }
}

// =====================================================================
// Screen 4: Booking Confirmed Success Screen
// =====================================================================
@Composable
fun BookingConfirmedScreen(
    appointment: AppointmentItem,
    onBack: () -> Unit,
    onViewMyAppointments: () -> Unit,
    onBookAnother: () -> Unit
) {
    val zoned = appointment.timeslot.atZone(CAMPUS_ZONE)
    val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    SupportScaffold(title = "Booking confirmed", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(TealLight, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Teal, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "You've made time\nfor yourself.",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp
            )
            Spacer(Modifier.height(6.dp))
            Text("Your one-to-one session is booked.", fontSize = 14.sp, color = Color.DarkGray)

            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    "${appointment.displayType.uppercase()} · CONFIRMED",
                    fontSize = 10.sp,
                    color = Teal,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(appointment.counsellorName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFFEEEEEE))
                Spacer(Modifier.height(12.dp))

                SummaryRow("Date", zoned.format(dateFmt))
                Spacer(Modifier.height(8.dp))
                SummaryRow("Time", "${zoned.format(timeFmt)}–${zoned.plusHours(1).format(timeFmt)}")
                Spacer(Modifier.height(8.dp))
                SummaryRow("Booking ID", appointment.shortBookingId)
            }

            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFD5ECEB), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    if (appointment.isDirectMessage)
                        "Your private chat room is ready"
                    else
                        "Your Google Meet link has been emailed",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (appointment.isDirectMessage)
                        "You can access your anonymous chat room anytime from My appointments."
                    else
                        "Check your inbox or spam folder. The link is also available in My appointments.",
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onViewMyAppointments,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text("View my appointments", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onBookAnother,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Text("Book another session", color = Teal, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Prefer more privacy? Direct messages let you talk using only your in-app alias.",
                fontSize = 11.sp,
                color = Color.Gray
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 13.sp, color = Color.Gray)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// =====================================================================
// Screen 6: Reschedule Screen
// =====================================================================
@Composable
fun RescheduleScreen(
    appointment: AppointmentItem,
    slotsFor: (LocalDate) -> List<Slot>,
    onBack: () -> Unit,
    onConfirmNewTime: (LocalDate, LocalTime) -> Unit
) {
    val today = remember { LocalDate.now() }
    var windowStart by remember { mutableStateOf(today) }
    var date by remember { mutableStateOf(today) }
    var time by remember { mutableStateOf<LocalTime?>(null) }

    val days = (0L..4L).map { windowStart.plusDays(it) }
    val slots = slotsFor(date)
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }
    val shortDateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    val oldZoned = appointment.timeslot.atZone(CAMPUS_ZONE)

    SupportScaffold(title = "Reschedule", onBack = onBack) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Find a better time", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Your current appointment stays booked until you confirm a new time.",
                fontSize = 13.sp,
                color = Color.DarkGray
            )

            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text("CURRENT BOOKING", fontSize = 10.sp, color = Teal, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${appointment.counsellorName} · ${appointment.displayType}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${oldZoned.format(shortDateFmt)} · ${oldZoned.format(timeFmt)}–${oldZoned.plusHours(1).format(timeFmt)}",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }

            Spacer(Modifier.height(14.dp))
            DateSelectorCard(
                windowStart = windowStart,
                selectedDate = date,
                today = today,
                days = days,
                onWindowChange = { newStart ->
                    windowStart = newStart
                    date = newStart
                    time = null
                },
                onDateSelect = { d ->
                    date = d
                    time = null
                }
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Available times", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("Session is only one hour", fontSize = 11.sp, color = Color.Gray)
            }
            Spacer(Modifier.height(8.dp))

            if (slots.isEmpty()) {
                Text("No sessions on this day.", color = Color.Gray, fontSize = 13.sp)
            }
            slots.chunked(3).forEach { rowSlots ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSlots.forEach { slot ->
                        SlotCell(
                            text = slot.time.format(timeFmt),
                            available = slot.available,
                            selected = slot.time == time,
                            modifier = Modifier.weight(1f)
                        ) { time = slot.time }
                    }
                    repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            val chosen = time
            if (chosen != null) {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFD5ECEB), RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text("NEW TIME", fontSize = 10.sp, color = Teal, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${date.format(shortDateFmt)} · ${chosen.format(timeFmt)}–${chosen.plusHours(1).format(timeFmt)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (appointment.isDirectMessage)
                            "Your private chat room will be updated to the new time"
                        else
                            "An updated Google Meet invitation will be sent to your email",
                        fontSize = 12.sp,
                        color = Color.DarkGray
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { if (chosen != null) onConfirmNewTime(date, chosen) },
                enabled = chosen != null,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text("Confirm new time", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White)
            ) {
                Text("Keep current appointment", color = Teal, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// =====================================================================
// Screen 7: Cancel Appointment
// =====================================================================
@Composable
fun CancelAppointmentScreen(
    appointment: AppointmentItem,
    onBack: () -> Unit,
    onReschedule: () -> Unit,
    onConfirmCancel: () -> Unit
) {
    val zoned = appointment.timeslot.atZone(CAMPUS_ZONE)
    val dateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    SupportScaffold(title = "Cancel appointment", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text("UPCOMING SESSION", fontSize = 10.sp, color = Teal, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(appointment.counsellorName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("${appointment.displayType} · 1 hour", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(zoned.format(dateFmt), fontSize = 13.sp, color = Color.Gray)
            Text("${zoned.format(timeFmt)}–${zoned.plusHours(1).format(timeFmt)}", fontSize = 13.sp, color = Color.Gray)
        }

        Spacer(Modifier.height(16.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WarningBg, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text("Before you cancel", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DangerRed)
            Spacer(Modifier.height(6.dp))
            Text(
                "Your reserved time will be released. A cancellation email will be sent, and the meeting link will no longer be available in your appointments.",
                fontSize = 13.sp,
                color = Color.DarkGray
            )
        }

        Spacer(Modifier.height(20.dp))
        Text("Need a different time instead?", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = onReschedule,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
        ) {
            Text("Reschedule instead", color = Teal, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onConfirmCancel,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
        ) {
            Text("Yes, cancel appointment", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
        ) {
            Text("Keep appointment", color = Teal, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text(
            "Peer support is not an emergency service. If you're in immediate danger, contact local emergency services.",
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}

// =====================================================================
// Screen 8: Private Consultation Chat
// =====================================================================
/**
 * Anonymous one-to-one consultation chat.
 *
 * Chat access is restricted to:
 * Appointment Start Time - 10 minutes
 * until
 * Appointment End Time
 */
@Composable
fun PrivateConsultationScreen(
    appointment: AppointmentItem,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val zonedStart = appointment.timeslot.atZone(CAMPUS_ZONE)
    val zonedEnd = zonedStart.plusHours(1)
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH) }
    val fullDateFmt = remember { DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH) }

    // Check whether the current time falls within the allowed chat session period
    // Chat is available from 10 minutes before the appointment starts
    // until the 1-hour appointment ends
    val now = Instant.now()
    val allowedStart = appointment.timeslot.minusSeconds(10 * 60) // Allow access 10 minutes before start time
    val allowedEnd = appointment.timeslot.plusSeconds(60 * 60)   // Session closes after 1 hour

    val isSessionActive = !now.isBefore(allowedStart) && !now.isAfter(allowedEnd)
    val lockReason = when {
        now.isBefore(allowedStart) -> "Chat opens on ${zonedStart.format(dateFmt)} at ${zonedStart.format(timeFmt)}"
        now.isAfter(allowedEnd) -> "This 1-hour consultation session has ended"
        else -> ""
    }

    SupportScaffold(title = "Private consultation", onBack = onBack) {
        // 1. 顶部辅导员与别名信息卡片
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(appointment.counsellorName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Trained peer", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            Text("You're chatting as ${appointment.alias}", fontSize = 13.sp, color = Color.DarkGray)
        }

        Spacer(Modifier.height(10.dp))

        // 2. Chat room status banner
        // Matches the light-green information card from the UI design
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFD5ECEB), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Teal, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "Your private chat has been created",
                    color = Teal,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${zonedStart.format(dateFmt)}, ${zonedStart.format(timeFmt)}–${zonedEnd.format(timeFmt)}\nYour peer will be here at the booked time.",
                fontSize = 12.sp,
                color = Color.DarkGray
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "Only you and your assigned peer can read this room. Your email is not shown to your peer.",
            fontSize = 11.sp,
            color = Color.Gray
        )

        Spacer(Modifier.height(10.dp))
        Text(
            "Today · ${zonedStart.format(fullDateFmt)}",
            fontSize = 11.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        // 3. Chat message bubble list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isFromUser) Alignment.End else Alignment.Start
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .background(
                                if (msg.isFromUser) Teal else Color.White,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            msg.text,
                            color = if (msg.isFromUser) Color.White else Color.Black,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${msg.timeText} · ${if (msg.isFromUser) "Sent" else msg.senderName}",
                            fontSize = 10.sp,
                            color = if (msg.isFromUser) Color.White.copy(alpha = 0.8f) else Color.Gray
                        )
                    }
                }
            }
        }

        // 4. Display warning banner when the consultation session is unavailable
        if (!isSessionActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarningBg, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lockReason,
                    color = DangerRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // 5. Message input field and send button
        // Automatically disabled when the chat session is unavailable
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isSessionActive) Color.White else Color(0xFFF2F4F4), RoundedCornerShape(24.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = inputText,
                onValueChange = { inputText = it },
                enabled = isSessionActive,
                placeholder = {
                    Text(
                        if (isSessionActive) "Write a message..." else "Chat locked until booked time",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                },
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
            IconButton(
                onClick = {
                    if (isSessionActive && inputText.isNotBlank()) {
                        onSendMessage(inputText.trim())
                        inputText = ""
                    }
                },
                enabled = isSessionActive && inputText.isNotBlank(),
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        if (isSessionActive) Teal else Color.LightGray,
                        RoundedCornerShape(10.dp)
                    )
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "Not for emergencies. If you're in immediate danger, contact local emergency services.",
            fontSize = 10.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

// =====================================================================
// Shared Components
// =====================================================================
@Composable
private fun DateSelectorCard(
    windowStart: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    days: List<LocalDate>,
    onWindowChange: (LocalDate) -> Unit,
    onDateSelect: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)),
                fontWeight = FontWeight.Bold
            )
            Row {
                IconButton(
                    onClick = { onWindowChange(maxOf(today, windowStart.minusDays(5))) },
                    enabled = windowStart.isAfter(today),
                    modifier = Modifier.size(32.dp)
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Earlier days") }
                IconButton(
                    onClick = { onWindowChange(windowStart.plusDays(5)) },
                    modifier = Modifier.size(32.dp)
                ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Later days") }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { d ->
                val selected = d == selectedDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) Teal else Color(0xFFEFF5F5), RoundedCornerShape(10.dp))
                        .clickable { onDateSelect(d) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        d.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)),
                        fontSize = 11.sp,
                        color = if (selected) Color.White else Color.Gray
                    )
                    Text(
                        d.dayOfMonth.toString(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (selected) Color.White else Color.Black
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)),
            fontSize = 12.sp,
            color = Teal,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SlotCell(
    text: String,
    available: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .background(
                when {
                    !available -> Grey
                    selected -> Teal
                    else -> Color.White
                },
                RoundedCornerShape(10.dp)
            )
            .then(if (available) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = when {
                !available -> Color.Gray
                selected -> Color.White
                else -> Color.Black
            },
            textDecoration = if (available) null else TextDecoration.LineThrough
        )
    }
}

@Composable
private fun BookingConfirmDialog(
    timeRange: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("Booking Confirmation", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(12.dp))
            Text("Your booking session is only one hour,", fontSize = 13.sp)
            Text(timeRange, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) { Text("Cancel", color = Color.Gray) }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = Teal)) {
                    Text("Confirm")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupportScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.background(Brush.verticalGradient(listOf(BgTop, BgBottom))),
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 20.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            content = content
        )
    }
}

@Composable
private fun TabSwitch(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFCDEBEA), RoundedCornerShape(12.dp))
            .padding(4.dp)
    ) {
        items.forEachIndexed { i, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .background(if (i == selected) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) { Text(label, color = Teal, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
        }
    }
}
