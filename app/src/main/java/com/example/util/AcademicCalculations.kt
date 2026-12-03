package com.example.util

import com.example.model.AttendanceRecord
import com.example.model.TimetableSlot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class GradingScale(
    val aPlusMin: Int = 90,
    val aMin: Int = 80,
    val bMin: Int = 70,
    val cMin: Int = 60,
    val dMin: Int = 50
)

data class AttendanceSummary(
    val totalRecords: Int,
    val present: Int,
    val absent: Int,
    val late: Int,
    val excused: Int,
    val eligible: Int,
    val ratePercent: Double
)

object AcademicCalculations {

    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val timeRegex = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$")

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc" }

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun isValidTimeHHmm(time: String): Boolean = timeRegex.matches(time.trim())

    fun timeToMinutes(time: String): Int {
        val parts = time.trim().split(":")
        if (parts.size != 2) return -1
        val h = parts[0].toIntOrNull() ?: return -1
        val m = parts[1].toIntOrNull() ?: return -1
        return h * 60 + m
    }

    /**
     * Attendance Rate = (Present / Eligible Enrolled) * 100
     * Excused absences are excluded from the eligible denominator so excused learners are not penalized.
     */
    fun summarizeAttendance(records: List<AttendanceRecord>): AttendanceSummary {
        val present = records.count { it.status == "Present" }
        val absent = records.count { it.status == "Absent" }
        val late = records.count { it.status == "Late" }
        val excused = records.count { it.status == "Excused" }
        val eligible = (records.size - excused).coerceAtLeast(0)
        val rate = if (eligible > 0) ((present.toDouble() / eligible.toDouble()) * 100.0) else 0.0
        return AttendanceSummary(
            totalRecords = records.size,
            present = present,
            absent = absent,
            late = late,
            excused = excused,
            eligible = eligible,
            ratePercent = ((rate * 10.0).roundToInt() / 10.0)
        )
    }

    fun calculatePercentage(obtained: Double, total: Double): Double {
        if (total <= 0.0) return 0.0
        val pct = (obtained / total) * 100.0
        return ((pct.coerceIn(0.0, 100.0)) * 10.0).roundToInt() / 10.0
    }

    fun calculateGrade(percentage: Double, scale: GradingScale = GradingScale()): String = when {
        percentage >= scale.aPlusMin -> "A+"
        percentage >= scale.aMin -> "A"
        percentage >= scale.bMin -> "B"
        percentage >= scale.cMin -> "C"
        percentage >= scale.dMin -> "D"
        else -> "F"
    }

    fun calculateRemainingFee(total: Double, paid: Double): Double =
        ((total - paid).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0

    fun determineFeeStatus(total: Double, paid: Double, dueDate: String): String {
        val remaining = calculateRemainingFee(total, paid)
        return when {
            remaining <= 0.0 && total > 0.0 -> "Paid"
            paid > 0.0 -> "Partially Paid"
            dueDate.isNotBlank() && dueDate < todayIso() -> "Overdue"
            else -> "Unpaid"
        }
    }

    fun detectTimetableConflict(
        candidate: TimetableSlot,
        existingSlots: List<TimetableSlot>,
        ignoreSlotId: String = ""
    ): String? {
        val candStart = timeToMinutes(candidate.startTime)
        val candEnd = timeToMinutes(candidate.endTime)
        if (candStart < 0 || candEnd <= candStart) {
            return "End time must be after start time (HH:mm format)."
        }
        for (slot in existingSlots) {
            if (slot.id.isNotBlank() && slot.id == ignoreSlotId) continue
            if (!slot.day.equals(candidate.day, ignoreCase = true)) continue
            val sStart = timeToMinutes(slot.startTime)
            val sEnd = timeToMinutes(slot.endTime)
            if (sStart < 0 || sEnd <= sStart) continue
            val overlaps = candStart < sEnd && candEnd > sStart
            if (!overlaps) continue

            if (slot.teacherId.isNotBlank() && slot.teacherId == candidate.teacherId) {
                return "Teacher schedule conflict on ${slot.day} (${slot.startTime}-${slot.endTime} for ${slot.subject})."
            }
            if (slot.classroom.isNotBlank() && slot.classroom.equals(candidate.classroom, ignoreCase = true)) {
                return "Classroom '${slot.classroom}' conflict on ${slot.day} (${slot.startTime}-${slot.endTime})."
            }
            if (slot.classId.isNotBlank() && slot.classId == candidate.classId) {
                return "Class already has '${slot.subject}' scheduled at ${slot.startTime}-${slot.endTime} on ${slot.day}."
            }
        }
        return null
    }
}
