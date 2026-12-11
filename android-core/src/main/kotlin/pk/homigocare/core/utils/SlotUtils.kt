package pk.homigocare.core.utils

import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.AvailabilitySchedule
import pk.homigocare.core.models.UserRole
import java.security.SecureRandom
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

data class KarachiDateParts(
    val year: Int,
    val month: Int, // 1..12
    val dayOfMonth: Int,
    val hour: Int,
    val minute: Int,
    val weekdayIso: Int, // 1=Mon .. 7=Sun
) {
    val ymd: String
        get() = "%04d-%02d-%02d".format(year, month, dayOfMonth)
}

/**
 * Deterministic slot generation, Asia/Karachi UTC+5 checks, booking IDs, and rating math.
 */
object SlotUtils {
    private val karachiTz: TimeZone = TimeZone.getTimeZone("GMT+05:00")
    private val rng = SecureRandom()

    fun karachiNow(utcMillis: Long = System.currentTimeMillis()): KarachiDateParts {
        val cal = Calendar.getInstance(karachiTz).apply { timeInMillis = utcMillis }
        val calDow = cal.get(Calendar.DAY_OF_WEEK)
        val isoDow = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
        return KarachiDateParts(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            weekdayIso = isoDow,
        )
    }

    fun next14Days(utcMillis: Long = System.currentTimeMillis()): List<KarachiDateParts> {
        val cal = Calendar.getInstance(karachiTz).apply {
            timeInMillis = utcMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (0 until 14).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val calDow = dayCal.get(Calendar.DAY_OF_WEEK)
            val isoDow = if (calDow == Calendar.SUNDAY) 7 else calDow - 1
            KarachiDateParts(
                year = dayCal.get(Calendar.YEAR),
                month = dayCal.get(Calendar.MONTH) + 1,
                dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH),
                hour = 0,
                minute = 0,
                weekdayIso = isoDow,
            )
        }
    }

    fun parseHmToMinutes(hm: String): Int? {
        val parts = hm.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatHm(totalMinutes: Int): String {
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return "%02d:%02d".format(h, m)
    }

    fun slotLockId(professionalId: String, dateYmd: String, slotHm: String): String =
        "${professionalId}_${dateYmd.replace("-", "")}_${slotHm.replace(":", "")}"

    fun generateDaySlots(schedule: AvailabilitySchedule): List<String> {
        val startMin = parseHmToMinutes(schedule.startTime) ?: return emptyList()
        val endMin = parseHmToMinutes(schedule.endTime) ?: return emptyList()
        if (endMin <= startMin) return emptyList()
        val step = if (schedule.slotMinutes > 0) schedule.slotMinutes else 30
        val out = mutableListOf<String>()
        var t = startMin
        while (t + step <= endMin) {
            out.add(formatHm(t))
            t += step
        }
        return out
    }

    fun isSlotInPastKarachi(
        dateYmd: String,
        slotHm: String,
        nowKarachi: KarachiDateParts = karachiNow(),
    ): Boolean {
        val today = nowKarachi.ymd
        val cmp = dateYmd.compareTo(today)
        if (cmp < 0) return true
        if (cmp > 0) return false
        val slotMin = parseHmToMinutes(slotHm) ?: return true
        val cutoffMin = nowKarachi.hour * 60 + nowKarachi.minute + 30
        return slotMin <= cutoffMin
    }

    fun availableSlotsForDate(
        schedule: AvailabilitySchedule,
        dateYmd: String,
        weekdayIso: Int,
        lockedSlotTimes: Set<String> = emptySet(),
        nowKarachi: KarachiDateParts = karachiNow(),
    ): List<String> {
        if (!schedule.days.contains(weekdayIso)) return emptyList()
        if (schedule.offDates.contains(dateYmd)) return emptyList()
        return generateDaySlots(schedule).filter { slot ->
            !lockedSlotTimes.contains(slot) && !isSlotInPastKarachi(dateYmd, slot, nowKarachi)
        }
    }

    fun canTransitionAppointment(
        current: AppointmentStatus,
        next: AppointmentStatus,
        actorRole: UserRole,
        appointmentDateYmd: String? = null,
        allowEarlyComplete: Boolean = false,
        nowKarachi: KarachiDateParts = karachiNow(),
    ): Boolean {
        if (actorRole == UserRole.ADMIN) {
            return (current == AppointmentStatus.PENDING || current == AppointmentStatus.CONFIRMED) &&
                next == AppointmentStatus.CANCELLED
        }
        if (actorRole == UserRole.PROFESSIONAL) {
            if (current == AppointmentStatus.PENDING &&
                (next == AppointmentStatus.CONFIRMED || next == AppointmentStatus.DECLINED)
            ) {
                return true
            }
            if ((current == AppointmentStatus.PENDING || current == AppointmentStatus.CONFIRMED) &&
                next == AppointmentStatus.CANCELLED
            ) {
                return true
            }
            if (current == AppointmentStatus.CONFIRMED && next == AppointmentStatus.COMPLETED) {
                if (allowEarlyComplete) return true
                if (appointmentDateYmd == null) return false
                return appointmentDateYmd <= nowKarachi.ymd
            }
            return false
        }
        if (actorRole == UserRole.PATIENT) {
            return (current == AppointmentStatus.PENDING || current == AppointmentStatus.CONFIRMED) &&
                (next == AppointmentStatus.CANCELLED || next == AppointmentStatus.PENDING)
        }
        return false
    }

    fun nextAverageRating(currentAvg: Double, currentCount: Int, stars: Int): Double {
        val raw = (currentAvg * currentCount + stars) / (currentCount + 1)
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun generateBookingId(nowKarachi: KarachiDateParts = karachiNow()): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val yy = "%02d".format(nowKarachi.year % 100)
        val mm = "%02d".format(nowKarachi.month)
        val dd = "%02d".format(nowKarachi.dayOfMonth)
        val suffix = buildString(4) {
            repeat(4) { append(chars[rng.nextInt(chars.length)]) }
        }
        return "HC-$yy$mm$dd-$suffix"
    }

    fun appointmentStartMillisKarachi(dateYmd: String, slotHm: String): Long? {
        val parts = dateYmd.split("-")
        val slotMin = parseHmToMinutes(slotHm) ?: return null
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(karachiTz).apply {
            set(y, m - 1, d, slotMin / 60, slotMin % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
