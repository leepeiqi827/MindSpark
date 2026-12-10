package com.example.mindspark.consultation

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindspark.mood.SupabaseProvider
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

val CAMPUS_ZONE: ZoneId = ZoneId.of("Asia/Kuala_Lumpur")

@Serializable
private data class CounsellorRow(
    @SerialName("counsellor_id") val counsellorId: String,
    @SerialName("display_name") val displayName: String,
    val focus: String = "",
    @SerialName("is_trained_peer") val isTrainedPeer: Boolean = true
)

@Serializable
private data class AvailabilityRow(
    val weekday: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String
)

@Serializable
private data class BookedSlotRow(val timeslot: String)

@Serializable
private data class AppointmentInsert(
    @SerialName("counsellor_id") val counsellorId: String,
    val timeslot: String,
    @SerialName("meet_link") val meetLink: String?,
    val status: String,
    @SerialName("student_email") val studentEmail: String?
)

@Serializable
private data class AppointmentRow(
    @SerialName("appointment_id") val appointmentId: String,
    @SerialName("counsellor_id") val counsellorId: String,
    val timeslot: String,
    @SerialName("meet_link") val meetLink: String? = null,
    val status: String = "booked"
)

class SlotTakenException : Exception("That slot has just been booked by someone else")

class SchedulerRepository(
    private val client: SupabaseClient = SupabaseProvider.client
) {
    suspend fun fetchCounsellors(): List<Counsellor> =
        client.from("counsellors")
            .select()
            .decodeList<CounsellorRow>()
            .map { Counsellor(it.counsellorId, it.displayName, it.focus, it.isTrainedPeer) }

    suspend fun fetchMyAppointments(counsellorMap: Map<String, String>): List<AppointmentItem> =
        client.from("appointment")
            .select()
            .decodeList<AppointmentRow>()
            .map { row ->
                AppointmentItem(
                    appointmentId = row.appointmentId,
                    counsellorId = row.counsellorId,
                    counsellorName = counsellorMap[row.counsellorId] ?: "Peer Counselor",
                    timeslot = OffsetDateTime.parse(row.timeslot).toInstant(),
                    meetLink = row.meetLink,
                    status = row.status
                )
            }
            .sortedByDescending { it.timeslot }

    suspend fun fetchAvailability(counsellorId: String): Map<Int, Pair<LocalTime, LocalTime>> =
        client.from("availability")
            .select { filter { eq("counsellor_id", counsellorId) } }
            .decodeList<AvailabilityRow>()
            .associate { it.weekday to (LocalTime.parse(it.startTime) to LocalTime.parse(it.endTime)) }

    suspend fun fetchBooked(counsellorId: String, from: Instant, to: Instant): List<Instant> =
        client.postgrest
            .rpc(
                "booked_slots",
                buildJsonObject {
                    put("p_counsellor", counsellorId)
                    put("p_from", from.toString())
                    put("p_to", to.toString())
                }
            )
            .decodeList<BookedSlotRow>()
            .map { OffsetDateTime.parse(it.timeslot).toInstant() }

    suspend fun book(counsellorId: String, timeslot: Instant, type: ConsultType, alias: String): String {
        val currentUserEmail = client.auth.currentUserOrNull()?.email

        val meetLinkValue = if (type == ConsultType.MEET) {
            val p1 = UUID.randomUUID().toString().take(3)
            val p2 = UUID.randomUUID().toString().take(4)
            val p3 = UUID.randomUUID().toString().take(3)
            "https://meet.google.com/$p1-$p2-$p3"
        } else {
            "direct:$alias"
        }

        try {
            client.from("appointment")
                .insert(
                    AppointmentInsert(
                        counsellorId = counsellorId,
                        timeslot = timeslot.toString(),
                        meetLink = meetLinkValue,
                        status = "booked",
                        studentEmail = currentUserEmail
                    )
                )
            return meetLinkValue
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("23505") || msg.contains("duplicate key", ignoreCase = true)) {
                throw SlotTakenException()
            }
            throw e
        }
    }

    suspend fun updateStatus(appointmentId: String, newStatus: String) {
        client.from("appointment")
            .update({
                set("status", newStatus)
            }) {
                filter { eq("appointment_id", appointmentId) }
            }
    }
}

