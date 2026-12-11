package pk.homigocare.patient.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.homigocare.core.R as CoreR
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.Gender
import pk.homigocare.core.models.HomigoConstants
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.ui.AvatarPreset
import pk.homigocare.core.ui.HomigoBrandLogo
import pk.homigocare.core.ui.HomigoCard
import pk.homigocare.core.ui.HomigoDemoRibbon
import pk.homigocare.core.ui.HomigoDisclaimerBanner
import pk.homigocare.core.ui.HomigoFilterChip
import pk.homigocare.core.ui.HomigoLanguageToggle
import pk.homigocare.core.ui.HomigoOtpField
import pk.homigocare.core.ui.HomigoPhoneField
import pk.homigocare.core.ui.HomigoPrimaryButton
import pk.homigocare.core.ui.HomigoSecondaryButton
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.ui.PatientAvatarMedallion
import pk.homigocare.patient.PatientUiState
import pk.homigocare.patient.PatientViewModel

@Composable
fun SplashScreen(lang: LanguageCode) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HomigoBrandLogo(size = 96.dp, stacked = true)
            Spacer(Modifier.height(14.dp))
            Text(
                text = HomigoStrings.tr(lang, "tagline"),
                style = MaterialTheme.typography.bodyMedium,
                color = HomigoColors.Slate,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            CircularProgressIndicator(color = HomigoColors.Primary)
        }
    }
}

@Composable
fun OnboardingScreen(
    state: PatientUiState,
    vm: PatientViewModel,
) {
    val lang = state.language
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { 3 })
    val slides = listOf(
        Triple(CoreR.drawable.onboarding_1, "onboarding_1_title", "onboarding_1_body"),
        Triple(CoreR.drawable.onboarding_2, "onboarding_2_title", "onboarding_2_body"),
        Triple(CoreR.drawable.onboarding_3, "onboarding_3_title", "onboarding_3_body"),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            HomigoBrandLogo(size = 34.dp, stacked = false)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
                TextButton(
                    onClick = { vm.completeOnboarding() },
                    modifier = Modifier.testTag("onboarding_skip_btn"),
                ) {
                    Text(HomigoStrings.tr(lang, "onboarding_skip"), color = HomigoColors.Primary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            val (imgRes, titleKey, bodyKey) = slides[page]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                ) {
                    Image(
                        painter = painterResource(id = imgRes),
                        contentDescription = HomigoStrings.tr(lang, titleKey),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = HomigoStrings.tr(lang, titleKey),
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = HomigoStrings.tr(lang, bodyKey),
                    style = MaterialTheme.typography.bodyLarge,
                    color = HomigoColors.Slate,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            repeat(3) { i ->
                val active = pagerState.currentPage == i
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (active) 24.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) HomigoColors.Primary else HomigoColors.Line),
                )
            }
        }

        HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))
        Spacer(Modifier.height(12.dp))

        HomigoPrimaryButton(
            text = if (pagerState.currentPage < 2) {
                HomigoStrings.tr(lang, "next")
            } else {
                HomigoStrings.tr(lang, "onboarding_get_started")
            },
            onClick = {
                if (pagerState.currentPage < 2) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    vm.completeOnboarding()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "onboarding_next_btn",
        )
    }
}

