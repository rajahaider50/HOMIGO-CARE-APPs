package pk.homigocare.core.models

import com.google.firebase.Timestamp

enum class LanguageCode(val code: String) {
    EN("en"),
    UR("ur");

    companion object {
        fun fromString(value: String?): LanguageCode =
            if (value?.lowercase() == "ur") UR else EN
    }
}

enum class Gender(val value: String) {
    MALE("MALE"),
    FEMALE("FEMALE"),
    OTHER("OTHER");

    companion object {
        fun fromString(value: String?): Gender = when (value?.uppercase()) {
            "FEMALE" -> FEMALE
            "OTHER" -> OTHER
            else -> MALE
        }
    }
}

enum class UserRole(val value: String) {
    PATIENT("patient"),
    PROFESSIONAL("professional"),
    ADMIN("admin");

    companion object {
        fun fromString(value: String?): UserRole = when (value?.lowercase()) {
            "professional" -> PROFESSIONAL
            "admin" -> ADMIN
            else -> PATIENT
        }
    }
}

enum class PatientStatus(val value: String) {
    ACTIVE("ACTIVE"),
    SUSPENDED("SUSPENDED"),
    DELETED("DELETED");

    companion object {
        fun fromString(value: String?): PatientStatus = when (value?.uppercase()) {
            "SUSPENDED" -> SUSPENDED
            "DELETED" -> DELETED
            else -> ACTIVE
        }
    }
}

enum class ProfessionalStatus(val value: String) {
    DRAFT("DRAFT"),
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    SUSPENDED("SUSPENDED"),
    DELETED("DELETED");

    companion object {
        fun fromString(value: String?): ProfessionalStatus = when (value?.uppercase()) {
            "DRAFT" -> DRAFT
            "APPROVED" -> APPROVED
            "REJECTED" -> REJECTED
            "SUSPENDED" -> SUSPENDED
            "DELETED" -> DELETED
            else -> PENDING
        }
    }
}

enum class ProfessionType(val value: String, val labelEn: String, val labelUr: String) {
    DOCTOR("DOCTOR", "Doctor", "ڈاکٹر"),
    NURSE("NURSE", "Nurse", "نرس"),
    PHYSIOTHERAPIST("PHYSIOTHERAPIST", "Physiotherapist", "فزیوتھراپسٹ"),
    MIDWIFE("MIDWIFE", "Midwife", "دایہ / مڈوائف"),
    HOME_CARE_ASSISTANT("HOME_CARE_ASSISTANT", "Home Care Assistant", "ہوم کیئر اسسٹنٹ"),
    OTHER("OTHER", "Other", "دیگر");

    fun label(lang: LanguageCode): String = if (lang == LanguageCode.UR) labelUr else labelEn

    companion object {
        fun fromString(value: String?): ProfessionType = when (value?.uppercase()) {
            "NURSE" -> NURSE
            "PHYSIOTHERAPIST" -> PHYSIOTHERAPIST
            "MIDWIFE" -> MIDWIFE
            "HOME_CARE_ASSISTANT" -> HOME_CARE_ASSISTANT
            "OTHER" -> OTHER
            else -> DOCTOR
        }
    }
}

enum class WorkMode(val value: String) {
    HOME("HOME"),
    CLINIC("CLINIC"),
    BOTH("BOTH");

    companion object {
        fun fromString(value: String?): WorkMode = when (value?.uppercase()) {
            "CLINIC" -> CLINIC
            "BOTH" -> BOTH
            else -> HOME
        }
    }
}

enum class DocumentType(val value: String) {
    CNIC("CNIC"),
    LICENSE("LICENSE"),
    DEGREE("DEGREE");

    companion object {
        fun fromString(value: String?): DocumentType = when (value?.uppercase()) {
            "LICENSE" -> LICENSE
            "DEGREE" -> DEGREE
            else -> CNIC
        }
    }
}

enum class AppointmentStatus(val value: String) {
    PENDING("PENDING"),
    CONFIRMED("CONFIRMED"),
    DECLINED("DECLINED"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromString(value: String?): AppointmentStatus = when (value?.uppercase()) {
            "CONFIRMED" -> CONFIRMED
            "DECLINED" -> DECLINED
            "COMPLETED" -> COMPLETED
            "CANCELLED" -> CANCELLED
            else -> PENDING
        }
    }
}

