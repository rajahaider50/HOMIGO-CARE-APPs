package pk.homigocare.patient

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.AppNotification
import pk.homigocare.core.models.AppSettings
import pk.homigocare.core.models.Appointment
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.EmergencyContact
import pk.homigocare.core.models.FamilyMember
import pk.homigocare.core.models.ForWhom
import pk.homigocare.core.models.Gender
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.models.Patient
import pk.homigocare.core.models.PatientConsents
import pk.homigocare.core.models.PatientStatus
import pk.homigocare.core.models.ProfessionType
import pk.homigocare.core.models.Professional
import pk.homigocare.core.models.Review
import pk.homigocare.core.models.UserRole
import pk.homigocare.core.services.ErrorMapper
import pk.homigocare.core.services.HomigoApiClient
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.services.HomigoFirebase
import pk.homigocare.core.services.HomigoPrefs
import pk.homigocare.core.services.safeIdToken
import pk.homigocare.core.utils.ImageCompressionHelper
import pk.homigocare.core.utils.NetworkConnectivity
import pk.homigocare.core.utils.PhoneUtils
import pk.homigocare.core.utils.ReminderScheduler
import pk.homigocare.core.utils.SlotUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class PatientSortOption { RATING, EXPERIENCE, NAME }

enum class PatientDestination {
    SPLASH,
    ONBOARDING,
    AUTH,
    CONSENT,
    PROFILE_SETUP,
    HOME,
    PROFESSIONALS,
    APPOINTMENTS,
    PROFILE,
    PRO_DETAIL,
    BOOKING_WIZARD,
    NOTIFICATIONS,
    CHAT_PREVIEW,
}

data class PatientUiState(
    val initialized: Boolean = false,
    val firebaseConfigured: Boolean = true,
    val online: Boolean = true,
    val language: LanguageCode = LanguageCode.EN,
    val onboardingDone: Boolean = false,
    val authLoading: Boolean = false,
    val actionLoading: Boolean = false,
    val currentUid: String? = null,
    val settings: AppSettings = AppSettings(),
    val patient: Patient? = null,
    val patientLoaded: Boolean = false,
    val familyMembers: List<FamilyMember> = emptyList(),
    val professionals: List<Professional> = emptyList(),
    val professionalsLoading: Boolean = true,
    val onlineProUids: Set<String> = emptySet(),
    val appointments: List<Appointment> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val reviewsForSelectedPro: List<Review> = emptyList(),
    val lockedSlotsByProDate: Map<String, Set<String>> = emptyMap(),
    val activeRoute: PatientDestination = PatientDestination.SPLASH,
    val selectedProfessionalId: String? = null,
    val preselectedDateYmd: String? = null,
    val preselectedSlotHm: String? = null,
    val searchQuery: String = "",
    val filterCity: String? = null,
    val filterProfessionType: ProfessionType? = null,
    val filterSpecialty: String? = null,
    val filterMinRating: Double = 0.0,
    val filterAvailableThisWeek: Boolean = false,
    val sortBy: PatientSortOption = PatientSortOption.RATING,
    val otpPhoneSubmitted: String? = null,
    val otpDemoHint: String? = null,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
    val lastBookedAppointment: Appointment? = null,
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.read }

    val selectedProfessional: Professional?
        get() = professionals.firstOrNull { it.id == selectedProfessionalId }
}

class PatientViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context = application.applicationContext
    private val prefs = HomigoPrefs(context)
    private val api = HomigoApiClient()

    private val _state = MutableStateFlow(PatientUiState())
    val state: StateFlow<PatientUiState> = _state.asStateFlow()

    private var authListener: FirebaseAuth.AuthStateListener? = null
    private var settingsReg: ListenerRegistration? = null
    private var patientReg: ListenerRegistration? = null
    private var familyReg: ListenerRegistration? = null
    private var prosReg: ListenerRegistration? = null
    private var apptsReg: ListenerRegistration? = null
    private var notifsReg: ListenerRegistration? = null
    private var reviewsReg: ListenerRegistration? = null
    private var slotLocksReg: ListenerRegistration? = null
    private var presenceListener: ValueEventListener? = null

    init {
        val firebaseReady = HomigoFirebase.isConfigured(context)
        _state.update {
            it.copy(
                firebaseConfigured = firebaseReady,
                online = NetworkConnectivity.isOnlineNow(context),
            )
        }
        viewModelScope.launch {
            prefs.languageFlow.collectLatest { lang ->
                _state.update { it.copy(language = lang) }
            }
        }
        viewModelScope.launch {
            prefs.onboardingDoneFlow.collectLatest { done ->
                _state.update { it.copy(onboardingDone = done) }
            }
        }
        viewModelScope.launch {
            NetworkConnectivity.onlineFlow(context).collectLatest { online ->
                _state.update { it.copy(online = online) }
            }
        }
        if (firebaseReady) {
            attachAuthAndPublicListeners()
        } else {
            HomigoConsole.warn(
                "PatientVM",
                "Firebase is not initialized locally because google-services.json is absent.",
            )
            _state.update {
                it.copy(
                    initialized = true,
                    professionalsLoading = false,
                    activeRoute = PatientDestination.ONBOARDING,
                )
            }
        }
    }

    private fun attachAuthAndPublicListeners() {
        val auth = HomigoFirebase.authOrNull(context) ?: return
        val db = HomigoFirebase.firestoreOrNull(context) ?: return

        settingsReg = db.collection("settings").document("app")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.warn("Settings", err.message ?: "Settings listener error")
                    return@addSnapshotListener
                }
                val parsed = AppSettings.fromMap(snap?.data)
                _state.update { it.copy(settings = parsed) }
            }

        prosReg = db.collection("professionals")
            .whereEqualTo("status", "APPROVED")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.error("Professionals", err)
                    _state.update { it.copy(professionalsLoading = false) }
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { Professional.fromMap(it, doc.id) } }
                _state.update { it.copy(professionals = list, professionalsLoading = false) }
            }

        val rtdb = HomigoFirebase.rtdbOrNull(context)
        if (rtdb != null) {
            val presRef = rtdb.getReference("presence")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val online = mutableSetOf<String>()
                    snapshot.children.forEach { child ->
                        val isOnline = child.child("online").getValue(Boolean::class.java) == true
                        val uid = child.key
                        if (isOnline && uid != null) online.add(uid)
                    }
                    _state.update { it.copy(onlineProUids = online) }
                }

                override fun onCancelled(error: DatabaseError) {
                    HomigoConsole.warn("RTDB", error.message)
                }
            }
            presRef.addValueEventListener(listener)
            presenceListener = listener
        }

        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            onAuthUserChanged(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        authListener = listener
    }

    private fun onAuthUserChanged(user: FirebaseUser?) {
        patientReg?.remove()
        familyReg?.remove()
        apptsReg?.remove()
        notifsReg?.remove()

        if (user == null) {
            _state.update { current ->
                val nextDest = when {
                    !current.onboardingDone -> PatientDestination.ONBOARDING
                    else -> PatientDestination.AUTH
                }
                current.copy(
                    initialized = true,
                    currentUid = null,
                    patient = null,
                    patientLoaded = false,
                    familyMembers = emptyList(),
                    appointments = emptyList(),
                    notifications = emptyList(),
                    activeRoute = nextDest,
                )
            }
            return
        }

        val uid = user.uid
        _state.update { it.copy(initialized = true, currentUid = uid) }
        val db = HomigoFirebase.firestoreOrNull(context) ?: return

        patientReg = db.collection("patients").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.error("PatientDoc", err)
                    _state.update { it.copy(patientLoaded = true) }
                    return@addSnapshotListener
                }
                val pat = snap?.data?.let { Patient.fromMap(it, snap.id) }
                if (pat != null && (pat.status == PatientStatus.SUSPENDED || pat.status == PatientStatus.DELETED)) {
                    HomigoConsole.warn("PatientAuth", "Account status is ${pat.status}; signing out.")
                    val lang = _state.value.language
                    _state.update { it.copy(errorMessage = HomigoStrings.tr(lang, "account_suspended")) }
                    signOut()
                    return@addSnapshotListener
                }
                _state.update { current ->
                    val resolvedDest = resolveAuthenticatedRoute(pat, current.activeRoute)
                    current.copy(
                        patient = pat,
                        patientLoaded = true,
                        activeRoute = resolvedDest,
                    )
                }
            }

        familyReg = db.collection("patients").document(uid).collection("familyMembers")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.warn("FamilyMembers", err.message ?: "Error loading family members")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { FamilyMember.fromMap(it, doc.id) } }
                _state.update { it.copy(familyMembers = list) }
            }

        apptsReg = db.collection("appointments")
            .whereEqualTo("patientId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.error("Appointments", err)
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { Appointment.fromMap(it, doc.id) } }
                    .sortedWith(compareByDescending<Appointment> { it.date }.thenByDescending { it.slotTime })
                _state.update { it.copy(appointments = list) }
            }

        notifsReg = db.collection("notifications")
            .whereEqualTo("toUid", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.warn("Notifications", err.message ?: "Notifications listener warning")
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { AppNotification.fromMap(it, doc.id) } }
                _state.update { it.copy(notifications = list) }
            }
    }

    private fun resolveAuthenticatedRoute(
        pat: Patient?,
        currentRoute: PatientDestination,
    ): PatientDestination {
        val consents = pat?.consents
        val consentsAccepted = consents?.terms == true && consents.privacy
        val profileDone = pat != null && pat.fullName.isNotBlank() && pat.age > 0
        if (!consentsAccepted) return PatientDestination.CONSENT
        if (!profileDone) return PatientDestination.PROFILE_SETUP
        return when (currentRoute) {
            PatientDestination.SPLASH,
            PatientDestination.ONBOARDING,
            PatientDestination.AUTH,
            PatientDestination.CONSENT,
            PatientDestination.PROFILE_SETUP -> PatientDestination.HOME
            else -> currentRoute
        }
    }

    fun setLanguage(lang: LanguageCode) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
            val uid = _state.value.currentUid ?: return@launch
            val pat = _state.value.patient ?: return@launch
            if (pat.status == PatientStatus.ACTIVE) {
                HomigoFirebase.firestoreOrNull(context)?.collection("patients")?.document(uid)
                    ?.update(mapOf("languagePref" to lang.code, "updatedAt" to FieldValue.serverTimestamp()))
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.setOnboardingDone(true)
            val next = if (_state.value.currentUid == null) PatientDestination.AUTH else PatientDestination.HOME
            _state.update { it.copy(onboardingDone = true, activeRoute = next) }
        }
    }

    fun navigate(dest: PatientDestination) {
        _state.update { it.copy(activeRoute = dest, errorMessage = null) }
    }

    fun openProfessionalDetail(proId: String) {
        _state.update {
            it.copy(
                selectedProfessionalId = proId,
                reviewsForSelectedPro = emptyList(),
                activeRoute = PatientDestination.PRO_DETAIL,
            )
        }
        observeProfessionalSlotsAndReviews(proId)
    }

    fun openBookingWizard(proId: String, dateYmd: String? = null, slotHm: String? = null) {
        _state.update {
            it.copy(
                selectedProfessionalId = proId,
                preselectedDateYmd = dateYmd,
                preselectedSlotHm = slotHm,
                lastBookedAppointment = null,
                activeRoute = PatientDestination.BOOKING_WIZARD,
            )
        }
        observeProfessionalSlotsAndReviews(proId)
    }

    private fun observeProfessionalSlotsAndReviews(proId: String) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        reviewsReg?.remove()
        slotLocksReg?.remove()

        reviewsReg = db.collection("reviews")
            .whereEqualTo("professionalId", proId)
            .limit(20)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { Review.fromMap(it, doc.id) } }
                _state.update { it.copy(reviewsForSelectedPro = list) }
            }

        slotLocksReg = db.collection("slotLocks")
            .whereEqualTo("professionalId", proId)
            .addSnapshotListener { snap, _ ->
                val map = mutableMapOf<String, MutableSet<String>>()
                snap?.documents.orEmpty().forEach { doc ->
                    val date = doc.getString("date") ?: return@forEach
                    val slot = doc.getString("slotTime") ?: return@forEach
                    map.getOrPut(date) { mutableSetOf() }.add(slot)
                }
                _state.update { it.copy(lockedSlotsByProDate = map) }
            }
    }

    fun updateFilters(
        search: String? = null,
        city: String? = _state.value.filterCity,
        professionType: ProfessionType? = _state.value.filterProfessionType,
        specialty: String? = _state.value.filterSpecialty,
        minRating: Double? = null,
        availableThisWeek: Boolean? = null,
        sortBy: PatientSortOption? = null,
    ) {
        _state.update {
            it.copy(
                searchQuery = search ?: it.searchQuery,
                filterCity = city,
                filterProfessionType = professionType,
                filterSpecialty = specialty,
                filterMinRating = minRating ?: it.filterMinRating,
                filterAvailableThisWeek = availableThisWeek ?: it.filterAvailableThisWeek,
                sortBy = sortBy ?: it.sortBy,
            )
        }
    }

    fun resetFilters() {
        _state.update {
            it.copy(
                searchQuery = "",
                filterCity = null,
                filterProfessionType = null,
                filterSpecialty = null,
                filterMinRating = 0.0,
                filterAvailableThisWeek = false,
                sortBy = PatientSortOption.RATING,
            )
        }
    }

    fun filteredProfessionals(): List<Professional> {
        val st = _state.value
        val q = st.searchQuery.trim().lowercase()
        val days = SlotUtils.next14Days().take(7)
        val filtered = st.professionals.filter { pro ->
            val matchesQuery = q.isBlank() ||
                pro.fullName.lowercase().contains(q) ||
                pro.specialty.lowercase().contains(q) ||
                pro.city.lowercase().contains(q)
            val matchesCity = st.filterCity.isNullOrBlank() || pro.city == st.filterCity
            val matchesType = st.filterProfessionType == null || pro.professionType == st.filterProfessionType
            val matchesSpec = st.filterSpecialty.isNullOrBlank() || pro.specialty == st.filterSpecialty
            val matchesRating = pro.avgRating >= st.filterMinRating
            val matchesWeek = !st.filterAvailableThisWeek || days.any { day ->
                SlotUtils.availableSlotsForDate(
                    schedule = pro.availability,
                    dateYmd = day.ymd,
                    weekdayIso = day.weekdayIso,
                ).isNotEmpty()
            }
            matchesQuery && matchesCity && matchesType && matchesSpec && matchesRating && matchesWeek
        }
        return when (st.sortBy) {
            PatientSortOption.RATING -> filtered.sortedWith(compareByDescending<Professional> { it.avgRating }.thenByDescending { it.totalRatings })
            PatientSortOption.EXPERIENCE -> filtered.sortedByDescending { it.experienceYears }
            PatientSortOption.NAME -> filtered.sortedBy { it.fullName.lowercase() }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(errorMessage = null, toastMessage = null) }
    }

    fun sendOtp(rawPhone: String) {
        val normalized = PhoneUtils.normalizePkPhone(rawPhone)
        val lang = _state.value.language
        if (normalized == null) {
            _state.update { it.copy(errorMessage = HomigoStrings.tr(lang, "phone_invalid")) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, errorMessage = null) }
            try {
                val res = api.sendOtp(normalized, "patient")
                _state.update {
                    it.copy(
                        authLoading = false,
                        otpPhoneSubmitted = normalized,
                        otpDemoHint = if (res.demo) (res.hint ?: "123456") else null,
                    )
                }
            } catch (t: Throwable) {
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun resetOtpPhone() {
        _state.update { it.copy(otpPhoneSubmitted = null, otpDemoHint = null, errorMessage = null) }
    }

    fun verifyOtp(code: String) {
        val phone = _state.value.otpPhoneSubmitted ?: return
        val auth = HomigoFirebase.authOrNull(context) ?: run {
            _state.update { it.copy(errorMessage = "Firebase is not configured locally (missing google-services.json).") }
            return
        }
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, errorMessage = null) }
            try {
                val res = api.verifyOtp(phone, code.trim(), "patient")
                auth.signInWithCustomToken(res.customToken).await()
                _state.update { it.copy(authLoading = false, otpPhoneSubmitted = null) }
            } catch (t: Throwable) {
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun signInWithEmail(email: String, password: String, isSignUp: Boolean, fullName: String = "") {
        val auth = HomigoFirebase.authOrNull(context) ?: run {
            _state.update { it.copy(errorMessage = "Firebase is not configured locally (missing google-services.json).") }
            return
        }
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, errorMessage = null) }
            try {
                if (isSignUp) {
                    auth.createUserWithEmailAndPassword(email.trim(), password).await()
                } else {
                    auth.signInWithEmailAndPassword(email.trim(), password).await()
                }
                val idToken = auth.safeIdToken()
                api.syncSessionRole(
                    idToken = idToken,
                    role = "patient",
                    fullName = fullName,
                    email = email.trim(),
                    authProvider = "password",
                )
                auth.currentUser?.getIdToken(true)?.await()
                _state.update { it.copy(authLoading = false) }
            } catch (t: Throwable) {
                HomigoConsole.error("PatientEmailAuth", t)
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        val auth = HomigoFirebase.authOrNull(context) ?: return
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, errorMessage = null) }
            try {
                auth.sendPasswordResetEmail(email.trim()).await()
                _state.update { it.copy(authLoading = false, toastMessage = HomigoStrings.tr(lang, "reset_email_sent")) }
            } catch (t: Throwable) {
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        val auth = HomigoFirebase.authOrNull(context) ?: run {
            _state.update { it.copy(errorMessage = "Firebase is not configured locally (missing google-services.json).") }
            return
        }
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, errorMessage = null) }
            try {
                val googleIdToken = HomigoFirebase.requestGoogleIdToken(activityContext)
                val cred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val result = auth.signInWithCredential(cred).await()
                val firebaseToken = auth.safeIdToken()
                api.syncSessionRole(
                    idToken = firebaseToken,
                    role = "patient",
                    fullName = result.user?.displayName,
                    email = result.user?.email,
                    authProvider = "google.com",
                )
                auth.currentUser?.getIdToken(true)?.await()
                _state.update { it.copy(authLoading = false) }
            } catch (_: GetCredentialCancellationException) {
                _state.update { it.copy(authLoading = false) }
            } catch (c: CancellationException) {
                _state.update { it.copy(authLoading = false) }
                throw c
            } catch (t: Throwable) {
                HomigoConsole.error("PatientGoogleAuth", t)
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun saveConsents() {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.collection("patients").document(uid).update(
                    mapOf(
                        "consents" to PatientConsents(terms = true, privacy = true, at = nowIso).toMap(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                _state.update { it.copy(actionLoading = false, activeRoute = PatientDestination.PROFILE_SETUP) }
            } catch (t: Throwable) {
                HomigoConsole.error("Consents", t)
                _state.update { it.copy(actionLoading = false, errorMessage = t.message) }
            }
        }
    }

    fun uploadAvatar(uri: Uri, onUploaded: (String) -> Unit) {
        val auth = HomigoFirebase.authOrNull(context) ?: return
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    ImageCompressionHelper.compressUriToTempFile(context, uri, prefix = "patient_avatar")
                }
                val token = auth.safeIdToken()
                val signed = api.signUpload(token, purpose = "avatar")
                val res = api.uploadToCloudinary(file, signed)
                file.delete()
                _state.update { it.copy(actionLoading = false) }
                onUploaded(res.secureUrl)
            } catch (t: Throwable) {
                HomigoConsole.error("AvatarUpload", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, _state.value.language)) }
            }
        }
    }

    fun savePatientProfile(
        fullName: String,
        age: Int,
        gender: Gender,
        city: String,
        medicalNotes: String,
        emergencyName: String,
        emergencyPhone: String,
        avatarStyle: String,
        avatarUrl: String?,
        navigateHomeOnSuccess: Boolean = false,
    ) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val current = _state.value.patient ?: Patient(id = uid)
        val ec = if (emergencyName.isNotBlank() && emergencyPhone.isNotBlank()) {
            EmergencyContact(emergencyName.trim(), PhoneUtils.normalizePkPhone(emergencyPhone) ?: emergencyPhone.trim())
        } else {
            null
        }
        val updated = current.copy(
            fullName = fullName.trim(),
            age = age,
            gender = gender,
            city = city,
            medicalNotes = medicalNotes.trim().takeIf { it.isNotEmpty() },
            emergencyContact = ec,
            avatarStyle = avatarStyle,
            avatarUrl = avatarUrl,
            languagePref = _state.value.language,
        )
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                val updates = updated.toProfileMap().toMutableMap()
                updates["updatedAt"] = FieldValue.serverTimestamp()
                db.collection("patients").document(uid).update(updates).await()
                _state.update {
                    it.copy(
                        actionLoading = false,
                        activeRoute = if (navigateHomeOnSuccess) PatientDestination.HOME else it.activeRoute,
                        toastMessage = HomigoStrings.tr(it.language, "profile_saved"),
                    )
                }
            } catch (t: Throwable) {
                HomigoConsole.error("SavePatientProfile", t)
                _state.update { it.copy(actionLoading = false, errorMessage = t.message) }
            }
        }
    }

    fun addFamilyMember(name: String, relation: String, age: Int) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        viewModelScope.launch {
            try {
                db.collection("patients").document(uid).collection("familyMembers")
                    .add(FamilyMember(name = name, relation = relation, age = age).toMap())
                    .await()
            } catch (t: Throwable) {
                HomigoConsole.error("FamilyMember", t)
                _state.update { it.copy(errorMessage = t.message) }
            }
        }
    }

    fun deleteFamilyMember(memberId: String) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        viewModelScope.launch {
            runCatching {
                db.collection("patients").document(uid).collection("familyMembers").document(memberId).delete().await()
            }.onFailure { HomigoConsole.error("DeleteFamily", it) }
        }
    }

    fun bookAppointment(
        pro: Professional,
        dateYmd: String,
        slotHm: String,
        forWhom: ForWhom,
        familyName: String?,
        notes: String?,
        onSuccess: (Appointment) -> Unit,
    ) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val auth = HomigoFirebase.authOrNull(context) ?: return
        val patient = _state.value.patient ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language

        val apptId = "apt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val bookingId = SlotUtils.generateBookingId()
        val lockId = SlotUtils.slotLockId(pro.id, dateYmd, slotHm)
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val patientDisplayName = if (forWhom == ForWhom.FAMILY && !familyName.isNullOrBlank()) {
            familyName.trim()
        } else {
            patient.fullName.ifBlank { "Patient" }
        }

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.runTransaction { tx ->
                    val lockRef = db.collection("slotLocks").document(lockId)
                    val lockSnap = tx.get(lockRef)
                    if (lockSnap.exists()) {
                        throw IllegalStateException("SLOT_TAKEN")
                    }
                    val apptRef = db.collection("appointments").document(apptId)
                    val notifRef = db.collection("notifications").document()

                    tx.set(
                        lockRef,
                        mapOf(
                            "professionalId" to pro.id,
                            "patientId" to uid,
                            "appointmentId" to apptId,
                            "date" to dateYmd,
                            "slotTime" to slotHm,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.set(
                        apptRef,
                        buildMap<String, Any?> {
                            put("id", apptId)
                            put("bookingId", bookingId)
                            put("patientId", uid)
                            put("patientName", patientDisplayName)
                            put("patientAge", patient.age)
                            put("patientGender", patient.gender.value)
                            put("medicalNotes", patient.medicalNotes)
                            put("professionalId", pro.id)
                            put("professionalName", pro.fullName)
                            put("specialty", pro.specialty)
                            put("forWhom", forWhom.value)
                            put("familyName", if (forWhom == ForWhom.FAMILY) familyName?.trim() else null)
                            put("date", dateYmd)
                            put("slotTime", slotHm)
                            put("notes", notes?.trim()?.takeIf { it.isNotEmpty() })
                            put("status", AppointmentStatus.PENDING.value)
                            put("feePKR", pro.feePKR)
                            put("proUnavailable", false)
                            put("isDemo", pro.isDemo || patient.isDemo)
                            put("statusHistory", listOf(mapOf("status" to "PENDING", "at" to nowIso, "by" to uid)))
                            put("createdAt", FieldValue.serverTimestamp())
                            put("updatedAt", FieldValue.serverTimestamp())
                        },
                    )
                    tx.set(
                        notifRef,
                        mapOf(
                            "toUid" to pro.id,
                            "toRole" to "professional",
                            "fromUid" to uid,
                            "type" to "NEW_REQUEST",
                            "title" to mapOf(
                                "en" to "New Booking Request",
                                "ur" to "نئی بکنگ کی درخواست",
                            ),
                            "body" to mapOf(
                                "en" to "$patientDisplayName requested $dateYmd at $slotHm ($bookingId)",
                                "ur" to "$patientDisplayName نے $dateYmd بوقت $slotHm کی درخواست بھیجی ہے",
                            ),
                            "refType" to "appointment",
                            "refId" to apptId,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    null
                }.await()

                val created = Appointment(
                    id = apptId,
                    bookingId = bookingId,
                    patientId = uid,
                    patientName = patientDisplayName,
                    professionalId = pro.id,
                    professionalName = pro.fullName,
                    specialty = pro.specialty,
                    forWhom = forWhom,
                    familyName = familyName,
                    date = dateYmd,
                    slotTime = slotHm,
                    notes = notes,
                    status = AppointmentStatus.PENDING,
                    feePKR = pro.feePKR,
                )
                ReminderScheduler.scheduleOneHourBefore(
                    context = context,
                    appointmentId = apptId,
                    title = "Visit with ${pro.fullName}",
                    body = "Your HOMIGO CARE visit starts in 1 hour ($slotHm)",
                    visitStartMillis = SlotUtils.appointmentStartMillisKarachi(dateYmd, slotHm),
                )
                runCatching {
                    val token = auth.safeIdToken()
                    api.notifyEvent(token, event = "BOOKING_CONFIRMED", refId = apptId)
                }
                HomigoConsole.action("Booking", "Created $bookingId for ${pro.fullName} ($dateYmd $slotHm)")
                _state.update { it.copy(actionLoading = false, lastBookedAppointment = created) }
                onSuccess(created)
            } catch (t: Throwable) {
                HomigoConsole.error("BookAppointment", t)
                val msg = if (t.message?.contains("SLOT_TAKEN") == true) {
                    HomigoStrings.tr(lang, "slot_just_taken")
                } else {
                    ErrorMapper.localize(t, lang)
                }
                _state.update { it.copy(actionLoading = false, errorMessage = msg) }
            }
        }
    }

    fun cancelAppointment(appt: Appointment, reason: String = "Cancelled by patient") {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language
        val lockId = SlotUtils.slotLockId(appt.professionalId, appt.date, appt.slotTime)
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.runTransaction { tx ->
                    val apptRef = db.collection("appointments").document(appt.id)
                    val lockRef = db.collection("slotLocks").document(lockId)
                    val nextHistory = appt.statusHistory + mapOf("status" to "CANCELLED", "at" to nowIso, "by" to uid, "reason" to reason)
                    tx.update(
                        apptRef,
                        mapOf(
                            "status" to AppointmentStatus.CANCELLED.value,
                            "cancelReason" to reason,
                            "cancelledBy" to uid,
                            "statusHistory" to nextHistory,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.delete(lockRef)
                    tx.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "toUid" to appt.professionalId,
                            "toRole" to "professional",
                            "fromUid" to uid,
                            "type" to "BOOKING_CANCELLED",
                            "title" to mapOf("en" to "Appointment Cancelled", "ur" to "اپائنٹمنٹ منسوخ ہو گئی"),
                            "body" to mapOf(
                                "en" to "${appt.patientName} cancelled ${appt.date} ${appt.slotTime}",
                                "ur" to "${appt.patientName} نے ${appt.date} ${appt.slotTime} کی وزٹ منسوخ کر دی",
                            ),
                            "refType" to "appointment",
                            "refId" to appt.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    null
                }.await()
                ReminderScheduler.cancel(context, appt.id)
                _state.update { it.copy(actionLoading = false, toastMessage = HomigoStrings.tr(lang, "appointment_cancelled_msg")) }
            } catch (t: Throwable) {
                HomigoConsole.error("CancelAppointment", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun rescheduleAppointment(appt: Appointment, newDateYmd: String, newSlotHm: String) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language
        val oldLockId = SlotUtils.slotLockId(appt.professionalId, appt.date, appt.slotTime)
        val newLockId = SlotUtils.slotLockId(appt.professionalId, newDateYmd, newSlotHm)
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.runTransaction { tx ->
                    val newLockRef = db.collection("slotLocks").document(newLockId)
                    if (newLockRef.id != oldLockId && tx.get(newLockRef).exists()) {
                        throw IllegalStateException("SLOT_TAKEN")
                    }
                    val oldLockRef = db.collection("slotLocks").document(oldLockId)
                    val apptRef = db.collection("appointments").document(appt.id)
                    if (oldLockRef.id != newLockRef.id) {
                        tx.delete(oldLockRef)
                    }
                    tx.set(
                        newLockRef,
                        mapOf(
                            "professionalId" to appt.professionalId,
                            "patientId" to uid,
                            "appointmentId" to appt.id,
                            "date" to newDateYmd,
                            "slotTime" to newSlotHm,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    val nextHist = appt.statusHistory + mapOf("status" to "PENDING", "at" to nowIso, "by" to uid)
                    tx.update(
                        apptRef,
                        mapOf(
                            "date" to newDateYmd,
                            "slotTime" to newSlotHm,
                            "status" to AppointmentStatus.PENDING.value,
                            "statusHistory" to nextHist,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "toUid" to appt.professionalId,
                            "toRole" to "professional",
                            "fromUid" to uid,
                            "type" to "NEW_REQUEST",
                            "title" to mapOf("en" to "Appointment Rescheduled", "ur" to "اپائنٹمنٹ کا وقت تبدیل ہوا"),
                            "body" to mapOf(
                                "en" to "${appt.patientName} moved visit to $newDateYmd $newSlotHm",
                                "ur" to "${appt.patientName} نے وزٹ $newDateYmd $newSlotHm پر منتقل کر دی",
                            ),
                            "refType" to "appointment",
                            "refId" to appt.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    null
                }.await()
                ReminderScheduler.scheduleOneHourBefore(
                    context = context,
                    appointmentId = appt.id,
                    title = "Visit with ${appt.professionalName}",
                    body = "Your rescheduled visit starts in 1 hour ($newSlotHm)",
                    visitStartMillis = SlotUtils.appointmentStartMillisKarachi(newDateYmd, newSlotHm),
                )
                _state.update { it.copy(actionLoading = false, toastMessage = HomigoStrings.tr(lang, "appointment_rescheduled_msg")) }
            } catch (t: Throwable) {
                HomigoConsole.error("RescheduleAppointment", t)
                val msg = if (t.message?.contains("SLOT_TAKEN") == true) {
                    HomigoStrings.tr(lang, "slot_just_taken")
                } else {
                    ErrorMapper.localize(t, lang)
                }
                _state.update { it.copy(actionLoading = false, errorMessage = msg) }
            }
        }
    }

    fun submitRating(appt: Appointment, stars: Int, comment: String) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language
        val clampedStars = stars.coerceIn(1, 5)
        val trimmedComment = comment.trim().take(200)

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.runTransaction { tx ->
                    val reviewRef = db.collection("reviews").document(appt.id)
                    val apptRef = db.collection("appointments").document(appt.id)
                    val proRef = db.collection("professionals").document(appt.professionalId)

                    val proSnap = tx.get(proRef)
                    val oldAvg = (proSnap.getDouble("avgRating") ?: 0.0)
                    val oldCount = (proSnap.getLong("totalRatings") ?: 0L).toInt()
                    val nextAvg = SlotUtils.nextAverageRating(oldAvg, oldCount, clampedStars)

                    tx.set(
                        reviewRef,
                        mapOf(
                            "id" to appt.id,
                            "appointmentId" to appt.id,
                            "patientId" to uid,
                            "patientName" to appt.patientName,
                            "professionalId" to appt.professionalId,
                            "stars" to clampedStars,
                            "comment" to trimmedComment,
                            "isDemo" to appt.isDemo,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.update(
                        apptRef,
                        mapOf(
                            "rating" to mapOf("stars" to clampedStars, "comment" to trimmedComment),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.update(
                        proRef,
                        mapOf(
                            "avgRating" to nextAvg,
                            "totalRatings" to (oldCount + 1),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    null
                }.await()
                _state.update { it.copy(actionLoading = false, toastMessage = HomigoStrings.tr(lang, "rating_thanks")) }
            } catch (t: Throwable) {
                HomigoConsole.error("SubmitRating", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun markAllNotificationsRead() {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val unread = _state.value.notifications.filter { !it.read }
        if (unread.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val batch = db.batch()
                unread.forEach { n ->
                    batch.update(db.collection("notifications").document(n.id), "read", true)
                }
                batch.commit().await()
            }.onFailure { HomigoConsole.error("NotificationsRead", it) }
        }
    }

    fun softDeleteAccount() {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true) }
            try {
                db.collection("patients").document(uid).update(
                    mapOf(
                        "status" to PatientStatus.DELETED.value,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                signOut()
            } catch (t: Throwable) {
                _state.update { it.copy(actionLoading = false, errorMessage = t.message) }
            }
        }
    }

    fun signOut() {
        HomigoFirebase.authOrNull(context)?.signOut()
        _state.update {
            it.copy(
                authLoading = false,
                actionLoading = false,
                currentUid = null,
                patient = null,
                otpPhoneSubmitted = null,
                activeRoute = PatientDestination.AUTH,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        authListener?.let { HomigoFirebase.authOrNull(context)?.removeAuthStateListener(it) }
        settingsReg?.remove()
        patientReg?.remove()
        familyReg?.remove()
        prosReg?.remove()
        apptsReg?.remove()
        notifsReg?.remove()
        reviewsReg?.remove()
        slotLocksReg?.remove()
        presenceListener?.let {
            HomigoFirebase.rtdbOrNull(context)?.getReference("presence")?.removeEventListener(it)
        }
    }
}
