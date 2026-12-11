package pk.homigocare.professional.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.Appointment
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.AvailabilitySchedule
import pk.homigocare.core.models.HomigoConstants
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.ui.HomigoBrandLogo
import pk.homigocare.core.ui.HomigoCard
import pk.homigocare.core.ui.HomigoDemoRibbon
import pk.homigocare.core.ui.HomigoDisclaimerBanner
import pk.homigocare.core.ui.HomigoEmptyState
import pk.homigocare.core.ui.HomigoFilterChip
import pk.homigocare.core.ui.HomigoHeroCard
import pk.homigocare.core.ui.HomigoLanguageToggle
import pk.homigocare.core.ui.HomigoPrimaryButton
import pk.homigocare.core.ui.HomigoSecondaryButton
import pk.homigocare.core.ui.HomigoStatusPill
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.ui.PatientAvatarMedallion
import pk.homigocare.core.utils.SlotUtils
import pk.homigocare.professional.ProDestination
import pk.homigocare.professional.ProUiState
import pk.homigocare.professional.ProViewModel

@Composable
fun ProDashboardScreen(
    state: ProUiState,
    vm: ProViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val pro = state.professional
    val todayYmd = remember { SlotUtils.karachiNow().ymd }

    val todayCount = state.appointments.count { it.date == todayYmd && (it.status == AppointmentStatus.CONFIRMED || it.status == AppointmentStatus.PENDING) }
    val upcomingCount = state.appointments.count { it.status == AppointmentStatus.CONFIRMED }
    val pendingCount = state.appointments.count { it.status == AppointmentStatus.PENDING }
    val completedCount = state.appointments.count { it.status == AppointmentStatus.COMPLETED }
    val uniquePatients = state.appointments.map { it.patientId }.distinct().size
    val nextThree = state.appointments.filter { it.status == AppointmentStatus.PENDING || it.status == AppointmentStatus.CONFIRMED }.take(3)

    LazyColumn(
        modifier = modifier.fillMaxSize().background(HomigoColors.Bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoBrandLogo(size = 34.dp)
                    HomigoDemoRibbon(lang)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
                    IconButton(onClick = { vm.navigate(ProDestination.NOTIFICATIONS) }) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationsCount > 0) {
                                    Badge(containerColor = HomigoColors.Accent) { Text("${state.unreadNotificationsCount}") }
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Notifications, contentDescription = HomigoStrings.tr(lang, "notifications"), tint = HomigoColors.Primary)
                        }
                    }
                }
            }
        }

        item {
            HomigoHeroCard {
                Text("${HomigoStrings.tr(lang, "greeting")}, ${pro?.fullName?.ifBlank { "Doctor" } ?: "Doctor"}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("${pro?.specialty.orEmpty()} · ${pro?.city.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(HomigoStrings.tr(lang, "accepting_bookings"), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Switch(
                                checked = pro?.acceptingBookings == true,
                                onCheckedChange = { vm.toggleAcceptingBookings(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = HomigoColors.Aqua),
                            )
                        }
                    }
                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(HomigoStrings.tr(lang, "online_now"), style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Switch(
                                checked = state.isOnlineNow,
                                onCheckedChange = { vm.toggleOnlineStatus(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = HomigoColors.Success),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProStatCard(todayCount.toString(), HomigoStrings.tr(lang, "stat_today"), Modifier.weight(1f))
                    ProStatCard(upcomingCount.toString(), HomigoStrings.tr(lang, "stat_upcoming"), Modifier.weight(1f))
                    ProStatCard(pendingCount.toString(), HomigoStrings.tr(lang, "stat_pending"), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProStatCard(completedCount.toString(), HomigoStrings.tr(lang, "stat_completed"), Modifier.weight(1f))
                    ProStatCard(if ((pro?.totalRatings ?: 0) > 0) "★ ${pro?.avgRating}" else "—", HomigoStrings.tr(lang, "stat_rating"), Modifier.weight(1f))
                    ProStatCard(uniquePatients.toString(), HomigoStrings.tr(lang, "stat_patients"), Modifier.weight(1f))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(HomigoStrings.tr(lang, "next_appointments"), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { vm.navigate(ProDestination.APPOINTMENTS) }) {
                    Text(HomigoStrings.tr(lang, "home_see_all"))
                }
            }
        }

        if (nextThree.isEmpty()) {
            item {
                HomigoEmptyState(Icons.Outlined.EventBusy, HomigoStrings.tr(lang, "no_appointments"))
            }
        } else {
            items(nextThree, key = { it.id }) { appt ->
                ProAppointmentCard(appt = appt, state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun ProStatCard(value: String, label: String, modifier: Modifier = Modifier) {
    HomigoCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = HomigoColors.Primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = HomigoColors.Slate, maxLines = 1)
    }
}

@Composable
fun ProAppointmentsScreen(
    state: ProUiState,
    vm: ProViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    var tab by remember { mutableIntStateOf(0) } // 0 Requests, 1 Upcoming, 2 Past
    val filtered = remember(state.appointments, tab) {
        when (tab) {
            0 -> state.appointments.filter { it.status == AppointmentStatus.PENDING }
            1 -> state.appointments.filter { it.status == AppointmentStatus.CONFIRMED }
            else -> state.appointments.filter { it.status == AppointmentStatus.COMPLETED || it.status == AppointmentStatus.DECLINED || it.status == AppointmentStatus.CANCELLED }
        }
    }

    Column(modifier = modifier.fillMaxSize().background(HomigoColors.Bg).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Text(HomigoStrings.tr(lang, "nav_appointments"), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_requests"), tab == 0, { tab = 0 })
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_upcoming"), tab == 1, { tab = 1 })
            HomigoFilterChip(HomigoStrings.tr(lang, "tab_past"), tab == 2, { tab = 2 })
        }
        if (!state.errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(color = HomigoColors.ErrorTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(state.errorMessage, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            HomigoEmptyState(Icons.Outlined.EventBusy, HomigoStrings.tr(lang, "no_appointments"))
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 104.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filtered, key = { it.id }) { appt ->
                    ProAppointmentCard(appt = appt, state = state, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun ProAppointmentCard(
    appt: Appointment,
    state: ProUiState,
    vm: ProViewModel,
) {
    val lang = state.language
    var reasonDialogTarget by remember { mutableStateOf<AppointmentStatus?>(null) }
    var customReason by remember { mutableStateOf("") }

    HomigoCard {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(appt.patientName, style = MaterialTheme.typography.titleMedium)
                Text("${appt.bookingId} · ${appt.forWhom.value}", style = MaterialTheme.typography.labelSmall, color = HomigoColors.Slate)
            }
            HomigoStatusPill(appt.status.value, lang)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = HomigoColors.Primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("${appt.date} · ${appt.slotTime}", style = MaterialTheme.typography.labelMedium, color = HomigoColors.Primary)
        }
        if (!appt.notes.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("${HomigoStrings.tr(lang, "patient_notes")}: ${appt.notes}", style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
        }
        if (!appt.medicalNotes.isNullOrBlank()) {
            Text("${HomigoStrings.tr(lang, "medical_notes")}: ${appt.medicalNotes}", style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
        }

        if (appt.status == AppointmentStatus.PENDING) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HomigoSecondaryButton(
                    text = HomigoStrings.tr(lang, "decline"),
                    icon = Icons.Outlined.Close,
                    tint = HomigoColors.Error,
                    onClick = { customReason = HomigoConstants.declineReasons.first(); reasonDialogTarget = AppointmentStatus.DECLINED },
                    modifier = Modifier.weight(1f),
                )
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "accept"),
                    icon = Icons.Outlined.Check,
                    onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.CONFIRMED) },
                    modifier = Modifier.weight(1f),
                )
            }
        } else if (appt.status == AppointmentStatus.CONFIRMED) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HomigoSecondaryButton(
                    text = HomigoStrings.tr(lang, "cancel"),
                    tint = HomigoColors.Error,
                    onClick = { customReason = HomigoConstants.cancelReasons.first(); reasonDialogTarget = AppointmentStatus.CANCELLED },
                    modifier = Modifier.weight(1f),
                )
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "mark_completed"),
                    icon = Icons.Outlined.DoneAll,
                    onClick = { vm.updateAppointmentStatus(appt, AppointmentStatus.COMPLETED) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    reasonDialogTarget?.let { target ->
        val presets = if (target == AppointmentStatus.DECLINED) HomigoConstants.declineReasons else HomigoConstants.cancelReasons
        AlertDialog(
            onDismissRequest = { reasonDialogTarget = null },
            title = { Text(HomigoStrings.tr(lang, if (target == AppointmentStatus.DECLINED) "decline_reason" else "cancel_reason")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { r ->
                        HomigoFilterChip(r, customReason == r, { customReason = r })
                    }
                    HomigoTextField(value = customReason, onValueChange = { customReason = it }, label = "Details")
                }
            },
            confirmButton = {
                TextButton(enabled = customReason.trim().isNotEmpty(), onClick = {
                    val finalReason = customReason.trim()
                    reasonDialogTarget = null
                    vm.updateAppointmentStatus(appt, target, reason = finalReason)
                }) { Text(HomigoStrings.tr(lang, "confirm")) }
            },
            dismissButton = {
                TextButton(onClick = { reasonDialogTarget = null }) { Text(HomigoStrings.tr(lang, "cancel")) }
            },
        )
    }
}

@Composable
fun ProAvailabilityScreen(
    state: ProUiState,
    vm: ProViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val current = state.professional?.availability ?: AvailabilitySchedule()
    var days by remember(state.professional?.id) { mutableStateOf(current.days) }
    var startTime by remember(state.professional?.id) { mutableStateOf(current.startTime) }
    var endTime by remember(state.professional?.id) { mutableStateOf(current.endTime) }
    var slotMinutes by remember(state.professional?.id) { mutableIntStateOf(current.slotMinutes) }
    var offDates by remember(state.professional?.id) { mutableStateOf(current.offDates) }
    var newOffDate by remember { mutableStateOf(SlotUtils.karachiNow().ymd) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val draftSchedule = AvailabilitySchedule(days, startTime, endTime, slotMinutes, offDates)
    val previewSlots = remember(draftSchedule) { SlotUtils.generateDaySlots(draftSchedule) }
    val weekdayLabels = listOf(1 to "weekday_mon", 2 to "weekday_tue", 3 to "weekday_wed", 4 to "weekday_thu", 5 to "weekday_fri", 6 to "weekday_sat", 7 to "weekday_sun")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(HomigoStrings.tr(lang, "nav_availability"), style = MaterialTheme.typography.headlineMedium)
        HomigoDisclaimerBanner(text = HomigoStrings.tr(lang, "avail_future_banner"))

        HomigoCard {
            Text(HomigoStrings.tr(lang, "avail_days"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                weekdayLabels.forEach { (num, key) ->
                    val selected = days.contains(num)
                    HomigoFilterChip(
                        label = HomigoStrings.tr(lang, key),
                        selected = selected,
                        onClick = { days = if (selected) (days - num) else (days + num).sorted() },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(HomigoStrings.tr(lang, "avail_start"), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("08:00", "09:00", "10:00", "12:00", "14:00").forEach { t ->
                    HomigoFilterChip(t, startTime == t, { startTime = t })
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(HomigoStrings.tr(lang, "avail_end"), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("16:00", "18:00", "20:00", "22:00").forEach { t ->
                    HomigoFilterChip(t, endTime == t, { endTime = t })
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(HomigoStrings.tr(lang, "avail_slot_len"), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { m ->
                    HomigoFilterChip("$m ${HomigoStrings.tr(lang, "minutes_short")}", slotMinutes == m, { slotMinutes = m })
                }
            }
        }

        HomigoCard {
            Text(HomigoStrings.tr(lang, "avail_off_dates"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HomigoTextField(value = newOffDate, onValueChange = { newOffDate = it }, label = "YYYY-MM-DD", modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    val trimmed = newOffDate.trim()
                    if (trimmed.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) && !offDates.contains(trimmed)) {
                        offDates = (offDates + trimmed).sorted()
                    }
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = HomigoStrings.tr(lang, "add_off_date"), tint = HomigoColors.Primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (offDates.isEmpty()) {
                Text(HomigoStrings.tr(lang, "no_off_dates"), style = MaterialTheme.typography.bodySmall)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    offDates.forEach { d ->
                        HomigoFilterChip("$d ✕", true, { offDates = offDates - d })
                    }
                }
            }
        }

        HomigoCard {
            Text("${HomigoStrings.tr(lang, "avail_preview")} (${previewSlots.size})", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                previewSlots.take(12).forEach { s -> HomigoFilterChip(s, false, {}) }
            }
        }

        errorText?.let { Text(it, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall) }

        HomigoPrimaryButton(
            text = HomigoStrings.tr(lang, "save"),
            loading = state.actionLoading,
            onClick = {
                if (days.isEmpty()) {
                    errorText = HomigoStrings.tr(lang, "avail_error_days")
                    return@HomigoPrimaryButton
                }
                val sMin = SlotUtils.parseHmToMinutes(startTime) ?: 0
                val eMin = SlotUtils.parseHmToMinutes(endTime) ?: 0
                if (eMin <= sMin) {
                    errorText = HomigoStrings.tr(lang, "avail_error_time")
                    return@HomigoPrimaryButton
                }
                errorText = null
                vm.saveAvailability(draftSchedule)
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "pro_save_availability_btn",
        )
    }
}

@Composable
fun ProProfileSettingsScreen(
    state: ProUiState,
    vm: ProViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val pro = state.professional
    var showPreview by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(HomigoStrings.tr(lang, "nav_profile"), style = MaterialTheme.typography.headlineMedium)
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        HomigoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!pro?.photoUrl.isNullOrBlank()) {
                    AsyncImage(model = pro.photoUrl, contentDescription = pro.fullName, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
                } else {
                    PatientAvatarMedallion(size = 64.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(pro?.fullName?.ifBlank { "Professional" } ?: "Professional", style = MaterialTheme.typography.titleLarge)
                    Text("${pro?.specialty.orEmpty()} · ${pro?.city.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                }
                pro?.let { HomigoStatusPill(it.status.value, lang) }
            }
        }

        if (pro != null) {
            HomigoSecondaryButton(text = HomigoStrings.tr(lang, "edit_profile"), onClick = { showEditDialog = true }, modifier = Modifier.fillMaxWidth())
            HomigoSecondaryButton(text = HomigoStrings.tr(lang, "public_preview"), icon = Icons.Outlined.Preview, onClick = { showPreview = true }, modifier = Modifier.fillMaxWidth())
        }
        HomigoSecondaryButton(text = "${HomigoStrings.tr(lang, "notifications")} (${state.unreadNotificationsCount})", icon = Icons.Outlined.Notifications, onClick = { vm.navigate(ProDestination.NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth())
        HomigoSecondaryButton(text = HomigoStrings.tr(lang, "help_faq"), icon = Icons.AutoMirrored.Outlined.HelpOutline, onClick = { showFaq = true }, modifier = Modifier.fillMaxWidth())
        HomigoSecondaryButton(text = HomigoStrings.tr(lang, "open_console"), icon = Icons.Outlined.Terminal, onClick = { HomigoConsole.openPanel() }, modifier = Modifier.fillMaxWidth())

        HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))

        HomigoSecondaryButton(
            text = HomigoStrings.tr(lang, "logout"),
            icon = Icons.AutoMirrored.Outlined.Logout,
            tint = HomigoColors.Error,
            onClick = { vm.signOut() },
            modifier = Modifier.fillMaxWidth(),
            testTag = "pro_logout_btn",
        )
    }

    if (showPreview && pro != null) {
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text(HomigoStrings.tr(lang, "public_preview")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pro.fullName, style = MaterialTheme.typography.titleMedium)
                    Text("${pro.specialty} · ${pro.city} · ${pro.experienceYears} ${HomigoStrings.tr(lang, "years_short")}")
                    Text(if (pro.feePKR != null) "PKR ${pro.feePKR} (${HomigoStrings.tr(lang, "fee_on_visit")})" else HomigoStrings.tr(lang, "fee_on_visit"))
                    if (!pro.bio.isNullOrBlank()) Text(pro.bio!!, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showPreview = false }) { Text(HomigoStrings.tr(lang, "close")) } },
        )
    }

    if (showEditDialog && pro != null) {
        var name by remember { mutableStateOf(pro.fullName) }
        var fee by remember { mutableStateOf(pro.feePKR?.toString().orEmpty()) }
        var bio by remember { mutableStateOf(pro.bio.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(HomigoStrings.tr(lang, "edit_profile")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoTextField(value = name, onValueChange = { name = it }, label = HomigoStrings.tr(lang, "full_name"))
                    HomigoTextField(value = fee, onValueChange = { fee = it.filter { c -> c.isDigit() } }, label = HomigoStrings.tr(lang, "fee_pkr"), keyboardType = KeyboardType.Number)
                    HomigoTextField(value = bio, onValueChange = { bio = it.take(300) }, label = HomigoStrings.tr(lang, "bio"), singleLine = false, minLines = 2, maxLines = 4)
                }
            },
            confirmButton = {
                TextButton(enabled = name.trim().length >= 2, onClick = {
                    val updated = pro.copy(fullName = name.trim(), feePKR = fee.toIntOrNull(), bio = bio.trim().takeIf { it.isNotEmpty() }, searchName = name.trim().lowercase())
                    showEditDialog = false
                    vm.saveLiveProfile(updated)
                }) { Text(HomigoStrings.tr(lang, "save")) }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text(HomigoStrings.tr(lang, "cancel")) } },
        )
    }

    if (showFaq) {
        AlertDialog(
            onDismissRequest = { showFaq = false },
            title = { Text(HomigoStrings.tr(lang, "help_faq")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(HomigoStrings.tr(lang, "faq_q1"), fontWeight = FontWeight.Bold)
                    Text(HomigoStrings.tr(lang, "faq_a1"), style = MaterialTheme.typography.bodySmall)
                    Text(HomigoStrings.tr(lang, "faq_q2"), fontWeight = FontWeight.Bold)
                    Text(HomigoStrings.tr(lang, "faq_a2"), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showFaq = false }) { Text(HomigoStrings.tr(lang, "close")) } },
        )
    }
}

@Composable
fun ProNotificationsScreen(
    state: ProUiState,
    vm: ProViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    Column(modifier = modifier.fillMaxSize().background(HomigoColors.Bg).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back")) }
            Text(HomigoStrings.tr(lang, "notifications"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (state.unreadNotificationsCount > 0) {
                TextButton(onClick = { vm.markAllNotificationsRead() }) { Text(HomigoStrings.tr(lang, "mark_all_read")) }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (state.notifications.isEmpty()) {
            HomigoEmptyState(Icons.Outlined.NotificationsNone, HomigoStrings.tr(lang, "no_notifications"))
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.notifications, key = { it.id }) { notif ->
                    HomigoCard(backgroundColor = if (notif.read) HomigoColors.Surface else HomigoColors.TealTint) {
                        Text(notif.title.resolve(lang), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(notif.body.resolve(lang), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
                    }
                }
            }
        }
    }
}