enum class ForWhom(val value: String) {
    SELF("SELF"),
    FAMILY("FAMILY");

    companion object {
        fun fromString(value: String?): ForWhom =
            if (value?.uppercase() == "FAMILY") FAMILY else SELF
    }
}

enum class NotificationType(val value: String) {
    BOOKING_CONFIRMED("BOOKING_CONFIRMED"),
    BOOKING_DECLINED("BOOKING_DECLINED"),
    BOOKING_CANCELLED("BOOKING_CANCELLED"),
    REMINDER("REMINDER"),
    PRO_APPROVED("PRO_APPROVED"),
    PRO_REJECTED("PRO_REJECTED"),
    PRO_SUSPENDED("PRO_SUSPENDED"),
    NEW_REQUEST("NEW_REQUEST"),
    PRO_UNAVAILABLE("PRO_UNAVAILABLE");

    companion object {
        fun fromString(value: String?): NotificationType = when (value?.uppercase()) {
            "BOOKING_CONFIRMED" -> BOOKING_CONFIRMED
            "BOOKING_DECLINED" -> BOOKING_DECLINED
            "BOOKING_CANCELLED" -> BOOKING_CANCELLED
            "REMINDER" -> REMINDER
            "PRO_APPROVED" -> PRO_APPROVED
            "PRO_REJECTED" -> PRO_REJECTED
            "PRO_SUSPENDED" -> PRO_SUSPENDED
            "PRO_UNAVAILABLE" -> PRO_UNAVAILABLE
            else -> NEW_REQUEST
        }
    }
}

object HomigoConstants {
    val cities: List<String> = listOf("Lahore", "Karachi", "Islamabad", "Rawalpindi")

    val specialtiesByType: Map<ProfessionType, List<String>> = mapOf(
        ProfessionType.DOCTOR to listOf(
            "General Physician",
            "Pediatrician",
            "Cardiologist",
            "Dermatologist",
            "Gynecologist",
            "Orthopedic",
        ),
        ProfessionType.NURSE to listOf(
            "General Nurse",
            "Home Care Nurse",
            "ICU Nurse",
            "Elderly Care Nurse",
        ),
        ProfessionType.PHYSIOTHERAPIST to listOf(
            "Sports Physio",
            "Neuro Physio",
            "Ortho Physio",
            "Geriatric Physio",
        ),
        ProfessionType.MIDWIFE to listOf("Midwife"),
        ProfessionType.HOME_CARE_ASSISTANT to listOf("Home Care Assistant"),
        ProfessionType.OTHER to listOf("Lab Assistant"),
    )

    val demoPhones: List<String> = listOf("0300-1234567", "0301-7654321", "0302-1112223")

    val declineReasons: List<String> = listOf(
        "Schedule conflict at this time",
        "Outside current service area",
        "Slot no longer available",
        "Unable to take new visits right now",
        "Other",
    )

    val cancelReasons: List<String> = listOf(
        "Personal emergency",
        "Schedule changed",
        "Patient requested cancellation",
        "Unable to travel to location",
        "Other",
    )

    const val DEFAULT_DISCLAIMER_EN =
        "HOMIGO CARE is a school prototype for a pitching competition. It is NOT a real medical service and does NOT provide real medical advice. For real health issues, please consult a licensed doctor."
    const val DEFAULT_DISCLAIMER_UR =
        "ہوم گو کیئر ایک اسکول پروٹوٹائپ ہے جو پچنگ مقابلے کے لیے بنایا گیا ہے۔ یہ کوئی حقیقی طبی سروس نہیں ہے اور حقیقی طبی مشورہ فراہم نہیں کرتا۔ صحت کے حقیقی مسائل کے لیے براہِ کرم مستند ڈاکٹر سے رجوع کریں۔"
}

data class LocalizedText(
    val en: String = "",
    val ur: String = "",
) {
    fun resolve(lang: LanguageCode): String =
        if (lang == LanguageCode.UR && ur.isNotBlank()) ur else en

    fun toMap(): Map<String, Any> = mapOf("en" to en, "ur" to ur)

    companion object {
        fun fromMap(
            map: Map<*, *>?,
            fallbackEn: String = "",
            fallbackUr: String = "",
        ): LocalizedText = LocalizedText(
            en = (map?.get("en") as? String) ?: fallbackEn,
            ur = (map?.get("ur") as? String) ?: fallbackUr,
        )
    }
}

