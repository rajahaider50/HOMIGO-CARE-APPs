package pk.homigocare.professional.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import pk.homigocare.core.design.HomigoColors
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.DocumentType
import pk.homigocare.core.models.Gender
import pk.homigocare.core.models.HomigoConstants
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.models.ProfessionType
import pk.homigocare.core.models.ProfessionalDocument
import pk.homigocare.core.models.ProfessionalStatus
import pk.homigocare.core.models.WorkMode
import pk.homigocare.core.ui.HomigoBrandLogo
import pk.homigocare.core.ui.HomigoCard
import pk.homigocare.core.ui.HomigoDemoRibbon
import pk.homigocare.core.ui.HomigoDisclaimerBanner
import pk.homigocare.core.ui.HomigoEmptyState
import pk.homigocare.core.ui.HomigoFilterChip
import pk.homigocare.core.ui.HomigoLanguageToggle
import pk.homigocare.core.ui.HomigoOtpField
import pk.homigocare.core.ui.HomigoPhoneField
import pk.homigocare.core.ui.HomigoPrimaryButton
import pk.homigocare.core.ui.HomigoSecondaryButton
import pk.homigocare.core.ui.HomigoStatusPill
import pk.homigocare.core.ui.HomigoTextField
import pk.homigocare.core.ui.PatientAvatarMedallion
import pk.homigocare.professional.ProDestination
import pk.homigocare.professional.ProUiState
import pk.homigocare.professional.ProViewModel

@Composable
fun ProSplashScreen(lang: LanguageCode) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize().background(HomigoColors.Bg).padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HomigoBrandLogo(size = 92.dp, stacked = true)
            Spacer(Modifier.height(10.dp))
            Text(HomigoStrings.tr(lang, "app_title_pro"), style = MaterialTheme.typography.titleLarge, color = HomigoColors.Primary)
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(color = HomigoColors.Primary)
        }
    }
}