@Composable
fun PatientAuthScreen(
    state: PatientUiState,
    vm: PatientViewModel,
) {
    val lang = state.language
    val context = LocalContext.current
    var authTab by remember { mutableIntStateOf(0) } // 0 WhatsApp, 1 Email, 2 SMS Coming Soon
    var phone by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var cooldownSec by remember { mutableIntStateOf(0) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }

    LaunchedEffect(state.otpPhoneSubmitted) {
        if (state.otpPhoneSubmitted != null) {
            cooldownSec = 30
            while (cooldownSec > 0) {
                delay(1000L)
                cooldownSec--
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomigoBrandLogo(size = 38.dp, stacked = false)
                HomigoDemoRibbon(lang)
            }
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(HomigoStrings.tr(lang, "greeting"), style = MaterialTheme.typography.headlineMedium)
            Text(HomigoStrings.tr(lang, "tagline"), style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                color = HomigoColors.ErrorTint,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = HomigoColors.Error,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        if (!state.toastMessage.isNullOrBlank()) {
            Surface(
                color = HomigoColors.SuccessTint,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = state.toastMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = HomigoColors.Success,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HomigoFilterChip(
                label = HomigoStrings.tr(lang, "auth_tab_whatsapp"),
                selected = authTab == 0,
                onClick = { authTab = 0; vm.clearMessages() },
                modifier = Modifier.weight(1f),
                testTag = "auth_tab_whatsapp",
            )
            HomigoFilterChip(
                label = HomigoStrings.tr(lang, "auth_tab_email"),
                selected = authTab == 1,
                onClick = { authTab = 1; vm.clearMessages() },
                modifier = Modifier.weight(1f),
                testTag = "auth_tab_email",
            )
            HomigoFilterChip(
                label = HomigoStrings.tr(lang, "auth_tab_sms"),
                selected = authTab == 2,
                onClick = { authTab = 2; vm.clearMessages() },
                modifier = Modifier.weight(1f),
                testTag = "auth_tab_sms",
            )
        }

        when (authTab) {
            0 -> {
                HomigoCard {
                    if (state.otpPhoneSubmitted == null) {
                        Text(HomigoStrings.tr(lang, "phone_label"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = HomigoStrings.tr(lang, "patient_demo_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = HomigoColors.Primary,
                        )
                        Spacer(Modifier.height(10.dp))
                        HomigoPhoneField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = HomigoStrings.tr(lang, "phone_label"),
                            hint = HomigoStrings.tr(lang, "phone_hint"),
                        )
                        Spacer(Modifier.height(8.dp))
                        HomigoFilterChip(
                            label = "0300-1234567 (Demo)",
                            selected = phone == "0300-1234567",
                            onClick = { phone = "0300-1234567" },
                            testTag = "demo_patient_phone_chip",
                        )
                        Spacer(Modifier.height(14.dp))
                        HomigoPrimaryButton(
                            text = HomigoStrings.tr(lang, "send_otp"),
                            loading = state.authLoading,
                            onClick = { vm.sendOtp(phone) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "send_otp_btn",
                        )
                    } else {
                        Text(HomigoStrings.tr(lang, "otp_title"), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${HomigoStrings.tr(lang, "otp_subtitle")} ${state.otpPhoneSubmitted}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (!state.otpDemoHint.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            HomigoFilterChip(
                                label = HomigoStrings.tr(lang, "demo_quick_fill"),
                                selected = otpCode == "123456",
                                onClick = { otpCode = "123456" },
                                testTag = "demo_otp_fill_chip",
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HomigoOtpField(value = otpCode, onValueChange = { otpCode = it })
                        Spacer(Modifier.height(12.dp))
                        HomigoPrimaryButton(
                            text = HomigoStrings.tr(lang, "verify"),
                            loading = state.authLoading,
                            enabled = otpCode.length == 6,
                            onClick = { vm.verifyOtp(otpCode) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "verify_otp_btn",
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(
                                enabled = cooldownSec == 0 && !state.authLoading,
                                onClick = { vm.sendOtp(state.otpPhoneSubmitted) },
                            ) {
                                Text(
                                    if (cooldownSec > 0) "${HomigoStrings.tr(lang, "resend_in")} ${cooldownSec}s"
                                    else HomigoStrings.tr(lang, "resend_otp"),
                                )
                            }
                            TextButton(onClick = { vm.resetOtpPhone() }) {
                                Text(HomigoStrings.tr(lang, "change_number"))
                            }
                        }
                    }
                }
            }

            1 -> {
                HomigoCard {
                    if (isSignUp) {
                        HomigoTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = HomigoStrings.tr(lang, "full_name"),
                            leadingIcon = Icons.Outlined.Person,
                            testTag = "email_fullname_input",
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    HomigoTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = HomigoStrings.tr(lang, "email_label"),
                        placeholder = HomigoStrings.tr(lang, "email_hint"),
                        leadingIcon = Icons.Outlined.Email,
                        keyboardType = KeyboardType.Email,
                        testTag = "email_input",
                    )
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = HomigoStrings.tr(lang, "password_label"),
                        placeholder = HomigoStrings.tr(lang, "password_hint"),
                        leadingIcon = Icons.Outlined.Lock,
                        imeAction = ImeAction.Done,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle password visibility",
                                )
                            }
                        },
                        testTag = "password_input",
                    )
                    if (!isSignUp) {
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(
                                enabled = email.contains("@"),
                                onClick = { vm.sendPasswordReset(email) },
                            ) {
                                Text(HomigoStrings.tr(lang, "forgot_password"))
                            }
                        }
                    } else {
                        Spacer(Modifier.height(12.dp))
                    }
                    HomigoPrimaryButton(
                        text = HomigoStrings.tr(lang, if (isSignUp) "sign_up_email" else "sign_in_email"),
                        loading = state.authLoading,
                        enabled = email.contains("@") && password.length >= 6,
                        onClick = { vm.signInWithEmail(email, password, isSignUp, fullName) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "email_submit_btn",
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = { isSignUp = !isSignUp },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(HomigoStrings.tr(lang, if (isSignUp) "switch_to_signin" else "switch_to_signup"))
                    }
                }
            }

            else -> {
                HomigoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, tint = HomigoColors.Accent)
                        Spacer(Modifier.width(10.dp))
                        Text(HomigoStrings.tr(lang, "sms_coming_soon_title"), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = HomigoStrings.tr(lang, "sms_coming_soon_body"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HomigoColors.Slate,
                    )
                    Spacer(Modifier.height(12.dp))
                    HomigoSecondaryButton(
                        text = HomigoStrings.tr(lang, "auth_tab_whatsapp"),
                        onClick = { authTab = 0 },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = HomigoColors.Line)
            Text(
                text = " ${HomigoStrings.tr(lang, "or_divider")} ",
                style = MaterialTheme.typography.labelMedium,
                color = HomigoColors.Slate,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = HomigoColors.Line)
        }

        HomigoSecondaryButton(
            text = HomigoStrings.tr(lang, "continue_with_google"),
            icon = Icons.Outlined.AccountCircle,
            enabled = !state.authLoading,
            onClick = { vm.signInWithGoogle(context) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "google_signin_btn",
        )

        HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))
    }
}

@Composable
fun ConsentScreen(
    state: PatientUiState,
    vm: PatientViewModel,
) {
    val lang = state.language
    var acceptTerms by remember { mutableStateOf(false) }
    var acceptPrivacy by remember { mutableStateOf(false) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            HomigoBrandLogo(size = 36.dp)
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        Text(HomigoStrings.tr(lang, "consent_title"), style = MaterialTheme.typography.headlineMedium)
        Text(HomigoStrings.tr(lang, "consent_subtitle"), style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)

        HomigoCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { acceptTerms = !acceptTerms }
                    .testTag("consent_terms_checkbox"),
            ) {
                Checkbox(
                    checked = acceptTerms,
                    onCheckedChange = { acceptTerms = it },
                    colors = CheckboxDefaults.colors(checkedColor = HomigoColors.Primary),
                )
                Text(
                    text = HomigoStrings.tr(lang, "consent_terms_label"),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { acceptPrivacy = !acceptPrivacy }
                    .testTag("consent_privacy_checkbox"),
            ) {
                Checkbox(
                    checked = acceptPrivacy,
                    onCheckedChange = { acceptPrivacy = it },
                    colors = CheckboxDefaults.colors(checkedColor = HomigoColors.Primary),
                )
                Text(
                    text = HomigoStrings.tr(lang, "consent_privacy_label"),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { showNoticeDialog = true }) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(HomigoStrings.tr(lang, "consent_read_full"))
            }
        }

        if (!acceptTerms || !acceptPrivacy) {
            Text(
                text = HomigoStrings.tr(lang, "consent_required"),
                style = MaterialTheme.typography.bodySmall,
                color = HomigoColors.Slate,
            )
        }

        HomigoPrimaryButton(
            text = HomigoStrings.tr(lang, "consent_continue"),
            enabled = acceptTerms && acceptPrivacy,
            loading = state.actionLoading,
            onClick = { vm.saveConsents() },
            modifier = Modifier.fillMaxWidth(),
            testTag = "consent_continue_btn",
        )
    }

    if (showNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showNoticeDialog = false },
            title = { Text(HomigoStrings.tr(lang, "consent_title")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(HomigoStrings.tr(lang, "consent_terms_body"), style = MaterialTheme.typography.bodySmall)
                    Text(HomigoStrings.tr(lang, "consent_privacy_body"), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showNoticeDialog = false }) {
                    Text(HomigoStrings.tr(lang, "close"))
                }
            },
        )
    }
}

@Composable
fun PatientProfileSetupScreen(
    state: PatientUiState,
    vm: PatientViewModel,
) {
    val lang = state.language
    val existing = state.patient
    var fullName by remember(existing?.id) { mutableStateOf(existing?.fullName.orEmpty()) }
    var ageStr by remember(existing?.id) { mutableStateOf(if ((existing?.age ?: 0) > 0) existing?.age.toString() else "") }
    var gender by remember(existing?.id) { mutableStateOf(existing?.gender ?: Gender.MALE) }
    var city by remember(existing?.id) { mutableStateOf(existing?.city ?: "Lahore") }
    var medicalNotes by remember(existing?.id) { mutableStateOf(existing?.medicalNotes.orEmpty()) }
    var emergencyName by remember(existing?.id) { mutableStateOf(existing?.emergencyContact?.name.orEmpty()) }
    var emergencyPhone by remember(existing?.id) { mutableStateOf(existing?.emergencyContact?.phone.orEmpty()) }
    var avatarStyle by remember(existing?.id) { mutableStateOf(existing?.avatarStyle ?: AvatarPreset.TEAL_HEART.id) }
    var avatarUrl by remember(existing?.id) { mutableStateOf(existing?.avatarUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.uploadAvatar(uri) { url -> avatarUrl = url }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(HomigoStrings.tr(lang, "patient_profile_setup_title"), style = MaterialTheme.typography.headlineMedium)
        Text(HomigoStrings.tr(lang, "patient_profile_setup_sub"), style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)

        HomigoCard {
            Text(HomigoStrings.tr(lang, "avatar_choose_label"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AvatarPreset.entries.forEach { preset ->
                    PatientAvatarMedallion(
                        avatarUrl = if (avatarUrl != null && avatarStyle == preset.id) avatarUrl else null,
                        avatarStyle = preset.id,
                        size = 48.dp,
                        selected = avatarStyle == preset.id && avatarUrl == null,
                        onClick = {
                            avatarStyle = preset.id
                            avatarUrl = null
                        },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            HomigoSecondaryButton(
                text = HomigoStrings.tr(lang, "choose_gallery"),
                icon = Icons.Outlined.PhotoLibrary,
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                testTag = "patient_avatar_upload_btn",
            )
        }

        HomigoCard {
            HomigoTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = HomigoStrings.tr(lang, "full_name"),
                leadingIcon = Icons.Outlined.Person,
                testTag = "patient_name_input",
            )
            Spacer(Modifier.height(10.dp))
            HomigoTextField(
                value = ageStr,
                onValueChange = { raw -> ageStr = raw.filter { it.isDigit() }.take(3) },
                label = HomigoStrings.tr(lang, "age"),
                keyboardType = KeyboardType.Number,
                testTag = "patient_age_input",
            )
            Spacer(Modifier.height(12.dp))
            Text(HomigoStrings.tr(lang, "gender"), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomigoFilterChip(HomigoStrings.tr(lang, "gender_male"), gender == Gender.MALE, { gender = Gender.MALE })
                HomigoFilterChip(HomigoStrings.tr(lang, "gender_female"), gender == Gender.FEMALE, { gender = Gender.FEMALE })
                HomigoFilterChip(HomigoStrings.tr(lang, "gender_other"), gender == Gender.OTHER, { gender = Gender.OTHER })
            }
            Spacer(Modifier.height(12.dp))
            Text(HomigoStrings.tr(lang, "city"), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomigoConstants.cities.forEach { c ->
                    HomigoFilterChip(c, city == c, { city = c })
                }
            }
            Spacer(Modifier.height(12.dp))
            HomigoTextField(
                value = medicalNotes,
                onValueChange = { medicalNotes = it },
                label = HomigoStrings.tr(lang, "optional_medical_notes"),
                leadingIcon = Icons.Outlined.MedicalInformation,
                singleLine = false,
                minLines = 2,
                maxLines = 4,
            )
            Spacer(Modifier.height(12.dp))
            Text(HomigoStrings.tr(lang, "emergency_contact_section"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            HomigoTextField(
                value = emergencyName,
                onValueChange = { emergencyName = it },
                label = HomigoStrings.tr(lang, "emergency_contact_name"),
            )
            Spacer(Modifier.height(8.dp))
            HomigoPhoneField(
                value = emergencyPhone,
                onValueChange = { emergencyPhone = it },
                label = HomigoStrings.tr(lang, "emergency_contact_phone"),
                hint = HomigoStrings.tr(lang, "phone_hint"),
            )
        }

        if (!validationError.isNullOrBlank()) {
            Text(validationError!!, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall)
        }

        HomigoPrimaryButton(
            text = HomigoStrings.tr(lang, "patient_save_profile"),
            loading = state.actionLoading,
            onClick = {
                val ageInt = ageStr.toIntOrNull() ?: 0
                if (fullName.trim().length < 2) {
                    validationError = "Please enter your full name."
                    return@HomigoPrimaryButton
                }
                if (ageInt !in 1..120) {
                    validationError = "Please enter a valid age (1–120)."
                    return@HomigoPrimaryButton
                }
                validationError = null
                vm.savePatientProfile(
                    fullName = fullName,
                    age = ageInt,
                    gender = gender,
                    city = city,
                    medicalNotes = medicalNotes,
                    emergencyName = emergencyName,
                    emergencyPhone = emergencyPhone,
                    avatarStyle = avatarStyle,
                    avatarUrl = avatarUrl,
                    navigateHomeOnSuccess = true,
                )
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "patient_save_profile_btn",
        )
    }
}