data class EmergencyContact(
    val name: String = "",
    val phone: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf("name" to name, "phone" to phone)

    companion object {
        fun fromMap(map: Map<*, *>?): EmergencyContact = EmergencyContact(
            name = (map?.get("name") as? String).orEmpty(),
            phone = (map?.get("phone") as? String).orEmpty(),
        )
    }
}

data class AppSettings(
    val demoMode: Boolean = true,
    val demoPhones: List<String> = HomigoConstants.demoPhones,
    val allowEarlyComplete: Boolean = true,
    val defaultLanguage: LanguageCode = LanguageCode.EN,
    val disclaimer: LocalizedText = LocalizedText(
        en = HomigoConstants.DEFAULT_DISCLAIMER_EN,
        ur = HomigoConstants.DEFAULT_DISCLAIMER_UR,
    ),
    val emergencyNumber: String = "1122",
    val maintenanceMessage: String? = null,
    val notifyEmail: Boolean = true,
    val notifyWhatsapp: Boolean = false,
) {
    companion object {
        fun fromMap(map: Map<*, *>?): AppSettings {
            if (map == null) return AppSettings()
            val rawPhones = (map["demoPhones"] as? List<*>)?.mapNotNull { it?.toString() }
            return AppSettings(
                demoMode = map["demoMode"] != false,
                demoPhones = rawPhones ?: HomigoConstants.demoPhones,
                allowEarlyComplete = map["allowEarlyComplete"] == true,
                defaultLanguage = LanguageCode.fromString(map["defaultLanguage"] as? String),
                disclaimer = LocalizedText.fromMap(
                    map["disclaimer"] as? Map<*, *>,
                    fallbackEn = HomigoConstants.DEFAULT_DISCLAIMER_EN,
                    fallbackUr = HomigoConstants.DEFAULT_DISCLAIMER_UR,
                ),
                emergencyNumber = (map["emergencyNumber"] as? String)?.takeIf { it.isNotBlank() } ?: "1122",
                maintenanceMessage = (map["maintenanceMessage"] as? String)?.takeIf { it.isNotBlank() },
                notifyEmail = map["notifyEmail"] != false,
                notifyWhatsapp = map["notifyWhatsapp"] == true,
            )
        }
    }
}

data class PatientConsents(
    val terms: Boolean = false,
    val privacy: Boolean = false,
    val at: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf("terms" to terms, "privacy" to privacy, "at" to at)

    companion object {
        fun fromMap(map: Map<*, *>?): PatientConsents? {
            if (map == null) return null
            return PatientConsents(
                terms = map["terms"] == true,
                privacy = map["privacy"] == true,
                at = (map["at"] as? String).orEmpty(),
            )
        }
    }
}