@Composable
fun ProAuthScreen(
    state: ProUiState,
    vm: ProViewModel,
) {
    val lang = state.language
    val context = LocalContext.current
    var authTab by remember { mutableIntStateOf(0) }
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
                HomigoBrandLogo(size = 38.dp)
                HomigoDemoRibbon(lang)
            }
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        Column {
            Text(HomigoStrings.tr(lang, "app_title_pro"), style = MaterialTheme.typography.headlineMedium, color = HomigoColors.Primary)
            Text(HomigoStrings.tr(lang, "tagline"), style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                color = HomigoColors.ErrorTint,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HomigoColors.Error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(state.errorMessage, style = MaterialTheme.typography.bodySmall, color = HomigoColors.Error, modifier = Modifier.padding(12.dp))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HomigoFilterChip(HomigoStrings.tr(lang, "auth_tab_whatsapp"), authTab == 0, { authTab = 0; vm.clearMessages() }, Modifier.weight(1f), testTag = "pro_auth_whatsapp")
            HomigoFilterChip(HomigoStrings.tr(lang, "auth_tab_email"), authTab == 1, { authTab = 1; vm.clearMessages() }, Modifier.weight(1f), testTag = "pro_auth_email")
            HomigoFilterChip(HomigoStrings.tr(lang, "auth_tab_sms"), authTab == 2, { authTab = 2; vm.clearMessages() }, Modifier.weight(1f), testTag = "pro_auth_sms")
        }

        when (authTab) {
            0 -> {
                HomigoCard {
                    if (state.otpPhoneSubmitted == null) {
                        Text(HomigoStrings.tr(lang, "demo_account_hint"), style = MaterialTheme.typography.bodySmall, color = HomigoColors.Primary)
                        Spacer(Modifier.height(10.dp))
                        HomigoPhoneField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = HomigoStrings.tr(lang, "phone_label"),
                            hint = HomigoStrings.tr(lang, "phone_hint"),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            HomigoFilterChip("0301-7654321 (Approved)", phone == "0301-7654321", { phone = "0301-7654321" })
                            HomigoFilterChip("0302-1112223 (Pending)", phone == "0302-1112223", { phone = "0302-1112223" })
                        }
                        Spacer(Modifier.height(14.dp))
                        HomigoPrimaryButton(
                            text = HomigoStrings.tr(lang, "send_otp"),
                            loading = state.authLoading,
                            onClick = { vm.sendOtp(phone) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pro_send_otp_btn",
                        )
                    } else {
                        Text(HomigoStrings.tr(lang, "otp_title"), style = MaterialTheme.typography.titleMedium)
                        Text("${HomigoStrings.tr(lang, "otp_subtitle")} ${state.otpPhoneSubmitted}", style = MaterialTheme.typography.bodySmall)
                        if (!state.otpDemoHint.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            HomigoFilterChip(HomigoStrings.tr(lang, "demo_quick_fill"), otpCode == "123456", { otpCode = "123456" })
                        }
                        Spacer(Modifier.height(10.dp))
                        HomigoOtpField(value = otpCode, onValueChange = { otpCode = it })
                        Spacer(Modifier.height(12.dp))
                        HomigoPrimaryButton(
                            text = HomigoStrings.tr(lang, "verify"),
                            loading = state.authLoading,
                            enabled = otpCode.length == 6,
                            onClick = { vm.verifyOtp(otpCode) },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pro_verify_otp_btn",
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            TextButton(enabled = cooldownSec == 0 && !state.authLoading, onClick = { vm.sendOtp(state.otpPhoneSubmitted) }) {
                                Text(if (cooldownSec > 0) "${HomigoStrings.tr(lang, "resend_in")} ${cooldownSec}s" else HomigoStrings.tr(lang, "resend_otp"))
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
                        HomigoTextField(value = fullName, onValueChange = { fullName = it }, label = HomigoStrings.tr(lang, "full_name"), leadingIcon = Icons.Outlined.Person)
                        Spacer(Modifier.height(10.dp))
                    }
                    HomigoTextField(value = email, onValueChange = { email = it }, label = HomigoStrings.tr(lang, "email_label"), placeholder = HomigoStrings.tr(lang, "email_hint"), leadingIcon = Icons.Outlined.Email, keyboardType = KeyboardType.Email)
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
                                Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Toggle password")
                            }
                        },
                    )
                    if (!isSignUp) {
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(enabled = email.contains("@"), onClick = { vm.sendPasswordReset(email) }) {
                                Text(HomigoStrings.tr(lang, "forgot_password"))
                            }
                        }
                    } else {
                        Spacer(Modifier.height(10.dp))
                    }
                    HomigoPrimaryButton(
                        text = HomigoStrings.tr(lang, if (isSignUp) "sign_up_email" else "sign_in_email"),
                        loading = state.authLoading,
                        enabled = email.contains("@") && password.length >= 6,
                        onClick = { vm.signInWithEmail(email, password, isSignUp, fullName) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { isSignUp = !isSignUp }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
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
                    Text(HomigoStrings.tr(lang, "sms_coming_soon_body"), style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Slate)
                    Spacer(Modifier.height(10.dp))
                    HomigoSecondaryButton(text = HomigoStrings.tr(lang, "auth_tab_whatsapp"), onClick = { authTab = 0 }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = HomigoColors.Line)
            Text(" ${HomigoStrings.tr(lang, "or_divider")} ", style = MaterialTheme.typography.labelMedium, color = HomigoColors.Slate)
            HorizontalDivider(modifier = Modifier.weight(1f), color = HomigoColors.Line)
        }

        HomigoSecondaryButton(
            text = HomigoStrings.tr(lang, "continue_with_google"),
            icon = Icons.Outlined.AccountCircle,
            enabled = !state.authLoading,
            onClick = { vm.signInWithGoogle(context) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "pro_google_btn",
        )

        HomigoDisclaimerBanner(text = state.settings.disclaimer.resolve(lang))
    }
}

@Composable
fun ProRegistrationWizardScreen(
    state: ProUiState,
    vm: ProViewModel,
    onBackToStatus: (() -> Unit)? = null,
) {
    val lang = state.language
    val d = state.draft
    var step by remember { mutableIntStateOf(1) }
    var docBeingPicked by remember { mutableStateOf<DocumentType?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.uploadMedia(uri, purpose = "photo") { secureUrl, publicId ->
                vm.updateDraft { it.copy(photoUrl = secureUrl, photoPublicId = publicId) }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val dt = docBeingPicked
        if (uri != null && dt != null) {
            vm.uploadMedia(uri, purpose = "doc", docType = dt) { _, publicId ->
                val newDoc = ProfessionalDocument(type = dt, fileName = "${dt.value}.jpg", publicId = publicId, uploadedAt = "uploaded")
                vm.updateDraft { cur ->
                    val filtered = cur.documents.filterNot { it.type == dt }
                    cur.copy(documents = filtered + newDoc)
                }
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 1 || onBackToStatus != null) {
                    IconButton(onClick = { if (step > 1) step-- else onBackToStatus?.invoke() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = HomigoStrings.tr(lang, "back"))
                    }
                }
                Text(HomigoStrings.tr(lang, "reg_step_$step"), style = MaterialTheme.typography.titleMedium)
            }
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(color = HomigoColors.ErrorTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text(state.errorMessage, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        when (step) {
            1 -> {
                HomigoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (d.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = d.photoUrl,
                                contentDescription = HomigoStrings.tr(lang, "profile_photo"),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)),
                            )
                        } else {
                            PatientAvatarMedallion(size = 64.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(HomigoStrings.tr(lang, "profile_photo"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (state.actionLoading) HomigoStrings.tr(lang, "uploading_photo") else HomigoStrings.tr(lang, "photo_required"),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(6.dp))
                            HomigoSecondaryButton(
                                text = HomigoStrings.tr(lang, "choose_gallery"),
                                icon = Icons.Outlined.PhotoCamera,
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HomigoTextField(value = d.fullName, onValueChange = { v -> vm.updateDraft { it.copy(fullName = v) } }, label = HomigoStrings.tr(lang, "full_name"), leadingIcon = Icons.Outlined.Person, testTag = "pro_reg_name")
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.age.toString(), onValueChange = { v -> vm.updateDraft { it.copy(age = v.filter { c -> c.isDigit() }.toIntOrNull() ?: 0) } }, label = HomigoStrings.tr(lang, "age"), keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.email, onValueChange = { v -> vm.updateDraft { it.copy(email = v) } }, label = HomigoStrings.tr(lang, "email_optional"), keyboardType = KeyboardType.Email)
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "gender"), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomigoFilterChip(HomigoStrings.tr(lang, "gender_male"), d.gender == Gender.MALE, { vm.updateDraft { it.copy(gender = Gender.MALE) } })
                        HomigoFilterChip(HomigoStrings.tr(lang, "gender_female"), d.gender == Gender.FEMALE, { vm.updateDraft { it.copy(gender = Gender.FEMALE) } })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "city"), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        HomigoConstants.cities.forEach { c ->
                            HomigoFilterChip(c, d.city == c, { vm.updateDraft { it.copy(city = c) } })
                        }
                    }
                }
                validationError?.let { Text(it, color = HomigoColors.Error, style = MaterialTheme.typography.bodySmall) }
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "next"),
                    onClick = {
                        if (d.fullName.trim().length < 2) {
                            validationError = "Please enter your full name."
                            return@HomigoPrimaryButton
                        }
                        if (d.age !in 18..90) {
                            validationError = "Age must be between 18 and 90."
                            return@HomigoPrimaryButton
                        }
                        validationError = null
                        step = 2
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pro_reg_step1_next",
                )
            }

            2 -> {
                val specs = HomigoConstants.specialtiesByType[d.professionType].orEmpty()
                HomigoCard {
                    Text(HomigoStrings.tr(lang, "profession_type"), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ProfessionType.entries.forEach { pt ->
                            HomigoFilterChip(pt.label(lang), d.professionType == pt, {
                                val defaultSpec = HomigoConstants.specialtiesByType[pt]?.firstOrNull().orEmpty()
                                vm.updateDraft { it.copy(professionType = pt, specialty = defaultSpec) }
                            })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "specialty"), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        specs.forEach { sp ->
                            HomigoFilterChip(sp, d.specialty == sp, { vm.updateDraft { it.copy(specialty = sp) } })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.licenseNo, onValueChange = { v -> vm.updateDraft { it.copy(licenseNo = v) } }, label = HomigoStrings.tr(lang, "license_no"), leadingIcon = Icons.Outlined.Badge)
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.experienceYears.toString(), onValueChange = { v -> vm.updateDraft { it.copy(experienceYears = v.filter { c -> c.isDigit() }.toIntOrNull() ?: 0) } }, label = HomigoStrings.tr(lang, "experience_years"), keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "work_mode"), style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomigoFilterChip(HomigoStrings.tr(lang, "work_home"), d.workMode == WorkMode.HOME, { vm.updateDraft { it.copy(workMode = WorkMode.HOME) } })
                        HomigoFilterChip(HomigoStrings.tr(lang, "work_clinic"), d.workMode == WorkMode.CLINIC, { vm.updateDraft { it.copy(workMode = WorkMode.CLINIC) } })
                        HomigoFilterChip(HomigoStrings.tr(lang, "work_both"), d.workMode == WorkMode.BOTH, { vm.updateDraft { it.copy(workMode = WorkMode.BOTH) } })
                    }
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.feePKR, onValueChange = { v -> vm.updateDraft { it.copy(feePKR = v.filter { c -> c.isDigit() }) } }, label = HomigoStrings.tr(lang, "fee_pkr"), keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(10.dp))
                    HomigoTextField(value = d.bio, onValueChange = { v -> vm.updateDraft { it.copy(bio = v.take(300)) } }, label = HomigoStrings.tr(lang, "bio"), singleLine = false, minLines = 3, maxLines = 5)
                }
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "next"),
                    onClick = { step = 3 },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pro_reg_step2_next",
                )
            }

            3 -> {
                HomigoDisclaimerBanner(text = "${HomigoStrings.tr(lang, "docs_notice")} ${HomigoStrings.tr(lang, "docs_subnote")}")
                DocumentType.entries.forEach { dt ->
                    val uploaded = d.documents.any { it.type == dt }
                    val labelKey = when (dt) {
                        DocumentType.CNIC -> "doc_cnic"
                        DocumentType.LICENSE -> "doc_license"
                        DocumentType.DEGREE -> "doc_degree"
                    }
                    HomigoCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(HomigoStrings.tr(lang, labelKey), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (uploaded) HomigoStrings.tr(lang, "uploaded") else HomigoStrings.tr(lang, "upload_file"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uploaded) HomigoColors.Success else HomigoColors.Slate,
                                )
                            }
                            HomigoSecondaryButton(
                                text = if (uploaded) HomigoStrings.tr(lang, "uploaded") else HomigoStrings.tr(lang, "choose_gallery"),
                                icon = if (uploaded) Icons.Outlined.CheckCircle else Icons.Outlined.UploadFile,
                                onClick = {
                                    docBeingPicked = dt
                                    docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            )
                        }
                    }
                }
                HomigoCard {
                    Text(HomigoStrings.tr(lang, "review_summary"), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("${d.fullName} · ${d.professionType.label(lang)} (${d.specialty})")
                    Text("${d.city} · ${d.experienceYears} ${HomigoStrings.tr(lang, "years_short")} · PKR ${d.feePKR.ifBlank { "Fee on visit" }}")
                }
                HomigoPrimaryButton(
                    text = HomigoStrings.tr(lang, "submit"),
                    loading = state.actionLoading,
                    onClick = { vm.submitRegistration() },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pro_reg_submit_btn",
                )
            }
        }
    }
}