class SchedulerViewModel(
    private val repo: SchedulerRepository = SchedulerRepository()
) : ViewModel() {

    var counsellors by mutableStateOf(emptyList<Counsellor>())
        private set

    var myAppointments by mutableStateOf(emptyList<AppointmentItem>())
        private set

    var chatMessages by mutableStateOf(emptyList<ChatMessage>())
        private set

    var message by mutableStateOf<String?>(null)

    private var availability by mutableStateOf(emptyMap<Int, Pair<LocalTime, LocalTime>>())
    private var booked by mutableStateOf(emptyList<Instant>())

    init {
        loadInitialData()
    }

    fun loadInitialData() {
        viewModelScope.launch {
            try {
                val list = repo.fetchCounsellors()
                counsellors = list
                val nameMap = list.associate { it.id to it.name }
                myAppointments = repo.fetchMyAppointments(nameMap)
            } catch (e: Exception) {
                Log.e("SchedulerVM", "load initial data failed", e)
                message = "Could not load data: ${e.message}"
            }
        }
    }

    fun openCounsellorById(counsellorId: String) {
        availability = emptyMap()
        booked = emptyList()
        viewModelScope.launch {
            try {
                availability = repo.fetchAvailability(counsellorId)
                val now = Instant.now()
                booked = repo.fetchBooked(counsellorId, now, now.plus(60, ChronoUnit.DAYS))
            } catch (e: Exception) {
                Log.e("SchedulerVM", "load times failed", e)
                message = "Could not load times: ${e.message}"
            }
        }
    }

    fun slotsFor(date: LocalDate): List<Slot> {
        val hours = availability[date.dayOfWeek.value] ?: return emptyList()
        val takenThatDay = booked
            .map { it.atZone(CAMPUS_ZONE) }
            .filter { it.toLocalDate() == date }
            .map { it.toLocalTime() }
            .toSet()
        return buildSlots(date, hours.first, hours.second, takenThatDay)
    }

    fun book(
        c: Counsellor,
        type: ConsultType,
        date: LocalDate,
        time: LocalTime,
        alias: String,
        onBooked: (AppointmentItem) -> Unit
    ) {
        val timeslot = date.atTime(time).atZone(CAMPUS_ZONE).toInstant()
        viewModelScope.launch {
            try {
                val link = repo.book(c.id, timeslot, type, alias)
                loadInitialData()
                val created = AppointmentItem(
                    appointmentId = UUID.randomUUID().toString(),
                    counsellorId = c.id,
                    counsellorName = c.name,
                    timeslot = timeslot,
                    meetLink = link,
                    status = "booked"
                )
                onBooked(created)
            } catch (e: SlotTakenException) {
                message = "Sorry, that time was just taken. Please choose another."
                openCounsellorById(c.id)
            } catch (e: Exception) {
                Log.e("SchedulerVM", "book failed", e)
                message = "Could not book: ${e.message}"
            }
        }
    }

    fun reschedule(
        oldAppointment: AppointmentItem,
        newDate: LocalDate,
        newTime: LocalTime,
        onRescheduled: (AppointmentItem) -> Unit
    ) {
        val newTimeslot = newDate.atTime(newTime).atZone(CAMPUS_ZONE).toInstant()
        val type = if (oldAppointment.isDirectMessage) ConsultType.DIRECT else ConsultType.MEET
        val alias = oldAppointment.alias
        viewModelScope.launch {
            try {
                repo.updateStatus(oldAppointment.appointmentId, "rescheduled")
                val link = repo.book(oldAppointment.counsellorId, newTimeslot, type, alias)
                loadInitialData()
                val updated = oldAppointment.copy(
                    appointmentId = UUID.randomUUID().toString(),
                    timeslot = newTimeslot,
                    meetLink = link,
                    status = "booked"
                )
                onRescheduled(updated)
            } catch (e: SlotTakenException) {
                message = "Sorry, that time was just taken. Please choose another."
                openCounsellorById(oldAppointment.counsellorId)
            } catch (e: Exception) {
                Log.e("SchedulerVM", "reschedule failed", e)
                message = "Could not reschedule: ${e.message}"
            }
        }
    }

    fun cancelAppointment(appointmentId: String, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                repo.updateStatus(appointmentId, "cancelled")
                message = "Appointment cancelled"
                loadInitialData()
                onDone()
            } catch (e: Exception) {
                Log.e("SchedulerVM", "cancel failed", e)
                message = "Cancel failed: ${e.message}"
            }
        }
    }

    fun openChatFor(appt: AppointmentItem) {
        chatMessages = listOf(
            ChatMessage(
                id = "welcome",
                text = "Hi ${appt.alias}, I'm ${appt.counsellorName.removePrefix("Ms. ")}. I'm glad you reached out. This is your space to talk, without judgment.",
                timeText = "9:40 AM",
                isFromUser = false,
                senderName = appt.counsellorName
            )
        )
    }

    fun sendChatMessage(text: String) {
        val nowFmt = LocalTime.now(CAMPUS_ZONE).format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
        chatMessages = chatMessages + ChatMessage(
            id = UUID.randomUUID().toString(),
            text = text,
            timeText = nowFmt,
            isFromUser = true,
            senderName = "You"
        )
    }
}

