package pk.homigocare.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.homigocare.core.models.AppointmentStatus
import pk.homigocare.core.models.AvailabilitySchedule
import pk.homigocare.core.models.UserRole
import pk.homigocare.core.utils.KarachiDateParts
import pk.homigocare.core.utils.PhoneUtils
import pk.homigocare.core.utils.SlotUtils

class PhoneAndSlotUtilsTest {

    @Test
    fun normalizePkPhone_acceptsStandardPakistaniFormats() {
        assertEquals("+923001234567", PhoneUtils.normalizePkPhone("0300-1234567"))
        assertEquals("+923001234567", PhoneUtils.normalizePkPhone("03001234567"))
        assertEquals("+923001234567", PhoneUtils.normalizePkPhone("+923001234567"))
        assertEquals("+923001234567", PhoneUtils.normalizePkPhone("923001234567"))
        assertEquals("0300-1234567", PhoneUtils.toDisplay("+923001234567"))
        assertNull(PhoneUtils.normalizePkPhone("0421234567"))
        assertNull(PhoneUtils.normalizePkPhone("12345"))
    }

    @Test
    fun slotLockId_matchesFirestoreRulesFormat() {
        assertEquals(
            "pro_3017654321_20261215_1430",
            SlotUtils.slotLockId("pro_3017654321", "2026-12-15", "14:30"),
        )
    }

    @Test
    fun availableSlotsForDate_filtersPastLockedAndOffDates() {
        val schedule = AvailabilitySchedule(
            days = listOf(1, 2, 3, 4, 5, 6),
            startTime = "10:00",
            endTime = "12:00",
            slotMinutes = 30,
            offDates = listOf("2026-12-16"),
        )
        val nowKarachi = KarachiDateParts(
            year = 2026,
            month = 12,
            dayOfMonth = 15,
            hour = 10,
            minute = 15,
            weekdayIso = 2,
        )
        // Cutoff is 10:45 -> 10:00 and 10:30 excluded; 11:00 locked -> only 11:30 free
        val slots = SlotUtils.availableSlotsForDate(
            schedule = schedule,
            dateYmd = "2026-12-15",
            weekdayIso = 2,
            lockedSlotTimes = setOf("11:00"),
            nowKarachi = nowKarachi,
        )
        assertEquals(listOf("11:30"), slots)
        assertTrue(SlotUtils.availableSlotsForDate(schedule, "2026-12-16", 3, emptySet(), nowKarachi).isEmpty())
    }

    @Test
    fun appointmentTransitions_enforceRoleAndEarlyCompleteRules() {
        val nowKarachi = KarachiDateParts(2026, 12, 15, 11, 0, 2)
        assertFalse(
            SlotUtils.canTransitionAppointment(
                current = AppointmentStatus.CONFIRMED,
                next = AppointmentStatus.COMPLETED,
                actorRole = UserRole.PROFESSIONAL,
                appointmentDateYmd = "2026-12-20",
                allowEarlyComplete = false,
                nowKarachi = nowKarachi,
            ),
        )
        assertTrue(
            SlotUtils.canTransitionAppointment(
                current = AppointmentStatus.CONFIRMED,
                next = AppointmentStatus.COMPLETED,
                actorRole = UserRole.PROFESSIONAL,
                appointmentDateYmd = "2026-12-20",
                allowEarlyComplete = true,
                nowKarachi = nowKarachi,
            ),
        )
        assertEquals(4.5, SlotUtils.nextAverageRating(4.0, 1, 5), 0.001)
    }
}