@Composable
fun ProStatusScreen(
    state: ProUiState,
    vm: ProViewModel,
    modifier: Modifier = Modifier,
) {
    val lang = state.language
    val pro = state.professional
    val status = pro?.status ?: ProfessionalStatus.PENDING

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomigoColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HomigoBrandLogo(size = 34.dp)
            HomigoLanguageToggle(language = lang, onToggle = { vm.setLanguage(it) })
        }

        HomigoCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(pro?.fullName?.ifBlank { "Doctor / Nurse" } ?: "Professional", style = MaterialTheme.typography.titleLarge)
                HomigoStatusPill(status.value, lang)
            }
            Spacer(Modifier.height(14.dp))
            when (status) {
                ProfessionalStatus.APPROVED -> {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = HomigoColors.Success, modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "you_are_live"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(HomigoStrings.tr(lang, "you_are_live_desc"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(16.dp))
                    HomigoPrimaryButton(
                        text = HomigoStrings.tr(lang, "go_to_dashboard"),
                        onClick = { vm.navigate(ProDestination.DASHBOARD) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    HomigoSecondaryButton(
                        text = HomigoStrings.tr(lang, "set_availability"),
                        onClick = { vm.navigate(ProDestination.AVAILABILITY) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ProfessionalStatus.REJECTED -> {
                    Icon(Icons.Outlined.ReportProblem, contentDescription = null, tint = HomigoColors.Error, modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "rejected_title"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    val rejectionReason = pro?.rejectionReason
                    if (!rejectionReason.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(rejectionReason, style = MaterialTheme.typography.bodyMedium, color = HomigoColors.Error, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(16.dp))
                    HomigoPrimaryButton(
                        text = HomigoStrings.tr(lang, "fix_reapply"),
                        onClick = { vm.navigate(ProDestination.REGISTRATION_WIZARD) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ProfessionalStatus.SUSPENDED, ProfessionalStatus.DELETED -> {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = HomigoColors.Error, modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "suspended_title"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(pro?.suspendReason ?: HomigoStrings.tr(lang, "account_suspended"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                else -> {
                    Icon(Icons.Outlined.HourglassTop, contentDescription = null, tint = HomigoColors.Warning, modifier = Modifier.size(56.dp).align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(10.dp))
                    Text(HomigoStrings.tr(lang, "under_review"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text(HomigoStrings.tr(lang, "under_review_desc"), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun LockedFeatureScreen(lang: LanguageCode, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize().background(HomigoColors.Bg)) {
        HomigoEmptyState(
            icon = Icons.Outlined.Lock,
            title = HomigoStrings.tr(lang, "locked_nav_title"),
            subtitle = HomigoStrings.tr(lang, "locked_nav_desc"),
        )
    }
}
