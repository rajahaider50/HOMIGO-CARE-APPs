package pk.homigocare.professional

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
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FieldValue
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
import org.json.JSONObject
import pk.homigocare.core.l10n.HomigoStrings
import pk.homigocare.core.models.AppNotification
import pk.homigocare.core.models.AppSettings
import pk.homigocare.core.models.Appointment
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.AvailabilitySchedule
import pk.homigocare.core.models.DocumentType
import pk.homigocare.core.models.Gender
import pk.homigocare.core.models.LanguageCode
import pk.homigocare.core.models.ProfessionType
import pk.homigocare.core.models.Professional
import pk.homigocare.core.models.ProfessionalDocument
import pk.homigocare.core.models.ProfessionalStatus
import pk.homigocare.core.models.Review
import pk.homigocare.core.models.UserRole
import pk.homigocare.core.models.WorkMode
import pk.homigocare.core.services.ErrorMapper
import pk.homigocare.core.services.HomigoApiClient
import pk.homigocare.core.services.HomigoConsole
import pk.homigocare.core.services.HomigoFirebase
import pk.homigocare.core.services.HomigoPrefs
import pk.homigocare.core.services.safeIdToken
import pk.homigocare.core.utils.ImageCompressionHelper
import pk.homigocare.core.utils.NetworkConnectivity
import pk.homigocare.core.utils.PhoneUtils
import pk.homigocare.core.utils.SlotUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ProDestination {
    SPLASH,
    AUTH,
    REGISTRATION_WIZARD,
    STATUS,
    DASHBOARD,
    APPOINTMENTS,
    AVAILABILITY,
    PROFILE,
    NOTIFICATIONS,
    LOCKED_APPOINTMENTS,
    LOCKED_AVAILABILITY,
}

data class ProRegistrationDraft(
    val fullName: String = "",
    val gender: Gender = Gender.FEMALE,
    val city: String = "Lahore",
    val age: Int = 28,
    val email: String = "",
    val photoUrl: String = "",
    val photoPublicId: String = "",
    val professionType: ProfessionType = ProfessionType.DOCTOR,
    val specialty: String = "General Physician",
    val licenseNo: String = "",
    val experienceYears: Int = 3,
    val workMode: WorkMode = WorkMode.HOME,
    val feePKR: String = "2000",
    val bio: String = "",
    val documents: List<ProfessionalDocument> = emptyList(),
)

data class ProUiState(
    val initialized: Boolean = false,
    val firebaseConfigured: Boolean = true,
    val online: Boolean = true,
    val language: LanguageCode = LanguageCode.EN,
    val authLoading: Boolean = false,
    val actionLoading: Boolean = false,
    val currentUid: String? = null,
    val settings: AppSettings = AppSettings(),
    val professional: Professional? = null,
    val professionalLoaded: Boolean = false,
    val isOnlineNow: Boolean = false,
    val appointments: List<Appointment> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val activeRoute: ProDestination = ProDestination.SPLASH,
    val draft: ProRegistrationDraft = ProRegistrationDraft(),
    val otpPhoneSubmitted: String? = null,
    val otpDemoHint: String? = null,
    val errorMessage: String? = null,
    val toastMessage: String? = null,
) {
    val unreadNotificationsCount: Int
        get() = notifications.count { !it.read }

    val isApproved: Boolean
        get() = professional?.status == ProfessionalStatus.APPROVED
}

class ProViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context = application.applicationContext
    private val prefs = HomigoPrefs(context)
    private val api = HomigoApiClient()

    private val _state = MutableStateFlow(ProUiState())
    val state: StateFlow<ProUiState> = _state.asStateFlow()

    private var authListener: FirebaseAuth.AuthStateListener? = null
    private var settingsReg: ListenerRegistration? = null
    private var proReg: ListenerRegistration? = null
    private var apptsReg: ListenerRegistration? = null
    private var notifsReg: ListenerRegistration? = null
    private var reviewsReg: ListenerRegistration? = null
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
            prefs.languageFlow.collectLatest { lang -> _state.update { it.copy(language = lang) } }
        }
        viewModelScope.launch {
            prefs.proRegistrationDraftFlow.collectLatest { jsonStr ->
                if (!jsonStr.isNullOrBlank()) {
                    parseDraftJson(jsonStr)?.let { d -> _state.update { it.copy(draft = d) } }
                }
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
            HomigoConsole.warn("ProVM", "Firebase is not initialized locally because google-services.json is absent.")
            _state.update { it.copy(initialized = true, activeRoute = ProDestination.AUTH) }
        }
    }

    private fun attachAuthAndPublicListeners() {
        val auth = HomigoFirebase.authOrNull(context) ?: return
        val db = HomigoFirebase.firestoreOrNull(context) ?: return

        settingsReg = db.collection("settings").document("app")
            .addSnapshotListener { snap, _ ->
                _state.update { it.copy(settings = AppSettings.fromMap(snap?.data)) }
            }

        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            onAuthUserChanged(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        authListener = listener
    }

    private fun onAuthUserChanged(user: FirebaseUser?) {
        proReg?.remove()
        apptsReg?.remove()
        notifsReg?.remove()
        reviewsReg?.remove()

        if (user == null) {
            _state.update {
                it.copy(
                    initialized = true,
                    currentUid = null,
                    professional = null,
                    professionalLoaded = false,
                    appointments = emptyList(),
                    notifications = emptyList(),
                    reviews = emptyList(),
                    activeRoute = ProDestination.AUTH,
                )
            }
            return
        }

        val uid = user.uid
        _state.update { it.copy(initialized = true, currentUid = uid) }
        val db = HomigoFirebase.firestoreOrNull(context) ?: return

        proReg = db.collection("professionals").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.error("ProDoc", err)
                    _state.update { it.copy(professionalLoaded = true) }
                    return@addSnapshotListener
                }
                val pro = snap?.data?.let { Professional.fromMap(it, snap.id) }
                _state.update { current ->
                    val nextRoute = resolveProRoute(pro, current.activeRoute)
                    val syncedDraft = if (pro != null && (pro.status == ProfessionalStatus.DRAFT || pro.status == ProfessionalStatus.REJECTED) && pro.fullName.isNotBlank()) {
                        ProRegistrationDraft(
                            fullName = pro.fullName,
                            gender = pro.gender,
                            city = pro.city,
                            age = if (pro.age > 0) pro.age else 28,
                            email = pro.email.orEmpty(),
                            photoUrl = pro.photoUrl,
                            photoPublicId = pro.photoPublicId,
                            professionType = pro.professionType,
                            specialty = pro.specialty,
                            licenseNo = pro.licenseNo.orEmpty(),
                            experienceYears = pro.experienceYears,
                            workMode = pro.workMode,
                            feePKR = pro.feePKR?.toString().orEmpty(),
                            bio = pro.bio.orEmpty(),
                            documents = pro.documents,
                        )
                    } else {
                        current.draft
                    }
                    current.copy(
                        professional = pro,
                        professionalLoaded = true,
                        draft = syncedDraft,
                        activeRoute = nextRoute,
                    )
                }
            }

        apptsReg = db.collection("appointments")
            .whereEqualTo("professionalId", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    HomigoConsole.error("ProAppointments", err)
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { Appointment.fromMap(it, doc.id) } }
                    .sortedWith(compareBy<Appointment> { it.date }.thenBy { it.slotTime })
                _state.update { it.copy(appointments = list) }
            }

        notifsReg = db.collection("notifications")
            .whereEqualTo("toUid", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { AppNotification.fromMap(it, doc.id) } }
                _state.update { it.copy(notifications = list) }
            }

        reviewsReg = db.collection("reviews")
            .whereEqualTo("professionalId", uid)
            .limit(30)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents.orEmpty()
                    .mapNotNull { doc -> doc.data?.let { Review.fromMap(it, doc.id) } }
                _state.update { it.copy(reviews = list) }
            }

        val rtdb = HomigoFirebase.rtdbOrNull(context)
        if (rtdb != null) {
            val ref = rtdb.getReference("presence/$uid/online")
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    _state.update { it.copy(isOnlineNow = snapshot.getValue(Boolean::class.java) == true) }
                }

                override fun onCancelled(error: DatabaseError) {}
            }
            ref.addValueEventListener(listener)
            presenceListener = listener
        }
    }

    private fun resolveProRoute(pro: Professional?, current: ProDestination): ProDestination {
        if (pro == null || pro.status == ProfessionalStatus.DRAFT) {
            return ProDestination.REGISTRATION_WIZARD
        }
        return when (pro.status) {
            ProfessionalStatus.DRAFT -> ProDestination.REGISTRATION_WIZARD
            ProfessionalStatus.APPROVED -> {
                if (current == ProDestination.SPLASH ||
                    current == ProDestination.AUTH ||
                    current == ProDestination.REGISTRATION_WIZARD
                ) {
                    ProDestination.DASHBOARD
                } else {
                    current
                }
            }
            ProfessionalStatus.PENDING,
            ProfessionalStatus.REJECTED,
            ProfessionalStatus.SUSPENDED -> {
                when (current) {
                    ProDestination.PROFILE, ProDestination.NOTIFICATIONS, ProDestination.STATUS,
                    ProDestination.LOCKED_APPOINTMENTS, ProDestination.LOCKED_AVAILABILITY,
                    ProDestination.REGISTRATION_WIZARD -> current
                    else -> ProDestination.STATUS
                }
            }
            ProfessionalStatus.DELETED -> ProDestination.STATUS
        }
    }

    fun navigate(dest: ProDestination) {
        val approved = _state.value.isApproved
        val guarded = when {
            !approved && dest == ProDestination.APPOINTMENTS -> ProDestination.LOCKED_APPOINTMENTS
            !approved && dest == ProDestination.AVAILABILITY -> ProDestination.LOCKED_AVAILABILITY
            !approved && dest == ProDestination.DASHBOARD -> ProDestination.STATUS
            else -> dest
        }
        _state.update { it.copy(activeRoute = guarded, errorMessage = null) }
    }

    fun setLanguage(lang: LanguageCode) {
        viewModelScope.launch { prefs.setLanguage(lang) }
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
                val res = api.sendOtp(normalized, "professional")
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
                val res = api.verifyOtp(phone, code.trim(), "professional")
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
                    role = "professional",
                    fullName = fullName,
                    email = email.trim(),
                    authProvider = "password",
                )
                auth.currentUser?.getIdToken(true)?.await()
                _state.update { it.copy(authLoading = false) }
            } catch (t: Throwable) {
                HomigoConsole.error("ProEmailAuth", t)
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
                val token = auth.safeIdToken()
                api.syncSessionRole(
                    idToken = token,
                    role = "professional",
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
                HomigoConsole.error("ProGoogleAuth", t)
                _state.update { it.copy(authLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun updateDraft(transform: (ProRegistrationDraft) -> ProRegistrationDraft) {
        val next = transform(_state.value.draft)
        _state.update { it.copy(draft = next) }
        viewModelScope.launch {
            prefs.saveProRegistrationDraft(serializeDraft(next))
        }
    }

    fun uploadMedia(
        uri: Uri,
        purpose: String, // "photo" | "doc"
        docType: DocumentType? = null,
        onDone: (secureUrl: String, publicId: String) -> Unit,
    ) {
        val auth = HomigoFirebase.authOrNull(context) ?: return
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    ImageCompressionHelper.compressUriToTempFile(context, uri, prefix = "pro_$purpose")
                }
                val token = auth.safeIdToken()
                val signed = api.signUpload(token, purpose = purpose, docType = docType?.value)
                val res = api.uploadToCloudinary(file, signed)
                file.delete()
                _state.update { it.copy(actionLoading = false) }
                onDone(res.secureUrl, res.publicId)
            } catch (t: Throwable) {
                HomigoConsole.error("ProUpload", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, _state.value.language)) }
            }
        }
    }

    fun submitRegistration() {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val d = _state.value.draft
        val currentPro = _state.value.professional
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

        val feeInt = d.feePKR.trim().toIntOrNull()?.takeIf { it > 0 }
        val nextPro = (currentPro ?: Professional(id = uid)).copy(
            fullName = d.fullName.trim(),
            email = d.email.trim().takeIf { it.isNotEmpty() },
            gender = d.gender,
            city = d.city,
            age = d.age,
            photoUrl = d.photoUrl,
            photoPublicId = d.photoPublicId,
            professionType = d.professionType,
            specialty = d.specialty,
            licenseNo = d.licenseNo.trim().takeIf { it.isNotEmpty() },
            experienceYears = d.experienceYears,
            workMode = d.workMode,
            feePKR = feeInt,
            bio = d.bio.trim().takeIf { it.isNotEmpty() },
            documents = d.documents,
        )

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                val nextHistory = (currentPro?.statusHistory ?: emptyList()) + mapOf(
                    "status" to ProfessionalStatus.PENDING.value,
                    "at" to nowIso,
                    "by" to uid,
                )
                val map = nextPro.toProfileUpdateMap().toMutableMap()
                map["status"] = ProfessionalStatus.PENDING.value
                map["statusHistory"] = nextHistory
                map["updatedAt"] = FieldValue.serverTimestamp()
                db.collection("professionals").document(uid).update(map).await()
                prefs.saveProRegistrationDraft(null)
                _state.update { it.copy(actionLoading = false, activeRoute = ProDestination.STATUS) }
            } catch (t: Throwable) {
                HomigoConsole.error("SubmitProRegistration", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, it.language)) }
            }
        }
    }

    fun toggleAcceptingBookings(accepting: Boolean) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        viewModelScope.launch {
            runCatching {
                db.collection("professionals").document(uid).update(
                    mapOf("acceptingBookings" to accepting, "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
            }.onFailure { HomigoConsole.error("AcceptingBookings", it) }
        }
    }

    fun toggleOnlineStatus(online: Boolean) {
        val rtdb = HomigoFirebase.rtdbOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        viewModelScope.launch {
            runCatching {
                rtdb.getReference("presence/$uid").setValue(
                    mapOf("online" to online, "lastSeen" to ServerValue.TIMESTAMP),
                ).await()
            }.onFailure { HomigoConsole.warn("RTDB", "Presence toggle failed: ${it.message}") }
        }
    }

    fun updateAppointmentStatus(
        appt: Appointment,
        next: AppointmentStatus,
        reason: String? = null,
    ) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val auth = HomigoFirebase.authOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language

        val allowed = SlotUtils.canTransitionAppointment(
            current = appt.status,
            next = next,
            actorRole = UserRole.PROFESSIONAL,
            appointmentDateYmd = appt.date,
            allowEarlyComplete = _state.value.settings.allowEarlyComplete,
        )
        if (!allowed) {
            _state.update { it.copy(errorMessage = HomigoStrings.tr(lang, "early_complete_blocked")) }
            return
        }

        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val lockId = SlotUtils.slotLockId(appt.professionalId, appt.date, appt.slotTime)
        val shouldReleaseLock = next == AppointmentStatus.DECLINED || next == AppointmentStatus.CANCELLED

        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.runTransaction { tx ->
                    val apptRef = db.collection("appointments").document(appt.id)
                    val updates = mutableMapOf<String, Any?>(
                        "status" to next.value,
                        "statusHistory" to (appt.statusHistory + mapOf("status" to next.value, "at" to nowIso, "by" to uid, "reason" to reason)),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (next == AppointmentStatus.DECLINED && !reason.isNullOrBlank()) {
                        updates["declineReason"] = reason.trim()
                    }
                    if (next == AppointmentStatus.CANCELLED && !reason.isNullOrBlank()) {
                        updates["cancelReason"] = reason.trim()
                        updates["cancelledBy"] = uid
                    }
                    tx.update(apptRef, updates)
                    if (shouldReleaseLock) {
                        tx.delete(db.collection("slotLocks").document(lockId))
                    }
                    val notifType = when (next) {
                        AppointmentStatus.CONFIRMED -> "BOOKING_CONFIRMED"
                        AppointmentStatus.DECLINED -> "BOOKING_DECLINED"
                        AppointmentStatus.CANCELLED -> "BOOKING_CANCELLED"
                        else -> "REMINDER"
                    }
                    val notifTitle = when (next) {
                        AppointmentStatus.CONFIRMED -> mapOf("en" to "Appointment Confirmed", "ur" to "اپائنٹمنٹ کی تصدیق ہو گئی")
                        AppointmentStatus.DECLINED -> mapOf("en" to "Booking Declined", "ur" to "درخواست مسترد ہو گئی")
                        AppointmentStatus.CANCELLED -> mapOf("en" to "Appointment Cancelled", "ur" to "اپائنٹمنٹ منسوخ ہو گئی")
                        else -> mapOf("en" to "Visit Completed", "ur" to "وزٹ مکمل ہو گئی")
                    }
                    tx.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "toUid" to appt.patientId,
                            "toRole" to "patient",
                            "fromUid" to uid,
                            "type" to notifType,
                            "title" to notifTitle,
                            "body" to mapOf(
                                "en" to "${appt.professionalName} updated ${appt.date} ${appt.slotTime} to ${next.value}.",
                                "ur" to "${appt.professionalName} نے ${appt.date} ${appt.slotTime} کی حیثیت ${next.value} کر دی ہے۔",
                            ),
                            "refType" to "appointment",
                            "refId" to appt.id,
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    null
                }.await()

                val notifyEventName = when (next) {
                    AppointmentStatus.CONFIRMED -> "BOOKING_CONFIRMED"
                    AppointmentStatus.DECLINED -> "BOOKING_DECLINED"
                    AppointmentStatus.CANCELLED -> "BOOKING_CANCELLED"
                    else -> null
                }
                if (notifyEventName != null) {
                    runCatching { api.notifyEvent(auth.safeIdToken(), notifyEventName, appt.id) }
                }
                _state.update { it.copy(actionLoading = false) }
            } catch (t: Throwable) {
                HomigoConsole.error("ProUpdateAppt", t)
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun saveAvailability(schedule: AvailabilitySchedule) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                db.collection("professionals").document(uid).update(
                    mapOf("availability" to schedule.toMap(), "updatedAt" to FieldValue.serverTimestamp()),
                ).await()
                _state.update { it.copy(actionLoading = false, toastMessage = HomigoStrings.tr(lang, "avail_saved")) }
            } catch (t: Throwable) {
                _state.update { it.copy(actionLoading = false, errorMessage = ErrorMapper.localize(t, lang)) }
            }
        }
    }

    fun saveLiveProfile(updated: Professional) {
        val db = HomigoFirebase.firestoreOrNull(context) ?: return
        val uid = _state.value.currentUid ?: return
        val lang = _state.value.language
        viewModelScope.launch {
            _state.update { it.copy(actionLoading = true, errorMessage = null) }
            try {
                val map = updated.toProfileUpdateMap().toMutableMap()
                map["updatedAt"] = FieldValue.serverTimestamp()
                db.collection("professionals").document(uid).update(map).await()
                _state.update { it.copy(actionLoading = false, toastMessage = HomigoStrings.tr(lang, "profile_saved")) }
            } catch (t: Throwable) {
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
                unread.forEach { batch.update(db.collection("notifications").document(it.id), "read", true) }
                batch.commit().await()
            }
        }
    }

    fun signOut() {
        toggleOnlineStatus(false)
        HomigoFirebase.authOrNull(context)?.signOut()
        _state.update {
            it.copy(
                authLoading = false,
                actionLoading = false,
                currentUid = null,
                professional = null,
                otpPhoneSubmitted = null,
                activeRoute = ProDestination.AUTH,
            )
        }
    }

    private fun serializeDraft(d: ProRegistrationDraft): String = JSONObject().apply {
        put("fullName", d.fullName)
        put("gender", d.gender.value)
        put("city", d.city)
        put("age", d.age)
        put("email", d.email)
        put("photoUrl", d.photoUrl)
        put("photoPublicId", d.photoPublicId)
        put("professionType", d.professionType.value)
        put("specialty", d.specialty)
        put("licenseNo", d.licenseNo)
        put("experienceYears", d.experienceYears)
        put("workMode", d.workMode.value)
        put("feePKR", d.feePKR)
        put("bio", d.bio)
    }.toString()

    private fun parseDraftJson(raw: String): ProRegistrationDraft? = runCatching {
        val j = JSONObject(raw)
        ProRegistrationDraft(
            fullName = j.optString("fullName"),
            gender = Gender.fromString(j.optString("gender")),
            city = j.optString("city").ifBlank { "Lahore" },
            age = j.optInt("age", 28),
            email = j.optString("email"),
            photoUrl = j.optString("photoUrl"),
            photoPublicId = j.optString("photoPublicId"),
            professionType = ProfessionType.fromString(j.optString("professionType")),
            specialty = j.optString("specialty").ifBlank { "General Physician" },
            licenseNo = j.optString("licenseNo"),
            experienceYears = j.optInt("experienceYears", 3),
            workMode = WorkMode.fromString(j.optString("workMode")),
            feePKR = j.optString("feePKR", "2000"),
            bio = j.optString("bio"),
        )
    }.getOrNull()

    override fun onCleared() {
        super.onCleared()
        authListener?.let { HomigoFirebase.authOrNull(context)?.removeAuthStateListener(it) }
        settingsReg?.remove()
        proReg?.remove()
        apptsReg?.remove()
        notifsReg?.remove()
        reviewsReg?.remove()
    }
}
