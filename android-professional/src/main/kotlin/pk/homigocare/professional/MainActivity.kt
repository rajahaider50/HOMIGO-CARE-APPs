package pk.homigocare.professional

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.design.HomigoTheme
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.ui.HomigoConsoleOverlay
import pk.homigocare.core.ui.HomigoFirebaseConfigBanner
import pk.homigocare.core.ui.HomigoGlassBottomNav
import pk.homigocare.core.ui.HomigoNavTab
import pk.homigocare.core.ui.HomigoOfflineBanner
import pk.homigocare.professional.ui.LockedFeatureScreen
import pk.homigocare.professional.ui.ProAppointmentsScreen
import pk.homigocare.professional.ui.ProAuthScreen
import pk.homigocare.professional.ui.ProAvailabilityScreen
import pk.homigocare.professional.ui.ProDashboardScreen
import pk.homigocare.professional.ui.ProNotificationsScreen
import pk.homigocare.professional.ui.ProProfileSettingsScreen
import pk.homigocare.professional.ui.ProRegistrationWizardScreen
import pk.homigocare.professional.ui.ProSplashScreen
import pk.homigocare.professional.ui.ProStatusScreen

class MainActivity : ComponentActivity() {
    private val vm: ProViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            HomigoTheme(language = state.language) {
                ProRoot(state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun ProRoot(
    state: ProUiState,
    vm: ProViewModel,
) {
    val lang = state.language
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessages()
        }
    }

    val pendingCount = state.appointments.count { it.status == AppointmentStatus.PENDING }
    val showBottomNav = state.activeRoute in setOf(
        ProDestination.STATUS,
        ProDestination.DASHBOARD,
        ProDestination.APPOINTMENTS,
        ProDestination.AVAILABILITY,
        ProDestination.PROFILE,
        ProDestination.LOCKED_APPOINTMENTS,
        ProDestination.LOCKED_AVAILABILITY,
    )

    val tabs = if (state.isApproved) {
        listOf(
            HomigoNavTab("dashboard", HomigoStrings.tr(lang, "nav_dashboard"), Icons.Outlined.Dashboard),
            HomigoNavTab("appointments", HomigoStrings.tr(lang, "nav_appointments"), Icons.Outlined.CalendarToday, badgeCount = pendingCount),
            HomigoNavTab("availability", HomigoStrings.tr(lang, "nav_availability"), Icons.Outlined.Schedule),
            HomigoNavTab("profile", HomigoStrings.tr(lang, "nav_profile"), Icons.Outlined.Person),
        )
    } else {
        listOf(
            HomigoNavTab("status", HomigoStrings.tr(lang, "nav_status"), Icons.Outlined.HourglassTop),
            HomigoNavTab("appointments", HomigoStrings.tr(lang, "nav_appointments"), Icons.Outlined.CalendarToday, locked = true),
            HomigoNavTab("availability", HomigoStrings.tr(lang, "nav_availability"), Icons.Outlined.Schedule, locked = true),
            HomigoNavTab("profile", HomigoStrings.tr(lang, "nav_profile"), Icons.Outlined.Person),
        )
    }

    val selectedTabId = when (state.activeRoute) {
        ProDestination.STATUS -> "status"
        ProDestination.APPOINTMENTS, ProDestination.LOCKED_APPOINTMENTS -> "appointments"
        ProDestination.AVAILABILITY, ProDestination.LOCKED_AVAILABILITY -> "availability"
        ProDestination.PROFILE -> "profile"
        else -> "dashboard"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = HomigoColors.Bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomNav) {
                    HomigoGlassBottomNav(
                        tabs = tabs,
                        selectedId = selectedTabId,
                        onSelect = { tab ->
                            when (tab.id) {
                                "status" -> vm.navigate(ProDestination.STATUS)
                                "dashboard" -> vm.navigate(ProDestination.DASHBOARD)
                                "appointments" -> vm.navigate(ProDestination.APPOINTMENTS)
                                "availability" -> vm.navigate(ProDestination.AVAILABILITY)
                                "profile" -> vm.navigate(ProDestination.PROFILE)
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
            ) {
                HomigoOfflineBanner(visible = !state.online, lang = lang)
                HomigoFirebaseConfigBanner(visible = !state.firebaseConfigured)

                when (state.activeRoute) {
                    ProDestination.SPLASH -> ProSplashScreen(lang)
                    ProDestination.AUTH -> ProAuthScreen(state, vm)
                    ProDestination.REGISTRATION_WIZARD -> ProRegistrationWizardScreen(
                        state = state,
                        vm = vm,
                        onBackToStatus = if (state.professional?.status?.value == "REJECTED") {
                            { vm.navigate(ProDestination.STATUS) }
                        } else {
                            null
                        },
                    )
                    ProDestination.STATUS -> ProStatusScreen(state, vm)
                    ProDestination.DASHBOARD -> ProDashboardScreen(state, vm)
                    ProDestination.APPOINTMENTS -> {
                        BackHandler { vm.navigate(ProDestination.DASHBOARD) }
                        ProAppointmentsScreen(state, vm)
                    }
                    ProDestination.AVAILABILITY -> {
                        BackHandler { vm.navigate(ProDestination.DASHBOARD) }
                        ProAvailabilityScreen(state, vm)
                    }
                    ProDestination.PROFILE -> {
                        BackHandler {
                            vm.navigate(if (state.isApproved) ProDestination.DASHBOARD else ProDestination.STATUS)
                        }
                        ProProfileSettingsScreen(state, vm)
                    }
                    ProDestination.LOCKED_APPOINTMENTS, ProDestination.LOCKED_AVAILABILITY -> {
                        BackHandler { vm.navigate(ProDestination.STATUS) }
                        LockedFeatureScreen(lang)
                    }
                    ProDestination.NOTIFICATIONS -> {
                        BackHandler {
                            vm.navigate(if (state.isApproved) ProDestination.DASHBOARD else ProDestination.STATUS)
                        }
                        ProNotificationsScreen(
                            state = state,
                            vm = vm,
                            onBack = {
                                vm.navigate(if (state.isApproved) ProDestination.DASHBOARD else ProDestination.STATUS)
                            },
                        )
                    }
                }
            }
        }

        HomigoConsoleOverlay(lang = lang)
    }
}
