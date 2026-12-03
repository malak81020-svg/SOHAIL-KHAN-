package com.example

import com.example.model.AttendanceRecord
import com.example.model.TimetableSlot
import com.example.util.AcademicCalculations
import com.example.util.GradingScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun attendanceRateExcludesExcusedAbsences() {
        val records = listOf(
            AttendanceRecord(studentId = "s1", status = "Present"),
            AttendanceRecord(studentId = "s2", status = "Present"),
            AttendanceRecord(studentId = "s3", status = "Absent"),
            AttendanceRecord(studentId = "s4", status = "Late"),
            AttendanceRecord(studentId = "s5", status = "Excused")
        )
        val summary = AcademicCalculations.summarizeAttendance(records)
        assertEquals(5, summary.totalRecords)
        assertEquals(2, summary.present)
        assertEquals(1, summary.absent)
        assertEquals(1, summary.late)
        assertEquals(1, summary.excused)
        assertEquals(4, summary.eligible)
        assertEquals(50.0, summary.ratePercent, 0.01)
    }

    @Test
    fun gradeCalculationRespectsCustomScale() {
        val scale = GradingScale(aPlusMin = 92, aMin = 84, bMin = 74, cMin = 64, dMin = 50)
        assertEquals(95.0, AcademicCalculations.calculatePercentage(95.0, 100.0), 0.01)
        assertEquals("A+", AcademicCalculations.calculateGrade(95.0, scale))
        assertEquals("A", AcademicCalculations.calculateGrade(86.0, scale))
        assertEquals("B", AcademicCalculations.calculateGrade(76.0, scale))
        assertEquals("C", AcademicCalculations.calculateGrade(65.0, scale))
        assertEquals("D", AcademicCalculations.calculateGrade(52.0, scale))
        assertEquals("F", AcademicCalculations.calculateGrade(45.0, scale))
    }

    @Test
    fun feeCalculationsAndStatusWorkCorrectly() {
        assertEquals(0.0, AcademicCalculations.calculateRemainingFee(1500.0, 1500.0), 0.01)
        assertEquals(500.0, AcademicCalculations.calculateRemainingFee(1500.0, 1000.0), 0.01)
        assertEquals("Paid", AcademicCalculations.determineFeeStatus(1500.0, 1500.0, "2099-12-31"))
        assertEquals("Partially Paid", AcademicCalculations.determineFeeStatus(1500.0, 500.0, "2099-12-31"))
        assertEquals("Unpaid", AcademicCalculations.determineFeeStatus(1500.0, 0.0, "2099-12-31"))
        assertEquals("Overdue", AcademicCalculations.determineFeeStatus(1500.0, 0.0, "2020-01-01"))
    }

    @Test
    fun timetableConflictDetectsTeacherClassroomAndClassOverlap() {
        val existing = listOf(
            TimetableSlot(
                id = "slot_1",
                classId = "cls_1",
                courseId = "crs_1",
                teacherId = "tch_1",
                subject = "Algorithms",
                day = "Monday",
                startTime = "09:00",
                endTime = "10:30",
                classroom = "Lab 204"
            )
        )
        val teacherConflict = TimetableSlot(
            classId = "cls_2",
            courseId = "crs_2",
            teacherId = "tch_1",
            subject = "Databases",
            day = "Monday",
            startTime = "10:00",
            endTime = "11:00",
            classroom = "Room 101"
        )
        assertNotNull(AcademicCalculations.detectTimetableConflict(teacherConflict, existing))

        val roomConflict = teacherConflict.copy(teacherId = "tch_2", classroom = "Lab 204")
        assertNotNull(AcademicCalculations.detectTimetableConflict(roomConflict, existing))

        val validSlot = teacherConflict.copy(teacherId = "tch_2", day = "Tuesday")
        assertNull(AcademicCalculations.detectTimetableConflict(validSlot, existing))
    }

    @Test
    fun emailValidationRejectsInvalidEmails() {
        assertTrue(AcademicCalculations.isValidEmail("ayesha.khan@student.edu"))
        assertFalse(AcademicCalculations.isValidEmail("not-an-email"))
        assertFalse(AcademicCalculations.isValidEmail("missing@domain"))
    }
}