data class Patient(
    val id: String = "",
    val fullName: String = "",
    val age: Int = 0,
    val gender: Gender = Gender.MALE,
    val city: String = "Lahore",
    val phone: String = "",
    val email: String? = null,
    val medicalNotes: String? = null,
    val emergencyContact: EmergencyContact? = null,
    val avatarUrl: String? = null,
    val avatarStyle: String? = null,
    val languagePref: LanguageCode = LanguageCode.EN,
    val consents: PatientConsents? = null,
    val status: PatientStatus = PatientStatus.ACTIVE,
    val totalBookings: Int = 0,
    val isDemo: Boolean = false,
) {
    fun toProfileMap(): Map<String, Any?> = buildMap {
        put("fullName", fullName.trim())
        put("age", age)
        put("gender", gender.value)
        put("city", city)
        put("medicalNotes", medicalNotes?.trim()?.takeIf { it.isNotEmpty() })
        val ec = emergencyContact
        put(
            "emergencyContact",
            if (ec != null && ec.name.isNotBlank() && ec.phone.isNotBlank()) ec.toMap() else null,
        )
        put("avatarUrl", avatarUrl)
        put("avatarStyle", avatarStyle)
        put("languagePref", languagePref.code)
        if (consents != null) {
            put("consents", consents.toMap())
        }
    }

    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): Patient = Patient(
            id = (map["id"] as? String) ?: docId,
            fullName = (map["fullName"] as? String).orEmpty(),
            age = (map["age"] as? Number)?.toInt() ?: 0,
            gender = Gender.fromString(map["gender"] as? String),
            city = (map["city"] as? String)?.takeIf { it.isNotBlank() } ?: "Lahore",
            phone = (map["phone"] as? String).orEmpty(),
            email = map["email"] as? String,
            medicalNotes = map["medicalNotes"] as? String,
            emergencyContact = (map["emergencyContact"] as? Map<*, *>)?.let { EmergencyContact.fromMap(it) },
            avatarUrl = map["avatarUrl"] as? String,
            avatarStyle = map["avatarStyle"] as? String,
            languagePref = LanguageCode.fromString(map["languagePref"] as? String),
            consents = PatientConsents.fromMap(map["consents"] as? Map<*, *>),
            status = PatientStatus.fromString(map["status"] as? String),
            totalBookings = (map["totalBookings"] as? Number)?.toInt() ?: 0,
            isDemo = map["isDemo"] == true,
        )
    }
}

data class FamilyMember(
    val id: String = "",
    val name: String = "",
    val relation: String = "",
    val age: Int = 0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "relation" to relation.trim(),
        "age" to age,
    )

    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): FamilyMember = FamilyMember(
            id = (map["id"] as? String) ?: docId,
            name = (map["name"] as? String).orEmpty(),
            relation = (map["relation"] as? String).orEmpty(),
            age = (map["age"] as? Number)?.toInt() ?: 0,
        )
    }
}

data class AvailabilitySchedule(
    val days: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    val startTime: String = "10:00",
    val endTime: String = "18:00",
    val slotMinutes: Int = 30,
    val offDates: List<String> = emptyList(),
) {
    fun toMap(): Map<String, Any> = mapOf(
        "days" to days,
        "startTime" to startTime,
        "endTime" to endTime,
        "slotMinutes" to slotMinutes,
        "offDates" to offDates,
    )

    companion object {
        fun fromMap(map: Map<*, *>?): AvailabilitySchedule {
            if (map == null) return AvailabilitySchedule()
            val rawDays = (map["days"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }
            val rawOff = (map["offDates"] as? List<*>)?.mapNotNull { it?.toString() }
            val slot = (map["slotMinutes"] as? Number)?.toInt() ?: 30
            return AvailabilitySchedule(
                days = rawDays ?: listOf(1, 2, 3, 4, 5, 6),
                startTime = (map["startTime"] as? String) ?: "10:00",
                endTime = (map["endTime"] as? String) ?: "18:00",
                slotMinutes = if (slot in listOf(15, 30, 45, 60)) slot else 30,
                offDates = rawOff ?: emptyList(),
            )
        }
    }
}

data class ProfessionalDocument(
    val type: DocumentType = DocumentType.CNIC,
    val fileName: String = "",
    val publicId: String = "",
    val uploadedAt: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "type" to type.value,
        "fileName" to fileName,
        "publicId" to publicId,
        "uploadedAt" to uploadedAt,
    )

    companion object {
        fun fromMap(map: Map<*, *>): ProfessionalDocument = ProfessionalDocument(
            type = DocumentType.fromString(map["type"] as? String),
            fileName = (map["fileName"] as? String).orEmpty(),
            publicId = (map["publicId"] as? String).orEmpty(),
            uploadedAt = (map["uploadedAt"] as? String).orEmpty(),
        )
    }
}

