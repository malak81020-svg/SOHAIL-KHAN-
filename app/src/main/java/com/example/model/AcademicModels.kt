package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    Administrator("Administrator"),
    Teacher("Teacher"),
    Student("Student");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: Administrator
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserWorkspaceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val photoUri: String = "",
    val institutionName: String = "Apex Academic Institute",
    val academicYear: String = "2026-2027",
    val dateFormat: String = "yyyy-MM-dd",
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val activeRole: String = UserRole.Administrator.label,
    val activeLinkedId: String = "",
    val gradeAPlusMin: Long = 90L,
    val gradeAMin: Long = 80L,
    val gradeBMin: Long = 70L,
    val gradeCMin: Long = 60L,
    val gradeDMin: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName.ifBlank { "Administrator" },
        "email" to email.ifBlank { "admin@campus.edu" },
        "phone" to phone,
        "address" to address,
        "photoUri" to photoUri,
        "institutionName" to institutionName.ifBlank { "Apex Academic Institute" },
        "academicYear" to academicYear.ifBlank { "2026-2027" },
        "dateFormat" to dateFormat.ifBlank { "yyyy-MM-dd" },
        "darkMode" to darkMode,
        "notificationsEnabled" to notificationsEnabled,
        "activeRole" to activeRole.ifBlank { UserRole.Administrator.label },
        "activeLinkedId" to activeLinkedId,
        "gradeAPlusMin" to gradeAPlusMin,
        "gradeAMin" to gradeAMin,
        "gradeBMin" to gradeBMin,
        "gradeCMin" to gradeCMin,
        "gradeDMin" to gradeDMin,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val admissionNumber: String = "",
    val rollNumber: String = "",
    val fullName: String = "",
    val photoUri: String = "",
    val gender: String = "Female",
    val dateOfBirth: String = "",
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val courseId: String = "",
    val classId: String = "",
    val section: String = "A",
    val academicYear: String = "2026-2027",
    val admissionDate: String = "",
    val programLevel: String = "Undergraduate",
    val status: String = "Active",
    val parentName: String = "",
    val parentContact: String = "",
    val guardianEmail: String = "",
    val emergencyContact: String = "",
    val previousSchool: String = "",
    val medicalNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId,
        "admissionNumber" to admissionNumber,
        "rollNumber" to rollNumber,
        "fullName" to fullName,
        "photoUri" to photoUri,
        "gender" to gender,
        "dateOfBirth" to dateOfBirth,
        "phone" to phone,
        "email" to email,
        "address" to address,
        "courseId" to courseId,
        "classId" to classId,
        "section" to section,
        "academicYear" to academicYear,
        "admissionDate" to admissionDate,
        "programLevel" to programLevel,
        "status" to status,
        "parentName" to parentName,
        "parentContact" to parentContact,
        "guardianEmail" to guardianEmail,
        "emergencyContact" to emergencyContact,
        "previousSchool" to previousSchool,
        "medicalNotes" to medicalNotes,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teacherId: String = "",
    val fullName: String = "",
    val photoUri: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val qualification: String = "",
    val specialization: String = "",
    val assignedCourseIds: List<String> = emptyList(),
    val assignedClassIds: List<String> = emptyList(),
    val joiningDate: String = "",
    val status: String = "Active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "teacherId" to teacherId,
        "fullName" to fullName,
        "photoUri" to photoUri,
        "email" to email,
        "phone" to phone,
        "address" to address,
        "qualification" to qualification,
        "specialization" to specialization,
        "assignedCourseIds" to assignedCourseIds.take(50),
        "assignedClassIds" to assignedClassIds.take(50),
        "joiningDate" to joiningDate,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseCode: String = "",
    val courseName: String = "",
    val description: String = "",
    val duration: String = "2 Years",
    val department: String = "",
    val teacherId: String = "",
    val status: String = "Active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "courseCode" to courseCode,
        "courseName" to courseName,
        "description" to description,
        "duration" to duration,
        "department" to department,
        "teacherId" to teacherId,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ClassRoom(
    @DocumentId val id: String = "",
    val userId: String = "",
    val className: String = "",
    val section: String = "A",
    val academicYear: String = "2026-2027",
    val teacherId: String = "",
    val courseId: String = "",
    val classroom: String = "",
    val capacity: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "className" to className,
        "section" to section,
        "academicYear" to academicYear,
        "teacherId" to teacherId,
        "courseId" to courseId,
        "classroom" to classroom,
        "capacity" to capacity.coerceIn(1L, 500L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val classId: String = "",
    val courseId: String = "",
    val academicYear: String = "2026-2027",
    val date: String = "",
    val status: String = "Present",
    val remarks: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId,
        "classId" to classId,
        "courseId" to courseId,
        "academicYear" to academicYear,
        "date" to date,
        "status" to status,
        "remarks" to remarks,
        "recordedBy" to recordedBy.ifBlank { "Administrator" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examCode: String = "",
    val examName: String = "",
    val examType: String = "Midterm",
    val courseId: String = "",
    val classId: String = "",
    val subject: String = "",
    val examDate: String = "",
    val totalMarks: Long = 100L,
    val passingMarks: Long = 50L,
    val academicYear: String = "2026-2027",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "examCode" to examCode,
        "examName" to examName,
        "examType" to examType,
        "courseId" to courseId,
        "classId" to classId,
        "subject" to subject,
        "examDate" to examDate,
        "totalMarks" to totalMarks.coerceIn(1L, 1000L),
        "passingMarks" to passingMarks.coerceIn(0L, totalMarks),
        "academicYear" to academicYear,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class MarkRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val examinationId: String = "",
    val courseId: String = "",
    val subject: String = "",
    val obtainedMarks: Double = 0.0,
    val totalMarks: Double = 100.0,
    val percentage: Double = 0.0,
    val grade: String = "F",
    val passed: Boolean = false,
    val remarks: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studentId" to studentId,
        "examinationId" to examinationId,
        "courseId" to courseId,
        "subject" to subject,
        "obtainedMarks" to obtainedMarks,
        "totalMarks" to totalMarks,
        "percentage" to percentage,
        "grade" to grade,
        "passed" to passed,
        "remarks" to remarks,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FeeRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val feeCode: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val feeType: String = "Tuition Fee",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val dueDate: String = "",
    val paymentDate: String = "",
    val status: String = "Unpaid",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "feeCode" to feeCode,
        "studentId" to studentId,
        "studentName" to studentName,
        "feeType" to feeType,
        "totalAmount" to totalAmount,
        "paidAmount" to paidAmount,
        "remainingAmount" to remainingAmount,
        "dueDate" to dueDate,
        "paymentDate" to paymentDate,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class TimetableSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val courseId: String = "",
    val teacherId: String = "",
    val subject: String = "",
    val day: String = "Monday",
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val classroom: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "classId" to classId,
        "courseId" to courseId,
        "teacherId" to teacherId,
        "subject" to subject,
        "day" to day,
        "startTime" to startTime,
        "endTime" to endTime,
        "classroom" to classroom,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val targetRole: String = "All",
    val publicationDate: String = "",
    val status: String = "Published",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title,
        "description" to description,
        "targetRole" to targetRole,
        "publicationDate" to publicationDate,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val readStatus: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title,
        "message" to message,
        "readStatus" to readStatus,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ManagedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "Teacher",
    val linkedEntityId: String = "",
    val status: String = "Active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName,
        "email" to email,
        "role" to role,
        "linkedEntityId" to linkedEntityId,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorRole: String = "Administrator",
    val action: String = "",
    val targetEntity: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "actorRole" to actorRole,
        "action" to action,
        "targetEntity" to targetEntity,
        "details" to details,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
