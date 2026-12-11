package pk.homigocare.patient

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.design.HomigoTheme
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.ui.HomigoConsoleOverlay
import pk.homigocare.core.ui.HomigoFirebaseConfigBanner
import pk.homigocare.core.ui.HomigoGlassBottomNav
import pk.homigocare.core.ui.HomigoNavTab
import pk.homigocare.core.ui.HomigoOfflineBanner
import pk.homigocare.patient.ui.BookingWizardScreen
import pk.homigocare.patient.ui.ChatPreviewScreen
import pk.homigocare.patient.ui.ConsentScreen
import pk.homigocare.patient.ui.EmergencySheet
import pk.homigocare.patient.ui.OnboardingScreen
import pk.homigocare.patient.ui.PatientAppointmentsScreen
import pk.homigocare.patient.ui.PatientAuthScreen
import pk.homigocare.patient.ui.PatientHomeScreen
import pk.homigocare.patient.ui.PatientNotificationsScreen
import pk.homigocare.patient.ui.PatientProfileSettingsScreen
import pk.homigocare.patient.ui.PatientProfileSetupScreen
import pk.homigocare.patient.ui.ProfessionalDetailScreen
import pk.homigocare.patient.ui.ProfessionalsListScreen
import pk.homigocare.patient.ui.SplashScreen

class MainActivity : ComponentActivity() {
    private val vm: PatientViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            HomigoTheme(language = state.language) {
                PatientRoot(state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun PatientRoot(
    state: PatientUiState,
    vm: PatientViewModel,
) {
    val context = LocalContext.current
    val lang = state.language
    var showEmergency by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessages()
        }
    }

    val isMainTab = state.activeRoute in setOf(
        PatientDestination.HOME,
        PatientDestination.PROFESSIONALS,
        PatientDestination.APPOINTMENTS,
        PatientDestination.PROFILE,
    )

    val tabs = listOf(
        HomigoNavTab("home", HomigoStrings.tr(lang, "nav_home"), Icons.Outlined.Home),
        HomigoNavTab("pros", HomigoStrings.tr(lang, "nav_professionals"), Icons.Outlined.Groups),
        HomigoNavTab("appts", HomigoStrings.tr(lang, "nav_appointments"), Icons.Outlined.CalendarToday),
        HomigoNavTab("profile", HomigoStrings.tr(lang, "nav_profile"), Icons.Outlined.Person),
    )
    val selectedTabId = when (state.activeRoute) {
        PatientDestination.PROFESSIONALS -> "pros"
        PatientDestination.APPOINTMENTS -> "appts"
        PatientDestination.PROFILE -> "profile"
        else -> "home"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = HomigoColors.Bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isMainTab) {
                    HomigoGlassBottomNav(
                        tabs = tabs,
                        selectedId = selectedTabId,
                        onSelect = { tab ->
                            when (tab.id) {
                                "home" -> vm.navigate(PatientDestination.HOME)
                                "pros" -> vm.navigate(PatientDestination.PROFESSIONALS)
                                "appts" -> vm.navigate(PatientDestination.APPOINTMENTS)
                                "profile" -> vm.navigate(PatientDestination.PROFILE)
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
                    PatientDestination.SPLASH -> SplashScreen(lang)
                    PatientDestination.ONBOARDING -> OnboardingScreen(state, vm)
                    PatientDestination.AUTH -> PatientAuthScreen(state, vm)
                    PatientDestination.CONSENT -> ConsentScreen(state, vm)
                    PatientDestination.PROFILE_SETUP -> {
                        val hasExistingProfile = !state.patient?.fullName.isNullOrBlank()
                        if (hasExistingProfile) {
                            BackHandler { vm.navigate(PatientDestination.PROFILE) }
                        }
                        PatientProfileSetupScreen(state, vm)
                    }
                    PatientDestination.HOME -> PatientHomeScreen(
                        state = state,
                        vm = vm,
                        onOpenEmergency = { showEmergency = true },
                    )
                    PatientDestination.PROFESSIONALS -> {
                        BackHandler { vm.navigate(PatientDestination.HOME) }
                        ProfessionalsListScreen(state = state, vm = vm)
                    }
                    PatientDestination.APPOINTMENTS -> {
                        BackHandler { vm.navigate(PatientDestination.HOME) }
                        PatientAppointmentsScreen(state = state, vm = vm)
                    }
                    PatientDestination.PROFILE -> {
                        BackHandler { vm.navigate(PatientDestination.HOME) }
                        PatientProfileSettingsScreen(
                            state = state,
                            vm = vm,
                            onOpenEmergency = { showEmergency = true },
                        )
                    }
                    PatientDestination.PRO_DETAIL -> {
                        BackHandler { vm.navigate(PatientDestination.PROFESSIONALS) }
                        ProfessionalDetailScreen(
                            state = state,
                            vm = vm,
                            onBack = { vm.navigate(PatientDestination.PROFESSIONALS) },
                        )
                    }
                    PatientDestination.BOOKING_WIZARD -> {
                        BackHandler { vm.navigate(PatientDestination.PRO_DETAIL) }
                        BookingWizardScreen(
                            state = state,
                            vm = vm,
                            onBack = { vm.navigate(PatientDestination.PRO_DETAIL) },
                            onOpenEmergency = { showEmergency = true },
                            onBookingCreated = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            },
                        )
                    }
                    PatientDestination.NOTIFICATIONS -> {
                        BackHandler { vm.navigate(PatientDestination.HOME) }
                        PatientNotificationsScreen(
                            state = state,
                            vm = vm,
                            onBack = { vm.navigate(PatientDestination.HOME) },
                        )
                    }
                    PatientDestination.CHAT_PREVIEW -> {
                        BackHandler { vm.navigate(PatientDestination.PROFILE) }
                        ChatPreviewScreen(
                            state = state,
                            onBack = { vm.navigate(PatientDestination.PROFILE) },
                        )
                    }
                }
            }
        }

        HomigoConsoleOverlay(lang = lang)

        if (showEmergency) {
            EmergencySheet(state = state, onDismiss = { showEmergency = false })
        }
    }
}
