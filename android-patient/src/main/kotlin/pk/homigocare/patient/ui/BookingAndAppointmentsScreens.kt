package pk.homigocare.patient.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.Appointment
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.ForWhom
import pk.homigocare.core.ui.HomigoCard
import pk.homigocare.core.ui.HomigoEmptyState
import pk.homigocare.core.ui.HomigoFilterChip
import pk.homigocare.core.ui.HomigoPrimaryButton
import pk.homigocare.core.ui.HomigoSecondaryButton
import pk.homigocare.core.ui.HomigoStatusPill
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.utils.NativeDeviceActions
import pk.homigocare.core.utils.SlotUtils
import pk.homigocare.patient.PatientDestination
import pk.homigocare.patient.PatientUiState
import pk.homigocare.patient.PatientViewModel

@Composable
fun BookingWizardScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    onBack: () -> Unit,
    onOpenEmergency: () -> Unit,
    onBookingCreated: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val context = LocalContext.current
    val pro = state.selectedProfessional ?: run {
        onBack()
        return
    }
    val days = remember { SlotUtils.next14Days() }
    var selectedDayIndex by remember {
        mutableIntStateOf(
            days.indexOfFirst { it.ymd == state.preselectedDateYmd }.takeIf { it >= 0 } ?: 0,
        )
    }
    var selectedSlot by remember { mutableStateOf(state.preselectedSlotHm) }
    var forWhom by remember { mutableStateOf(ForWhom.SELF) }
    var familyName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var redFlagChecked by remember { mutableStateOf(false) }
    var step by remember {
        mutableIntStateOf(if (state.preselectedSlotHm != null) 3 else 1)
    }

    val booked = state.lastBookedAppointment
    if (booked != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(HomigoColors.Bg)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = HomigoColors.Success, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(14.dp))
            Text(HomigoStrings.tr(lang, "booking_confirmed_title"), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            HomigoCard(modifier = Modifier.fillMaxWidth()) {
                Text("${HomigoStrings.tr(lang, "booking_id_label")}: ${booked.bookingId}", style = MaterialTheme.typography.titleMedium, color = HomigoColors.Primary)
                Spacer(Modifier.height(6.dp))
                Text("${booked.professionalName} · ${booked.specialty}", style = MaterialTheme.typography.bodyMedium)
                Text("${booked.date} · ${booked.slotTime}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(HomigoStrings.tr(lang, "pay_on_visit_note"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
            }
            Spacer(Modifier.height(16.dp))
            HomigoSecondaryButton(
                text = HomigoStrings.tr(lang, "add_to_calendar"),
                icon = Icons.Outlined.CalendarMonth,
                onClick = {
                    val startMs = SlotUtils.appointmentStartMillisKarachi(booked.date, booked.slotTime) ?: System.currentTimeMillis()
                    NativeDeviceActions.addAppointmentToCalendar(
                        context = context,
                        title = "HOMIGO CARE · ${booked.professionalName}",
                        description = "Booking ${booked.bookingId} (${booked.specialty})",
                        location = state.patient?.city ?: "Pakistan",
                        startMillis = startMs,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            HomigoPrimaryButton(
                text = HomigoStrings.tr(lang, "view_appointment"),
                onClick = { vm.navigate(PatientDestination.APPOINTMENTS) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    val chosenDay = days[selectedDayIndex]
    val lockedForDay = state.lockedSlotsByProDate[chosenDay.ymd].orEmpty()
    val slotsForDay = remember(pro.id, chosenDay.ymd, lockedForDay, pro.availability) {
        SlotUtils.availableSlotsForDate(
            schedule = pro.availability,
            dateYmd = chosenDay.ymd,
            weekdayIso = chosenDay.weekdayIso,
            lockedSlotTimes = lockedForDay,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (step > 1) step-- else onBack()
            }) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
            }
            Text(
                text = HomigoStrings.tr(lang, "book_step_$step"),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(color = HomigoColors.ErrorTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(state.errorMessage, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        when (step) {
            1 -> {
                HomigoCard {
                    Text(pro.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(pro.specialty, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    days.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            pair.forEach { d ->
                                val idx = days.indexOf(d)
                                val hasSlots = SlotUtils.availableSlotsForDate(
                                    pro.availability,
                                    d.ymd,
                                    d.weekdayIso,
                                    state.lockedSlotsByProDate[d.ymd].orEmpty(),
                                ).isNotEmpty()
                                HomigoFilterChip(
                                    label = d.ymd,
                                    selected = selectedDayIndex == idx,
                                    onClick = {
                                        selectedDayIndex = idx
                                        selectedSlot = null
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                if (!hasSlots && selectedDayIndex == idx) {
                                    // Visual cue handled on Step 2
                                }
                            }
                        }
                    }
                }
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "next"),
                    onClick = { step = 2 },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "booking_step1_next",
                )
            }

            2 -> {
                HomigoCard {
                    Text("${chosenDay.ymd} · ${pro.fullName}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    if (slotsForDay.isEmpty()) {
                        Text(HomigoStrings.tr(lang, "no_slots_date"), color = HomigoColors.Slate)
                    } else {
                        slotsForDay.chunked(3).forEach { rowSlots ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                rowSlots.forEach { slot ->
                                    HomigoFilterChip(
                                        label = slot,
                                        selected = selectedSlot == slot,
                                        onClick = { selectedSlot = slot },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - rowSlots.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "next"),
                    enabled = selectedSlot != null,
                    onClick = { step = 3 },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "booking_step2_next",
                )
            }

            3 -> {
                HomigoCard {
                    Text(HomigoStrings.tr(lang, "for_whom"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomigoFilterChip(HomigoStrings.tr(lang, "myself"), forWhom == ForWhom.SELF, { forWhom = ForWhom.SELF })
                        HomigoFilterChip(HomigoStrings.tr(lang, "family_member"), forWhom == ForWhom.FAMILY, { forWhom = ForWhom.FAMILY })
                    }
                    if (forWhom == ForWhom.FAMILY) {
                        Spacer(Modifier.height(10.dp))
                        if (state.familyMembers.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                state.familyMembers.forEach { fm ->
                                    HomigoFilterChip(
                                        label = "${fm.name} (${fm.relation})",
                                        selected = familyName == fm.name,
                                        onClick = { familyName = fm.name },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        HomigoTextField(
                            value = familyName,
                            onValueChange = { familyName = it },
                            label = HomigoStrings.tr(lang, "other_family_name"),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = HomigoStrings.tr(lang, "patient_notes"),
                        placeholder = HomigoStrings.tr(lang, "visit_notes_hint"),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                    )
                }

                Surface(
                    color = HomigoColors.ErrorTint,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { redFlagChecked = !redFlagChecked },
                        ) {
                            Checkbox(
                                checked = redFlagChecked,
                                onCheckedChange = { redFlagChecked = it },
                                colors = CheckboxDefaults.colors(checkedColor = HomigoColors.Error),
                            )
                            Text(HomigoStrings.tr(lang, "red_flag_label"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Ink)
                        }
                        if (redFlagChecked) {
                            Spacer(Modifier.height(8.dp))
                            Text(HomigoStrings.tr(lang, "red_flag_blocked"), color = HomigoColors.Error, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            HomigoPrimaryButton(
                                text = HomigoStrings.tr(lang, "call_1122_cta"),
                                icon = Icons.Outlined.Emergency,
                                containerColor = HomigoColors.Error,
                                onClick = onOpenEmergency,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "next"),
                    enabled = !redFlagChecked && (forWhom == ForWhom.SELF || familyName.trim().length >= 2),
                    onClick = { step = 4 },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "booking_step3_next",
                )
            }

            4 -> {
                HomigoCard {
                    Text(pro.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(pro.specialty, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("${chosenDay.ymd} · ${selectedSlot.orEmpty()}", style = MaterialTheme.typography.titleSmall, color = HomigoColors.Primary)
                    Text(
                        text = if (forWhom == ForWhom.FAMILY) "${HomigoStrings.tr(lang, "family_member")}: $familyName" else HomigoStrings.tr(lang, "myself"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (notes.isNotBlank()) {
                        Text("${HomigoStrings.tr(lang, "patient_notes")}: $notes", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(HomigoStrings.tr(lang, "pay_on_visit_note"), style = MaterialTheme.typography.labelSmall, color = HomigoColors.Slate)
                }

                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "confirm_booking_cta"),
                    loading = state.actionLoading,
                    onClick = {
                        val slot = selectedSlot ?: return@HomigoPrimaryButton
                        vm.bookAppointment(
                            pro = pro,
                            dateYmd = chosenDay.ymd,
                            slotHm = slot,
                            forWhom = forWhom,
                            familyName = familyName.takeIf { forWhom == ForWhom.FAMILY },
                            notes = notes,
                            onSuccess = { onBookingCreated() },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "booking_confirm_btn",
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientAppointmentsScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    var tab by remember { mutableIntStateOf(0) } // 0 Upcoming, 1 Past, 2 Cancelled
    var detailAppt by remember { mutableStateOf<Appointment?>(null) }
    var ratingAppt by remember { mutableStateOf<Appointment?>(null) }
    var rescheduleAppt by remember { mutableStateOf<Appointment?>(null) }

    val filtered = remember(state.appointments, tab) {
        when (tab) {
            0 -> state.appointments.filter { it.status == AppointmentStatus.PENDING || it.status == AppointmentStatus.CONFIRMED }
            1 -> state.appointments.filter { it.status == AppointmentStatus.COMPLETED }
            else -> state.appointments.filter { it.status == AppointmentStatus.CANCELLED || it.status == AppointmentStatus.DECLINED }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Text(HomigoStrings.tr(lang, "nav_appointments"), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_upcoming"), tab == 0, { tab = 0 }, testTag = "appt_tab_upcoming")
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_past"), tab == 1, { tab = 1 }, testTag = "appt_tab_past")
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_cancelled"), tab == 2, { tab = 2 }, testTag = "appt_tab_cancelled")
        }
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            HomigoEmptyState(
                icon = Icons.Outlined.EventBusy,
                title = HomigoStrings.tr(lang, "no_appointments"),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { appt ->
                    HomigoCard(onClick = { detailAppt = appt }) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(appt.professionalName, style = MaterialTheme.typography.titleMedium)
                            HomigoStatusPill(appt.status.value, lang)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${appt.specialty} · ${appt.bookingId}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = HomigoColors.Primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${appt.date} · ${appt.slotTime}", style = MaterialTheme.typography.labelMedium, color = HomigoColors.Primary)
                        }
                        if (appt.proUnavailable) {
                            Spacer(Modifier.height(6.dp))
                            Text(HomigoStrings.tr(lang, "pro_unavailable_banner"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Error)
                        }
                        if (appt.status == AppointmentStatus.COMPLETED && appt.rating == null) {
                            Spacer(Modifier.height(8.dp))
                            HomigoPrimaryButton(
                                text = HomigoStrings.tr(lang, "rate"),
                                icon = Icons.Outlined.Star,
                                onClick = { ratingAppt = appt },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

    detailAppt?.let { appt ->
        ModalBottomSheet(onDismissRequest = { detailAppt = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(HomigoStrings.tr(lang, "appointment_details"), style = MaterialTheme.typography.titleLarge)
                Text("${appt.professionalName} · ${appt.specialty}", style = MaterialTheme.typography.titleMedium)
                Text("${HomigoStrings.tr(lang, "booking_id_label")}: ${appt.bookingId}")
                Text("${appt.date} · ${appt.slotTime}")
                if (!appt.notes.isNullOrBlank()) {
                    Text("${HomigoStrings.tr(lang, "patient_notes")}: ${appt.notes}", style = MaterialTheme.typography.bodySmall)
                }
                if (appt.status == AppointmentStatus.PENDING || appt.status == AppointmentStatus.CONFIRMED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        HomigoSecondaryButton(
                            text = HomigoStrings.tr(lang, "reschedule"),
                            onClick = {
                                detailAppt = null
                                rescheduleAppt = appt
                            },
                            modifier = Modifier.weight(1f),
                        )
                        HomigoPrimaryButton(
                            text = HomigoStrings.tr(lang, "cancel_appointment"),
                            containerColor = HomigoColors.Error,
                            onClick = {
                                detailAppt = null
                                vm.cancelAppointment(appt)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    rescheduleAppt?.let { appt ->
        val pro = state.professionals.firstOrNull { it.id == appt.professionalId }
        val days = remember { SlotUtils.next14Days() }
        var dayIdx by remember { mutableIntStateOf(0) }
        var pickedSlot by remember { mutableStateOf<String?>(null) }
        val day = days[dayIdx]
        val slots = remember(pro, day.ymd) {
            if (pro == null) emptyList()
            else SlotUtils.availableSlotsForDate(pro.availability, day.ymd, day.weekdayIso)
        }

        AlertDialog(
            onDismissRequest = { rescheduleAppt = null },
            title = { Text(HomigoStrings.tr(lang, "reschedule_select_slot")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        days.take(7).forEachIndexed { i, d ->
                            HomigoFilterChip(d.ymd.takeLast(5), dayIdx == i, { dayIdx = i; pickedSlot = null })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        slots.forEach { s ->
                            HomigoFilterChip(s, pickedSlot == s, { pickedSlot = s })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pickedSlot != null,
                    onClick = {
                        val s = pickedSlot ?: return@TextButton
                        rescheduleAppt = null
                        vm.rescheduleAppointment(appt, day.ymd, s)
                    },
                ) {
                    Text(HomigoStrings.tr(lang, "confirm"))
                }
            },
            dismissButton = {
                TextButton(onClick = { rescheduleAppt = null }) { Text(HomigoStrings.tr(lang, "cancel")) }
            },
        )
    }

    ratingAppt?.let { appt ->
        var stars by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { ratingAppt = null },
            title = { Text(HomigoStrings.tr(lang, "rate_visit_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        (1..5).forEach { value ->
                            IconButton(onClick = { stars = value }) {
                                Icon(
                                    Icons.Outlined.Star,
                                    contentDescription = "$value stars",
                                    tint = if (value <= stars) HomigoColors.Star else HomigoColors.Line,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                    }
                    HomigoTextField(
                        value = comment,
                        onValueChange = { comment = it.take(200) },
                        label = HomigoStrings.tr(lang, "rate_comment_hint"),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    ratingAppt = null
                    vm.submitRating(appt, stars, comment)
                }) {
                    Text(HomigoStrings.tr(lang, "submit_rating"))
                }
            },
            dismissButton = {
                TextButton(onClick = { ratingAppt = null }) { Text(HomigoStrings.tr(lang, "cancel")) }
            },
        )
    }
}
