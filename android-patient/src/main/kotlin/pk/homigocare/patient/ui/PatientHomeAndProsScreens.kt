package pk.homigocare.patient.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import pk.homigocare.core.R as CoreR
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.HomigoConstants
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.models.ProfessionType
import pk.homigocare.core.models.Professional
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
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.ui.PatientAvatarMedallion
import pk.homigocare.core.utils.NativeDeviceActions
import pk.homigocare.core.utils.SlotUtils
import pk.homigocare.patient.PatientDestination
import pk.homigocare.patient.PatientSortOption
import pk.homigocare.patient.PatientUiState
import pk.homigocare.patient.PatientViewModel

@Composable
fun PatientHomeScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    onOpenEmergency: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    var showComingSoonModal by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoBrandLogo(size = 34.dp)
                    HomigoDemoRibbon(lang)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
                    IconButton(
                        onClick = { vm.navigate(PatientDestination.NOTIFICATIONS) },
                        modifier = Modifier.testTag("home_notifications_btn"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (state.unreadNotificationsCount > 0) {
                                    Badge(containerColor = HomigoColors.Accent) {
                                        Text("${state.unreadNotificationsCount}")
                                    }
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
                Text(
                    text = "${HomigoStrings.tr(lang, "greeting")}, ${state.patient?.fullName?.ifBlank { "Friend" } ?: "Friend"}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = HomigoStrings.tr(lang, "home_banner_sub"),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.navigate(PatientDestination.PROFESSIONALS) }
                        .testTag("home_search_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = HomigoColors.Primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = HomigoStrings.tr(lang, "home_search_hint"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HomigoColors.Slate,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(CoreR.drawable.home_promo_banner),
                        contentDescription = HomigoStrings.tr(lang, "home_banner_title"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        Column {
                            Text(
                                text = HomigoStrings.tr(lang, "home_banner_title"),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = HomigoStrings.tr(lang, "tagline"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(HomigoStrings.tr(lang, "home_specialties"), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = {
                        vm.resetFilters()
                        vm.navigate(PatientDestination.PROFESSIONALS)
                    }) {
                        Text(HomigoStrings.tr(lang, "home_see_all"))
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    ProfessionType.entries.forEach { type ->
                        HomigoFilterChip(
                            label = type.label(lang),
                            selected = false,
                            onClick = {
                                vm.resetFilters()
                                vm.updateFilters(professionType = type)
                                vm.navigate(PatientDestination.PROFESSIONALS)
                            },
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HomigoColors.ErrorTint,
                border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenEmergency)
                    .testTag("home_emergency_btn"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(Icons.Outlined.Emergency, contentDescription = null, tint = HomigoColors.Error)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = HomigoStrings.tr(lang, "emergency_banner_btn"),
                        style = MaterialTheme.typography.titleSmall,
                        color = HomigoColors.Error,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (state.professionals.isNotEmpty()) {
            item {
                Text(HomigoStrings.tr(lang, "top_rated"), style = MaterialTheme.typography.titleMedium)
            }
            items(state.professionals.sortedByDescending { it.avgRating }.take(4), key = { it.id }) { pro ->
                ProfessionalCard(
                    pro = pro,
                    isOnline = state.onlineProUids.contains(pro.id),
                    lang = lang,
                    onClick = { vm.openProfessionalDetail(pro.id) },
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(HomigoStrings.tr(lang, "coming_soon_section"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ComingSoonTile(Icons.Outlined.Biotech, HomigoStrings.tr(lang, "coming_lab"), lang, Modifier.weight(1f)) {
                        showComingSoonModal = true
                    }
                    ComingSoonTile(Icons.Outlined.Medication, HomigoStrings.tr(lang, "coming_pharmacy"), lang, Modifier.weight(1f)) {
                        showComingSoonModal = true
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ComingSoonTile(Icons.Outlined.MedicalServices, HomigoStrings.tr(lang, "coming_equipment"), lang, Modifier.weight(1f)) {
                        showComingSoonModal = true
                    }
                    ComingSoonTile(Icons.Outlined.LocalHospital, HomigoStrings.tr(lang, "coming_hospital"), lang, Modifier.weight(1f)) {
                        showComingSoonModal = true
                    }
                }
            }
        }

        item {
            HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))
        }
    }

    if (showComingSoonModal) {
        AlertDialog(
            onDismissRequest = { showComingSoonModal = false },
            title = { Text(HomigoStrings.tr(lang, "coming_soon_modal_title")) },
            text = { Text(HomigoStrings.tr(lang, "coming_soon_modal_body")) },
            confirmButton = {
                TextButton(onClick = { showComingSoonModal = false }) {
                    Text(HomigoStrings.tr(lang, "close"))
                }
            },
        )
    }
}

@Composable
private fun ComingSoonTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    lang: LanguageCode,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    HomigoCard(modifier = modifier, onClick = onClick) {
        Icon(icon, contentDescription = title, tint = HomigoColors.Primary)
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(
            text = HomigoStrings.tr(lang, "coming_soon"),
            style = MaterialTheme.typography.labelSmall,
            color = HomigoColors.Accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfessionalsListScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    var showFilterSheet by remember { mutableStateOf(false) }
    val filtered = remember(
        state.professionals,
        state.searchQuery,
        state.filterCity,
        state.filterProfessionType,
        state.filterSpecialty,
        state.filterMinRating,
        state.filterAvailableThisWeek,
        state.sortBy,
    ) {
        vm.filteredProfessionals()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HomigoTextField(
                value = state.searchQuery,
                onValueChange = { vm.updateFilters(search = it) },
                label = HomigoStrings.tr(lang, "search"),
                placeholder = HomigoStrings.tr(lang, "home_search_hint"),
                leadingIcon = Icons.Outlined.Search,
                modifier = Modifier.weight(1f),
                testTag = "pro_search_input",
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HomigoColors.TealTint,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showFilterSheet = true }
                    .testTag("pro_filters_btn"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.FilterList, contentDescription = HomigoStrings.tr(lang, "filters"), tint = HomigoColors.Primary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            HomigoFilterChip(
                label = HomigoStrings.tr(lang, "all_cities"),
                selected = state.filterCity == null && state.filterProfessionType == null,
                onClick = { vm.resetFilters() },
            )
            HomigoConstants.cities.forEach { city ->
                HomigoFilterChip(
                    label = city,
                    selected = state.filterCity == city,
                    onClick = {
                        vm.updateFilters(city = if (state.filterCity == city) null else city)
                    },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            HomigoEmptyState(
                icon = Icons.Outlined.Healing,
                title = HomigoStrings.tr(lang, "no_pros"),
                subtitle = HomigoStrings.tr(lang, "no_pros_sub"),
                actionLabel = HomigoStrings.tr(lang, "reset_filters"),
                onAction = { vm.resetFilters() },
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { pro ->
                    ProfessionalCard(
                        pro = pro,
                        isOnline = state.onlineProUids.contains(pro.id),
                        lang = lang,
                        onClick = { vm.openProfessionalDetail(pro.id) },
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(HomigoStrings.tr(lang, "filters"), style = MaterialTheme.typography.titleLarge)
                Text(HomigoStrings.tr(lang, "profession_type"), style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    ProfessionType.entries.forEach { pt ->
                        HomigoFilterChip(
                            label = pt.label(lang),
                            selected = state.filterProfessionType == pt,
                            onClick = {
                                vm.updateFilters(professionType = if (state.filterProfessionType == pt) null else pt)
                            },
                        )
                    }
                }
                Text(HomigoStrings.tr(lang, "min_rating"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoFilterChip(HomigoStrings.tr(lang, "rating_any"), state.filterMinRating == 0.0, { vm.updateFilters(minRating = 0.0) })
                    HomigoFilterChip(HomigoStrings.tr(lang, "rating_3_plus"), state.filterMinRating == 3.0, { vm.updateFilters(minRating = 3.0) })
                    HomigoFilterChip(HomigoStrings.tr(lang, "rating_4_plus"), state.filterMinRating == 4.0, { vm.updateFilters(minRating = 4.0) })
                }
                Text(HomigoStrings.tr(lang, "sort_by"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomigoFilterChip(HomigoStrings.tr(lang, "sort_rating"), state.sortBy == PatientSortOption.RATING, { vm.updateFilters(sortBy = PatientSortOption.RATING) })
                    HomigoFilterChip(HomigoStrings.tr(lang, "sort_experience"), state.sortBy == PatientSortOption.EXPERIENCE, { vm.updateFilters(sortBy = PatientSortOption.EXPERIENCE) })
                    HomigoFilterChip(HomigoStrings.tr(lang, "sort_name"), state.sortBy == PatientSortOption.NAME, { vm.updateFilters(sortBy = PatientSortOption.NAME) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    HomigoSecondaryButton(
                        text = HomigoStrings.tr(lang, "reset_filters"),
                        onClick = { vm.resetFilters(); showFilterSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                    HomigoPrimaryButton(
                        text = HomigoStrings.tr(lang, "apply_filters"),
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun ProfessionalCard(
    pro: Professional,
    isOnline: Boolean,
    lang: LanguageCode,
    onClick: () -> Unit,
) {
    val nowKarachi = remember { SlotUtils.karachiNow() }
    val freeToday = remember(pro.id, pro.availability) {
        SlotUtils.availableSlotsForDate(
            schedule = pro.availability,
            dateYmd = nowKarachi.ymd,
            weekdayIso = nowKarachi.weekdayIso,
        )
    }

    HomigoCard(onClick = onClick, modifier = Modifier.testTag("pro_card_${pro.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box {
                if (pro.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = pro.photoUrl,
                        contentDescription = pro.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(HomigoColors.TealTint),
                    )
                } else {
                    PatientAvatarMedallion(size = 62.dp)
                }
                if (isOnline) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(HomigoColors.Success),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = pro.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(Icons.Outlined.Verified, contentDescription = HomigoStrings.tr(lang, "verified"), tint = HomigoColors.Aqua, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "${pro.specialty} · ${pro.experienceYears} ${HomigoStrings.tr(lang, "years_short")}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = HomigoColors.Slate, modifier = Modifier.size(14.dp))
                        Text(pro.city, style = MaterialTheme.typography.labelSmall, color = HomigoColors.Slate)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Star, contentDescription = null, tint = HomigoColors.Star, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (pro.totalRatings > 0) "${pro.avgRating} (${pro.totalRatings})" else "New",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Surface(color = HomigoColors.TealTint, shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = if (pro.feePKR != null && pro.feePKR!! > 0) {
                        "${HomigoStrings.tr(lang, "pkr")} ${pro.feePKR} · ${HomigoStrings.tr(lang, "fee_on_visit")}"
                    } else {
                        HomigoStrings.tr(lang, "fee_on_visit")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = HomigoColors.Primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (freeToday.isNotEmpty() && pro.acceptingBookings) {
                Surface(color = HomigoColors.SuccessTint, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = HomigoStrings.tr(lang, "available_today"),
                        style = MaterialTheme.typography.labelSmall,
                        color = HomigoColors.Success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ProfessionalDetailScreen(
    state: PatientUiState,
    vm: PatientViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val context = LocalContext.current
    val pro = state.selectedProfessional
    var showVerifiedModal by remember { mutableStateOf(false) }

    if (pro == null) {
        Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
            }
            HomigoEmptyState(
                icon = Icons.Outlined.Healing,
                title = HomigoStrings.tr(lang, "pro_unavailable_title"),
                subtitle = HomigoStrings.tr(lang, "pro_unavailable_body"),
                actionLabel = HomigoStrings.tr(lang, "back"),
                onAction = onBack,
            )
        }
        return
    }

    val nowKarachi = remember { SlotUtils.karachiNow() }
    val lockedToday = state.lockedSlotsByProDate[nowKarachi.ymd].orEmpty()
    val todaySlots = remember(pro.id, pro.availability, lockedToday) {
        SlotUtils.availableSlotsForDate(
            schedule = pro.availability,
            dateYmd = nowKarachi.ymd,
            weekdayIso = nowKarachi.weekdayIso,
            lockedSlotTimes = lockedToday,
        )
    }
    val hasActiveBookingWithPro = remember(state.appointments, pro.id) {
        state.appointments.any { it.professionalId == pro.id && (it.status.value == "PENDING" || it.status.value == "CONFIRMED") }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("pro_detail_back")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
            }
            Text(pro.fullName, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = {
                NativeDeviceActions.shareText(
                    context = context,
                    subject = pro.fullName,
                    text = "${pro.fullName} (${pro.specialty}) in ${pro.city} on HOMIGO CARE",
                )
            }) {
                Icon(Icons.Outlined.Share, contentDescription = HomigoStrings.tr(lang, "share_pro"), tint = HomigoColors.Primary)
            }
        }

        HomigoCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (pro.photoUrl.isNotBlank()) {
                    AsyncImage(
                        model = pro.photoUrl,
                        contentDescription = pro.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)),
                    )
                } else {
                    PatientAvatarMedallion(size = 76.dp)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                    Text(pro.fullName, style = MaterialTheme.typography.titleLarge)
                    Text("${pro.specialty} · ${pro.city}", style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)
                    HomigoFilterChip(
                        label = HomigoStrings.tr(lang, "verified"),
                        selected = true,
                        leadingIcon = Icons.Outlined.Verified,
                        onClick = { showVerifiedModal = true },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatChip("${pro.experienceYears} ${HomigoStrings.tr(lang, "years_short")}", HomigoStrings.tr(lang, "experience"), Modifier.weight(1f))
                StatChip(
                    if (pro.totalRatings > 0) "★ ${pro.avgRating} (${pro.totalRatings})" else "New",
                    HomigoStrings.tr(lang, "stat_rating"),
                    Modifier.weight(1f),
                )
                StatChip(
                    if (pro.feePKR != null && pro.feePKR!! > 0) "PKR ${pro.feePKR}" else HomigoStrings.tr(lang, "fee_on_visit"),
                    HomigoStrings.tr(lang, "fee_on_visit"),
                    Modifier.weight(1f),
                )
            }
        }

        if (!pro.bio.isNullOrBlank()) {
            HomigoCard {
                Text(HomigoStrings.tr(lang, "about"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(pro.bio!!, style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)
            }
        }

        HomigoCard {
            Text(HomigoStrings.tr(lang, "available_slots_today"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (!pro.acceptingBookings) {
                Text(HomigoStrings.tr(lang, "pro_not_accepting"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Warning)
            } else if (todaySlots.isEmpty()) {
                Text(HomigoStrings.tr(lang, "no_slots_today"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    todaySlots.take(8).forEach { slot ->
                        HomigoFilterChip(
                            label = slot,
                            selected = false,
                            onClick = { vm.openBookingWizard(pro.id, nowKarachi.ymd, slot) },
                        )
                    }
                }
            }
        }

        if (hasActiveBookingWithPro && pro.phone.isNotBlank()) {
            HomigoSecondaryButton(
                text = "${HomigoStrings.tr(lang, "call_pro")} · ${pro.phone}",
                icon = Icons.Outlined.Call,
                onClick = { NativeDeviceActions.dialNumber(context, pro.phone) },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(HomigoStrings.tr(lang, "phone_hidden_note"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
        }

        HomigoPrimaryButton(
            text = HomigoStrings.tr(lang, "book"),
            enabled = pro.acceptingBookings,
            onClick = { vm.openBookingWizard(pro.id) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "pro_detail_book_btn",
        )

        HomigoCard {
            Text(HomigoStrings.tr(lang, "reviews"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (state.reviewsForSelectedPro.isEmpty()) {
                Text(HomigoStrings.tr(lang, "no_reviews"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
            } else {
                state.reviewsForSelectedPro.forEach { rev ->
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(rev.patientName, style = MaterialTheme.typography.titleSmall)
                            Text("★ ${rev.stars}", style = MaterialTheme.typography.labelMedium, color = HomigoColors.Star)
                        }
                        if (rev.comment.isNotBlank()) {
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = HomigoColors.Slate)
                        }
                    }
                }
            }
        }
    }

    if (showVerifiedModal) {
        AlertDialog(
            onDismissRequest = { showVerifiedModal = false },
            title = { Text(HomigoStrings.tr(lang, "verified_modal_title")) },
            text = { Text(HomigoStrings.tr(lang, "verified_info")) },
            confirmButton = {
                TextButton(onClick = { showVerifiedModal = false }) { Text(HomigoStrings.tr(lang, "close")) }
            },
        )
    }
}

@Composable
private fun StatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(color = HomigoColors.TealTint, shape = RoundedCornerShape(12.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = HomigoColors.Primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.labelSmall, color = HomigoColors.Slate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
