package pk.homigocare.patient.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.ui.HomigoCard
import pk.homigocare.core.ui.HomigoDemoRibbon
import pk.homigocare.core.ui.HomigoDisclaimerBanner
import pk.homigocare.core.ui.HomigoEmptyState
import pk.homigocare.core.ui.HomigoLanguageToggle
import pk.homigocare.core.ui.HomigoPrimaryButton
import pk.homigocare.core.ui.HomigoSecondaryButton
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.ui.PatientAvatarMedallion
import pk.homigocare.core.utils.NativeDeviceActions
import pk.homigocare.patient.PatientDestination
import pk.homigocare.patient.PatientUiState
import pk.homigocare.patient.PatientViewModel

@Composable
fun PatientNotificationsScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
            }
            Text(HomigoStrings.tr(lang, "notifications"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (state.unreadNotificationsCount > 0) {
                TextButton(onClick = { vm.markAllNotificationsRead() }) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(HomigoStrings.tr(lang, "mark_all_read"))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (state.notifications.isEmpty()) {
            HomigoEmptyState(Icons.Outlined.NotificationsNone, HomigoStrings.tr(lang, "no_notifications"))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.notifications, key = { it.id }) { notif ->
                    HomigoCard(
                        backgroundColor = if (notif.read) HomigoColors.Surface else HomigoColors.TealTint,
                    ) {
                        Text(notif.title.resolve(lang), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(notif.body.resolve(lang), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatPreviewScreen(
    state: PatientUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
            }
            Text(HomigoStrings.tr(lang, "nav_chat"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            HomigoDemoRibbon(lang)
        }

        HomigoDisclaimerBanner(text = HomigoStrings.tr(lang, "chat_demo_banner"))

        HomigoCard(backgroundColor = HomigoColors.TealTint) {
            Text("Dr. Ayesha Tariq", style = MaterialTheme.typography.titleSmall, color = HomigoColors.Primary)
            Spacer(Modifier.height(4.dp))
            Text("Assalam-o-Alaikum! Please share landmarks near your home for our scheduled home visit.", style = MaterialTheme.typography.bodyMedium)
        }
        HomigoCard {
            Text(state.patient?.fullName?.ifBlank { "You" } ?: "You", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text("Walaikum Assalam, gate #14 near Model Town Park.", style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.weight(1f))
        Surface(
            color = HomigoColors.Surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HomigoColors.Line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, tint = HomigoColors.Slate)
                Spacer(Modifier.width(10.dp))
                Text(HomigoStrings.tr(lang, "chat_input_disabled"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
            }
        }
    }
}

@Composable
fun PatientProfileSettingsScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    onOpenEmergency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val patient = state.patient
    var showFamilyDialog by remember { mutableStateOf(false) }
    var showAddMember by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(HomigoStrings.tr(lang, "nav_profile"), style = MaterialTheme.typography.headlineMedium)
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        HomigoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PatientAvatarMedallion(
                    avatarUrl = patient?.avatarUrl,
                    avatarStyle = patient?.avatarStyle,
                    size = 64.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(patient?.fullName?.ifBlank { "Patient" } ?: "Patient", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${patient?.city ?: "Lahore"} · ${patient?.phone?.ifBlank { patient.email.orEmpty() } ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                IconButton(onClick = { vm.navigate(PatientDestination.PROFILE_SETUP) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = HomigoStrings.tr(lang, "edit_profile"), tint = HomigoColors.Primary)
                }
            }
        }

        ProfileActionRow(
            icon = Icons.Outlined.FamilyRestroom,
            label = "${HomigoStrings.tr(lang, "family_members_title")} (${state.familyMembers.size})",
            onClick = { showFamilyDialog = true },
        )
        ProfileActionRow(
            icon = Icons.AutoMirrored.Outlined.Chat,
            label = HomigoStrings.tr(lang, "nav_chat"),
            onClick = { vm.navigate(PatientDestination.CHAT_PREVIEW) },
        )
        ProfileActionRow(
            icon = Icons.Outlined.Emergency,
            label = HomigoStrings.tr(lang, "emergency_banner_btn"),
            tint = HomigoColors.Error,
            onClick = onOpenEmergency,
        )
        ProfileActionRow(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            label = HomigoStrings.tr(lang, "help_faq"),
            onClick = { showFaq = true },
        )
        ProfileActionRow(
            icon = Icons.Outlined.Terminal,
            label = HomigoStrings.tr(lang, "open_console"),
            onClick = { HomigoConsole.openPanel() },
        )
        ProfileActionRow(
            icon = Icons.Outlined.DeleteOutline,
            label = HomigoStrings.tr(lang, "delete_account"),
            tint = HomigoColors.Error,
            onClick = { showDeleteConfirm = true },
        )

        HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))

        HomigoSecondaryButton(
            text = HomigoStrings.tr(lang, "logout"),
            icon = Icons.AutoMirrored.Outlined.Logout,
            tint = HomigoColors.Error,
            onClick = { vm.signOut() },
            modifier = Modifier.fillMaxWidth(),
            testTag = "patient_logout_btn",
        )
    }

    if (showFamilyDialog) {
        AlertDialog(
            onDismissRequest = { showFamilyDialog = false },
            title = { Text(HomigoStrings.tr(lang, "family_members_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.familyMembers.isEmpty()) {
                        Text(HomigoStrings.tr(lang, "no_family_members"), style = MaterialTheme.typography.bodySmall)
                    } else {
                        state.familyMembers.forEach { fm ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fm.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${fm.relation} · ${fm.age}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { vm.deleteFamilyMember(fm.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = HomigoColors.Error)
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showAddMember = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(HomigoStrings.tr(lang, "add_family_member"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFamilyDialog = false }) { Text(HomigoStrings.tr(lang, "close")) }
            },
        )
    }

    if (showAddMember) {
        var mName by remember { mutableStateOf("") }
        var mRel by remember { mutableStateOf("") }
        var mAge by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text(HomigoStrings.tr(lang, "add_family_member")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoTextField(value = mName, onValueChange = { mName = it }, label = HomigoStrings.tr(lang, "other_family_name"))
                    HomigoTextField(value = mRel, onValueChange = { mRel = it }, label = HomigoStrings.tr(lang, "relation_label"))
                    HomigoTextField(
                        value = mAge,
                        onValueChange = { mAge = it.filter { c -> c.isDigit() }.take(3) },
                        label = HomigoStrings.tr(lang, "age"),
                        keyboardType = KeyboardType.Number,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = mName.trim().length >= 2 && mRel.trim().isNotEmpty(),
                    onClick = {
                        vm.addFamilyMember(mName, mRel, mAge.toIntOrNull() ?: 1)
                        showAddMember = false
                    },
                ) {
                    Text(HomigoStrings.tr(lang, "save"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMember = false }) { Text(HomigoStrings.tr(lang, "cancel")) }
            },
        )
    }

    if (showFaq) {
        AlertDialog(
            onDismissRequest = { showFaq = false },
            title = { Text(HomigoStrings.tr(lang, "help_faq")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(HomigoStrings.tr(lang, "faq_q1"), fontWeight = FontWeight.Bold)
                    Text(HomigoStrings.tr(lang, "faq_a1"), style = MaterialTheme.typography.bodySmall)
                    Text(HomigoStrings.tr(lang, "faq_q2"), fontWeight = FontWeight.Bold)
                    Text(HomigoStrings.tr(lang, "faq_a2"), style = MaterialTheme.typography.bodySmall)
                    Text(HomigoStrings.tr(lang, "faq_q3"), fontWeight = FontWeight.Bold)
                    Text(HomigoStrings.tr(lang, "faq_a3"), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showFaq = false }) { Text(HomigoStrings.tr(lang, "close")) }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(HomigoStrings.tr(lang, "delete_account_title")) },
            text = { Text(HomigoStrings.tr(lang, "delete_account_body")) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.softDeleteAccount()
                }) {
                    Text(HomigoStrings.tr(lang, "delete_account"), color = HomigoColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(HomigoStrings.tr(lang, "cancel")) }
            },
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = HomigoColors.Primary,
    onClick: () -> Unit,
) {
    HomigoCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = null, tint = tint)
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, color = HomigoColors.Ink, modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencySheet(
    state: PatientUiState,
    onDismiss: () -> Unit,
) {
    val lang = state.language
    val context = LocalContext.current
    val emergencyNumber = state.settings.emergencyNumber
    val ec = state.patient?.emergencyContact

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Emergency, contentDescription = null, tint = HomigoColors.Error, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text(HomigoStrings.tr(lang, "emergency_title"), style = MaterialTheme.typography.titleLarge, color = HomigoColors.Error)
            }
            Text(HomigoStrings.tr(lang, "emergency_sheet_body"), style = MaterialTheme.typography.bodyMedium)
            HomigoPrimaryButton(
                text = HomigoStrings.tr(lang, "call_1122_cta"),
                icon = Icons.Outlined.Call,
                containerColor = HomigoColors.Error,
                onClick = { NativeDeviceActions.dialNumber(context, emergencyNumber) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "emergency_call_1122_btn",
            )
            if (ec != null && ec.phone.isNotBlank()) {
                HomigoSecondaryButton(
                    text = "${HomigoStrings.tr(lang, "call_emergency_contact")} · ${ec.name}",
                    icon = Icons.Outlined.Call,
                    onClick = { NativeDeviceActions.dialNumber(context, ec.phone) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