private sealed interface ScreenRoute {
    data class Home(val initialTab: Int = 0) : ScreenRoute
    data class Book(val counsellor: Counsellor) : ScreenRoute
    data class Confirmed(val appointment: AppointmentItem) : ScreenRoute
    data class Reschedule(val appointment: AppointmentItem) : ScreenRoute
    data class Cancel(val appointment: AppointmentItem) : ScreenRoute
    data class Chat(val appointment: AppointmentItem) : ScreenRoute
}

@Composable
fun ConsultationFlow(
    onBack: () -> Unit = {},
    vm: SchedulerViewModel = viewModel()
) {
    var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home(0)) }
    val context = LocalContext.current

    LaunchedEffect(vm.message) {
        vm.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.message = null
        }
    }

    BackHandler(enabled = route !is ScreenRoute.Home) {
        route = ScreenRoute.Home(0)
    }

    when (val current = route) {
        is ScreenRoute.Home -> {
            PeerSupportScreen(
                counsellors = vm.counsellors,
                appointments = vm.myAppointments,
                initialTab = current.initialTab,
                onBack = onBack,
                onViewTimes = {
                    vm.openCounsellorById(it.id)
                    route = ScreenRoute.Book(it)
                },
                onOpenChat = {
                    vm.openChatFor(it)
                    route = ScreenRoute.Chat(it)
                },
                onOpenReschedule = {
                    vm.openCounsellorById(it.counsellorId)
                    route = ScreenRoute.Reschedule(it)
                },
                onOpenCancel = {
                    route = ScreenRoute.Cancel(it)
                }
            )
        }
        is ScreenRoute.Book -> {
            BookConsultationScreen(
                counsellor = current.counsellor,
                slotsFor = vm::slotsFor,
                onBack = { route = ScreenRoute.Home(0) },
                onConfirm = { type, date, time, alias ->
                    vm.book(current.counsellor, type, date, time, alias) { createdAppt ->
                        route = ScreenRoute.Confirmed(createdAppt)
                    }
                }
            )
        }
        is ScreenRoute.Confirmed -> {
            BookingConfirmedScreen(
                appointment = current.appointment,
                onBack = { route = ScreenRoute.Home(0) },
                onViewMyAppointments = { route = ScreenRoute.Home(1) },
                onBookAnother = { route = ScreenRoute.Home(0) }
            )
        }
        is ScreenRoute.Reschedule -> {
            RescheduleScreen(
                appointment = current.appointment,
                slotsFor = vm::slotsFor,
                onBack = { route = ScreenRoute.Home(1) },
                onConfirmNewTime = { newDate, newTime ->
                    vm.reschedule(current.appointment, newDate, newTime) { updatedAppt ->
                        route = ScreenRoute.Confirmed(updatedAppt)
                    }
                }
            )
        }
        is ScreenRoute.Cancel -> {
            CancelAppointmentScreen(
                appointment = current.appointment,
                onBack = { route = ScreenRoute.Home(1) },
                onReschedule = {
                    vm.openCounsellorById(current.appointment.counsellorId)
                    route = ScreenRoute.Reschedule(current.appointment)
                },
                onConfirmCancel = {
                    vm.cancelAppointment(current.appointment.appointmentId) {
                        route = ScreenRoute.Home(1)
                    }
                }
            )
        }
        is ScreenRoute.Chat -> {
            PrivateConsultationScreen(
                appointment = current.appointment,
                messages = vm.chatMessages,
                onBack = { route = ScreenRoute.Home(1) },
                onSendMessage = { vm.sendChatMessage(it) }
            )
        }
    }
}