data class Professional(
    val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String? = null,
    val gender: Gender = Gender.FEMALE,
    val city: String = "Lahore",
    val age: Int = 0,
    val photoUrl: String = "",
    val photoPublicId: String = "",
    val professionType: ProfessionType = ProfessionType.DOCTOR,
    val specialty: String = "General Physician",
    val licenseNo: String? = null,
    val experienceYears: Int = 0,
    val workMode: WorkMode = WorkMode.HOME,
    val feePKR: Int? = null,
    val bio: String? = null,
    val availability: AvailabilitySchedule = AvailabilitySchedule(),
    val acceptingBookings: Boolean = true,
    val documents: List<ProfessionalDocument> = emptyList(),
    val status: ProfessionalStatus = ProfessionalStatus.PENDING,
    val rejectionReason: String? = null,
    val suspendReason: String? = null,
    val statusHistory: List<Map<String, Any?>> = emptyList(),
    val avgRating: Double = 0.0,
    val totalRatings: Int = 0,
    val searchName: String = "",
    val isDemo: Boolean = false,
) {
    fun toProfileUpdateMap(): Map<String, Any?> = mapOf(
        "fullName" to fullName.trim(),
        "email" to email?.trim()?.takeIf { it.isNotEmpty() },
        "gender" to gender.value,
        "city" to city,
        "age" to age,
        "photoUrl" to photoUrl,
        "photoPublicId" to photoPublicId,
        "professionType" to professionType.value,
        "specialty" to specialty,
        "licenseNo" to licenseNo?.trim()?.takeIf { it.isNotEmpty() },
        "experienceYears" to experienceYears,
        "workMode" to workMode.value,
        "feePKR" to feePKR,
        "bio" to bio?.trim()?.takeIf { it.isNotEmpty() },
        "availability" to availability.toMap(),
        "acceptingBookings" to acceptingBookings,
        "documents" to documents.map { it.toMap() },
        "searchName" to fullName.trim().lowercase(),
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>, docId: String = ""): Professional {
            val rawDocs = (map["documents"] as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
            val rawHist = (map["statusHistory"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
            return Professional(
                id = (map["id"] as? String) ?: docId,
                fullName = (map["fullName"] as? String).orEmpty(),
                phone = (map["phone"] as? String).orEmpty(),
                email = map["email"] as? String,
                gender = Gender.fromString(map["gender"] as? String),
                city = (map["city"] as? String)?.takeIf { it.isNotBlank() } ?: "Lahore",
                age = (map["age"] as? Number)?.toInt() ?: 0,
                photoUrl = (map["photoUrl"] as? String).orEmpty(),
                photoPublicId = (map["photoPublicId"] as? String).orEmpty(),
                professionType = ProfessionType.fromString(map["professionType"] as? String),
                specialty = (map["specialty"] as? String)?.takeIf { it.isNotBlank() } ?: "General Physician",
                licenseNo = map["licenseNo"] as? String,
                experienceYears = (map["experienceYears"] as? Number)?.toInt() ?: 0,
                workMode = WorkMode.fromString(map["workMode"] as? String),
                feePKR = (map["feePKR"] as? Number)?.toInt(),
                bio = map["bio"] as? String,
                availability = AvailabilitySchedule.fromMap(map["availability"] as? Map<*, *>),
                acceptingBookings = map["acceptingBookings"] != false,
                documents = rawDocs.map { ProfessionalDocument.fromMap(it) },
                status = ProfessionalStatus.fromString(map["status"] as? String),
                rejectionReason = map["rejectionReason"] as? String,
                suspendReason = map["suspendReason"] as? String,
                statusHistory = rawHist,
                avgRating = (map["avgRating"] as? Number)?.toDouble() ?: 0.0,
                totalRatings = (map["totalRatings"] as? Number)?.toInt() ?: 0,
                searchName = (map["searchName"] as? String).orEmpty(),
                isDemo = map["isDemo"] == true,
            )
        }
    }
}

data class AppointmentRating(
    val stars: Int = 0,
    val comment: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf("stars" to stars, "comment" to comment)

    companion object {
        fun fromMap(map: Map<*, *>): AppointmentRating = AppointmentRating(
            stars = (map["stars"] as? Number)?.toInt() ?: 0,
            comment = (map["comment"] as? String).orEmpty(),
        )
    }
}

data class Appointment(
    val id: String = "",
    val bookingId: String = "",
    val patientId: String = "",
    val patientName: String = "Patient",
    val patientAge: Int? = null,
    val patientGender: Gender? = null,
    val medicalNotes: String? = null,
    val professionalId: String = "",
    val professionalName: String = "",
    val specialty: String = "",
    val forWhom: ForWhom = ForWhom.SELF,
    val familyName: String? = null,
    val date: String = "",
    val slotTime: String = "",
    val notes: String? = null,
    val status: AppointmentStatus = AppointmentStatus.PENDING,
    val cancelReason: String? = null,
    val declineReason: String? = null,
    val cancelledBy: String? = null,
    val proUnavailable: Boolean = false,
    val rating: AppointmentRating? = null,
    val feePKR: Int? = null,
    val statusHistory: List<Map<String, Any?>> = emptyList(),
    val isDemo: Boolean = false,
) {
    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>, docId: String = ""): Appointment {
            val rawHist = (map["statusHistory"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
            return Appointment(
                id = (map["id"] as? String) ?: docId,
                bookingId = (map["bookingId"] as? String).orEmpty(),
                patientId = (map["patientId"] as? String).orEmpty(),
                patientName = (map["patientName"] as? String)?.takeIf { it.isNotBlank() } ?: "Patient",
                patientAge = (map["patientAge"] as? Number)?.toInt(),
                patientGender = (map["patientGender"] as? String)?.let { Gender.fromString(it) },
                medicalNotes = map["medicalNotes"] as? String,
                professionalId = (map["professionalId"] as? String).orEmpty(),
                professionalName = (map["professionalName"] as? String).orEmpty(),
                specialty = (map["specialty"] as? String).orEmpty(),
                forWhom = ForWhom.fromString(map["forWhom"] as? String),
                familyName = map["familyName"] as? String,
                date = (map["date"] as? String).orEmpty(),
                slotTime = (map["slotTime"] as? String).orEmpty(),
                notes = map["notes"] as? String,
                status = AppointmentStatus.fromString(map["status"] as? String),
                cancelReason = map["cancelReason"] as? String,
                declineReason = map["declineReason"] as? String,
                cancelledBy = map["cancelledBy"] as? String,
                proUnavailable = map["proUnavailable"] == true,
                rating = (map["rating"] as? Map<*, *>)?.let { AppointmentRating.fromMap(it) },
                feePKR = (map["feePKR"] as? Number)?.toInt(),
                statusHistory = rawHist,
                isDemo = map["isDemo"] == true,
            )
        }
    }
}

data class Review(
    val id: String = "",
    val appointmentId: String = "",
    val patientId: String = "",
    val patientName: String = "Patient",
    val professionalId: String = "",
    val stars: Int = 5,
    val comment: String = "",
    val isDemo: Boolean = false,
) {
    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): Review = Review(
            id = (map["id"] as? String) ?: docId,
            appointmentId = (map["appointmentId"] as? String).orEmpty(),
            patientId = (map["patientId"] as? String).orEmpty(),
            patientName = (map["patientName"] as? String)?.takeIf { it.isNotBlank() } ?: "Patient",
            professionalId = (map["professionalId"] as? String).orEmpty(),
            stars = (map["stars"] as? Number)?.toInt() ?: 5,
            comment = (map["comment"] as? String).orEmpty(),
            isDemo = map["isDemo"] == true,
        )
    }
}

data class AppNotification(
    val id: String = "",
    val toUid: String = "",
    val toRole: UserRole = UserRole.PATIENT,
    val fromUid: String = "",
    val type: NotificationType = NotificationType.NEW_REQUEST,
    val title: LocalizedText = LocalizedText(),
    val body: LocalizedText = LocalizedText(),
    val refType: String = "appointment",
    val refId: String = "",
    val read: Boolean = false,
    val createdAtMs: Long? = null,
) {
    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): AppNotification {
            val ts = map["createdAt"] as? Timestamp
            return AppNotification(
                id = (map["id"] as? String) ?: docId,
                toUid = (map["toUid"] as? String).orEmpty(),
                toRole = UserRole.fromString(map["toRole"] as? String),
                fromUid = (map["fromUid"] as? String).orEmpty(),
                type = NotificationType.fromString(map["type"] as? String),
                title = LocalizedText.fromMap(map["title"] as? Map<*, *>),
                body = LocalizedText.fromMap(map["body"] as? Map<*, *>),
                refType = (map["refType"] as? String) ?: "appointment",
                refId = (map["refId"] as? String).orEmpty(),
                read = map["read"] == true,
                createdAtMs = ts?.toDate()?.time,
            )
        }
    }
}
