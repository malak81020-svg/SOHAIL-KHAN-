package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicRepository
import com.example.data.PreferencesManager
import com.example.model.Announcement
import com.example.model.AttendanceRecord
import com.example.model.AuditLog
import com.example.model.ClassRoom
import com.example.model.Course
import com.example.model.Examination
import com.example.model.FeeRecord
import com.example.model.ManagedUser
import com.example.model.MarkRecord
import com.example.model.NotificationItem
import com.example.model.Student
import com.example.model.Teacher
import com.example.model.TimetableSlot
import com.example.model.UiState
import com.example.model.UserRole
import com.example.model.UserWorkspaceProfile
import com.example.util.AcademicCalculations
import com.example.util.GradingScale
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkspaceData(
    val profile: UserWorkspaceProfile = UserWorkspaceProfile(),
    val students: List<Student> = emptyList(),
    val teachers: List<Teacher> = emptyList(),
    val courses: List<Course> = emptyList(),
    val classes: List<ClassRoom> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val examinations: List<Examination> = emptyList(),
    val marks: List<MarkRecord> = emptyList(),
    val fees: List<FeeRecord> = emptyList(),
    val timetable: List<TimetableSlot> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val managedUsers: List<ManagedUser> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val isDarkMode: Boolean = false
) {
    val currentRole: UserRole get() = UserRole.fromRaw(profile.activeRole)
    val gradingScale: GradingScale
        get() = GradingScale(
            aPlusMin = profile.gradeAPlusMin.toInt(),
            aMin = profile.gradeAMin.toInt(),
            bMin = profile.gradeBMin.toInt(),
            cMin = profile.gradeCMin.toInt(),
            dMin = profile.gradeDMin.toInt()
        )
    val unreadNotificationCount: Int get() = notifications.count { !it.readStatus }
    val todayAttendance: List<AttendanceRecord>
        get() = attendance.filter { it.date == AcademicCalculations.todayIso() }
}

private data class CoreRecords(
    val profile: UserWorkspaceProfile?,
    val students: List<Student>,
    val teachers: List<Teacher>,
    val courses: List<Course>,
    val classes: List<ClassRoom>
)

private data class AcademicOpsRecords(
    val attendance: List<AttendanceRecord>,
    val examinations: List<Examination>,
    val marks: List<MarkRecord>,
    val fees: List<FeeRecord>,
    val timetable: List<TimetableSlot>
)

private data class AdminCommsRecords(
    val announcements: List<Announcement>,
    val notifications: List<NotificationItem>,
    val managedUsers: List<ManagedUser>,
    val auditLogs: List<AuditLog>,
    val darkModePref: Boolean
)

class SmsViewModel(
    private val repository: AcademicRepository,
    private val prefs: PreferencesManager,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId, userDisplayName, userEmail)
                .onFailure { e ->
                    _snackbarMessage.value = e.localizedMessage ?: "Failed to initialize workspace"
                }
        }
    }

    private val coreFlow: Flow<CoreRecords> = combine(
        repository.observeProfile(currentUserId),
        repository.observeStudents(currentUserId),
        repository.observeTeachers(currentUserId),
        repository.observeCourses(currentUserId),
        repository.observeClasses(currentUserId)
    ) { profile, students, teachers, courses, classes ->
        CoreRecords(profile, students, teachers, courses, classes)
    }

    private val opsFlow: Flow<AcademicOpsRecords> = combine(
        repository.observeAttendance(currentUserId),
        repository.observeExaminations(currentUserId),
        repository.observeMarks(currentUserId),
        repository.observeFees(currentUserId),
        repository.observeTimetable(currentUserId)
    ) { attendance, exams, marks, fees, timetable ->
        AcademicOpsRecords(attendance, exams, marks, fees, timetable)
    }

    private val commsFlow: Flow<AdminCommsRecords> = combine(
        repository.observeAnnouncements(currentUserId),
        repository.observeNotifications(currentUserId),
        repository.observeManagedUsers(currentUserId),
        repository.observeAuditLogs(currentUserId),
        prefs.darkModeFlow
    ) { announcements, notifications, users, logs, darkPref ->
        AdminCommsRecords(announcements, notifications, users, logs, darkPref)
    }

    val workspaceState: StateFlow<UiState<WorkspaceData>> = combine(coreFlow, opsFlow, commsFlow) { core, ops, comms ->
        val profile = core.profile ?: UserWorkspaceProfile(
            userId = currentUserId,
            fullName = userDisplayName.ifBlank { "Administrator" },
            email = userEmail
        )
        WorkspaceData(
            profile = profile,
            students = core.students.sortedBy { it.studentId },
            teachers = core.teachers.sortedBy { it.teacherId },
            courses = core.courses.sortedBy { it.courseCode },
            classes = core.classes.sortedBy { it.className },
            attendance = ops.attendance.sortedByDescending { it.date },
            examinations = ops.examinations.sortedByDescending { it.examDate },
            marks = ops.marks,
            fees = ops.fees.sortedBy { it.feeCode },
            timetable = ops.timetable,
            announcements = comms.announcements.sortedByDescending { it.publicationDate },
            notifications = comms.notifications,
            managedUsers = comms.managedUsers,
            auditLogs = comms.auditLogs,
            isDarkMode = core.profile?.darkMode ?: comms.darkModePref
        )
    }
        .map<WorkspaceData, UiState<WorkspaceData>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val rootError = fsError ?: error
            Log.w(TAG, "Error observing workspace", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load academic workspace"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private fun currentData(): WorkspaceData? = (workspaceState.value as? UiState.Success)?.data
    private fun currentRole(): UserRole = currentData()?.currentRole ?: UserRole.Administrator

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                block()
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- ROLE SWITCHING FOR EVALUATION / RBAC ---
    fun switchActiveRole(role: UserRole, linkedEntityId: String = "") {
        launchAction {
            repository.updateProfile(
                currentUserId,
                mapOf(
                    "activeRole" to role.label,
                    "activeLinkedId" to linkedEntityId
                )
            ).onSuccess {
                _snackbarMessage.value = "Switched access view to ${role.label}"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to switch role"
            }
        }
    }

    // --- DEMO DATA ---
    fun loadSampleDemoData() {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Only Administrators can load sample data."
            return
        }
        launchAction {
            repository.seedDemoData(currentUserId)
                .onSuccess { _snackbarMessage.value = "Sample demonstration data loaded." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to seed sample data" }
        }
    }

    fun clearDemoData() {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Only Administrators can clear workspace data."
            return
        }
        launchAction {
            repository.clearAllWorkspaceData(currentUserId)
                .onSuccess { _snackbarMessage.value = "All workspace records cleared." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to clear records" }
        }
    }

    // --- STUDENTS ---
    fun saveStudent(student: Student) {
        val role = currentRole()
        val data = currentData() ?: return
        if (role == UserRole.Teacher) {
            _snackbarMessage.value = "Permission denied: Teachers cannot create or modify student enrollment records."
            return
        }
        if (role == UserRole.Student && student.id != data.profile.activeLinkedId && student.id.isNotBlank()) {
            _snackbarMessage.value = "Permission denied: Students can only update their own profile."
            return
        }
        if (student.fullName.isBlank() || student.studentId.isBlank() || student.admissionNumber.isBlank() || student.rollNumber.isBlank()) {
            _snackbarMessage.value = "Full name, Student ID, Admission Number, and Roll Number are required."
            return
        }
        if (!AcademicCalculations.isValidEmail(student.email)) {
            _snackbarMessage.value = "Please enter a valid student email address."
            return
        }
        if (student.courseId.isBlank() || student.classId.isBlank()) {
            _snackbarMessage.value = "Please select both a Course and a Class."
            return
        }
        val duplicateId = data.students.any { it.studentId.equals(student.studentId, ignoreCase = true) && it.id != student.id }
        if (duplicateId) {
            _snackbarMessage.value = "Duplicate Student ID '${student.studentId}' already exists."
            return
        }
        val duplicateAdm = data.students.any { it.admissionNumber.equals(student.admissionNumber, ignoreCase = true) && it.id != student.id }
        if (duplicateAdm) {
            _snackbarMessage.value = "Duplicate Admission Number '${student.admissionNumber}' already exists."
            return
        }
        // Capacity check
        val targetClass = data.classes.firstOrNull { it.id == student.classId || it.className == student.classId }
        if (targetClass != null) {
            val currentEnrolled = data.students.count { it.classId == targetClass.id && it.id != student.id && it.status == "Active" }
            if (student.status == "Active" && currentEnrolled >= targetClass.capacity) {
                _snackbarMessage.value = "Class '${targetClass.className} (${targetClass.section})' has reached max capacity (${targetClass.capacity})."
                return
            }
        }

        launchAction {
            repository.saveStudent(currentUserId, student, role.label)
                .onSuccess { _snackbarMessage.value = if (student.id.isBlank()) "Student enrolled successfully." else "Student updated." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save student" }
        }
    }

    fun deleteStudent(student: Student) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators can delete student records."
            return
        }
        launchAction {
            repository.deleteStudent(currentUserId, student, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Removed ${student.fullName}." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete student" }
        }
    }

    // --- TEACHERS ---
    fun saveTeacher(teacher: Teacher) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators can manage teachers."
            return
        }
        if (teacher.fullName.isBlank() || teacher.teacherId.isBlank() || teacher.qualification.isBlank() || teacher.specialization.isBlank()) {
            _snackbarMessage.value = "Teacher ID, Name, Qualification, and Specialization are required."
            return
        }
        if (!AcademicCalculations.isValidEmail(teacher.email)) {
            _snackbarMessage.value = "Please enter a valid teacher email address."
            return
        }
        launchAction {
            repository.saveTeacher(currentUserId, teacher, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Teacher saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save teacher" }
        }
    }

    fun deleteTeacher(teacher: Teacher) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        launchAction {
            repository.deleteTeacher(currentUserId, teacher, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Teacher removed." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete teacher" }
        }
    }

    // --- COURSES ---
    fun saveCourse(course: Course) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators can manage courses."
            return
        }
        if (course.courseCode.isBlank() || course.courseName.isBlank() || course.department.isBlank()) {
            _snackbarMessage.value = "Course code, name, and department are required."
            return
        }
        launchAction {
            repository.saveCourse(currentUserId, course, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Course saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save course" }
        }
    }

    fun deleteCourse(course: Course) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        launchAction {
            repository.deleteCourse(currentUserId, course)
                .onSuccess { _snackbarMessage.value = "Course deleted." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete course" }
        }
    }

    // --- CLASSES ---
    fun saveClassRoom(classRoom: ClassRoom) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators can manage classes."
            return
        }
        if (classRoom.className.isBlank() || classRoom.section.isBlank() || classRoom.courseId.isBlank() || classRoom.capacity <= 0) {
            _snackbarMessage.value = "Class name, section, course, and positive capacity are required."
            return
        }
        launchAction {
            repository.saveClassRoom(currentUserId, classRoom, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Class saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save class" }
        }
    }

    fun deleteClassRoom(classRoom: ClassRoom) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        launchAction {
            repository.deleteClassRoom(currentUserId, classRoom)
                .onSuccess { _snackbarMessage.value = "Class deleted." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete class" }
        }
    }

    // --- ATTENDANCE ---
    fun saveAttendanceBatch(records: List<AttendanceRecord>) {
        val role = currentRole()
        if (role == UserRole.Student) {
            _snackbarMessage.value = "Permission denied: Students cannot mark attendance."
            return
        }
        if (records.isEmpty()) {
            _snackbarMessage.value = "No students selected to record attendance."
            return
        }
        val existingMap = currentData()?.attendance?.associateBy {
            AcademicCalculations.sanitizeDocId("${it.date}_${it.classId}_${it.studentId}")
        } ?: emptyMap()
        launchAction {
            repository.saveAttendanceBatch(currentUserId, records, existingMap)
                .onSuccess { _snackbarMessage.value = "Attendance saved for ${records.size} student(s)." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save attendance" }
        }
    }

    // --- EXAMINATIONS ---
    fun saveExamination(exam: Examination) {
        if (currentRole() == UserRole.Student) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        if (exam.examCode.isBlank() || exam.examName.isBlank() || exam.subject.isBlank() || exam.courseId.isBlank() || exam.classId.isBlank()) {
            _snackbarMessage.value = "Exam code, name, subject, course, and class are required."
            return
        }
        if (exam.totalMarks <= 0 || exam.passingMarks < 0 || exam.passingMarks > exam.totalMarks) {
            _snackbarMessage.value = "Passing marks must be between 0 and Total Marks."
            return
        }
        launchAction {
            repository.saveExamination(currentUserId, exam, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Examination saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save examination" }
        }
    }

    fun deleteExamination(examId: String) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        launchAction {
            repository.deleteExamination(currentUserId, examId)
                .onSuccess { _snackbarMessage.value = "Examination removed." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete examination" }
        }
    }

    // --- MARKS ---
    fun saveMark(studentId: String, exam: Examination, obtainedMarks: Double, remarks: String) {
        if (currentRole() == UserRole.Student) {
            _snackbarMessage.value = "Permission denied: Students cannot enter marks."
            return
        }
        val total = exam.totalMarks.toDouble()
        if (obtainedMarks < 0.0 || obtainedMarks > total) {
            _snackbarMessage.value = "Obtained marks must be between 0 and ${exam.totalMarks}."
            return
        }
        val scale = currentData()?.gradingScale ?: GradingScale()
        val percentage = AcademicCalculations.calculatePercentage(obtainedMarks, total)
        val grade = AcademicCalculations.calculateGrade(percentage, scale)
        val passed = obtainedMarks >= exam.passingMarks.toDouble()
        val detId = AcademicCalculations.sanitizeDocId("${exam.id}_$studentId")
        val exists = currentData()?.marks?.any { it.id == detId } == true

        val mark = MarkRecord(
            id = detId,
            userId = currentUserId,
            studentId = studentId,
            examinationId = exam.id,
            courseId = exam.courseId,
            subject = exam.subject,
            obtainedMarks = obtainedMarks,
            totalMarks = total,
            percentage = percentage,
            grade = grade,
            passed = passed,
            remarks = remarks
        )
        launchAction {
            repository.saveMark(currentUserId, mark, exists)
                .onSuccess { _snackbarMessage.value = "Marks recorded: $percentage% ($grade)" }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to record marks" }
        }
    }

    // --- FEES ---
    fun saveFee(fee: FeeRecord) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators manage fee records."
            return
        }
        if (fee.studentId.isBlank() || fee.feeCode.isBlank() || fee.totalAmount <= 0.0) {
            _snackbarMessage.value = "Student, Fee Code, and positive Total Amount are required."
            return
        }
        if (fee.paidAmount < 0.0 || fee.paidAmount > fee.totalAmount) {
            _snackbarMessage.value = "Paid amount cannot be negative or exceed Total Amount."
            return
        }
        val remaining = AcademicCalculations.calculateRemainingFee(fee.totalAmount, fee.paidAmount)
        val status = AcademicCalculations.determineFeeStatus(fee.totalAmount, fee.paidAmount, fee.dueDate)
        val normalized = fee.copy(remainingAmount = remaining, status = status)
        launchAction {
            repository.saveFee(currentUserId, normalized, currentRole().label)
                .onSuccess { _snackbarMessage.value = "Fee record saved ($status)." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save fee" }
        }
    }

    fun deleteFee(feeId: String) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied."
            return
        }
        launchAction {
            repository.deleteFee(currentUserId, feeId)
                .onSuccess { _snackbarMessage.value = "Fee record removed." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete fee" }
        }
    }

    // --- TIMETABLE ---
    fun saveTimetableSlot(slot: TimetableSlot) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators manage timetable."
            return
        }
        if (slot.subject.isBlank() || slot.classroom.isBlank() || slot.classId.isBlank() || slot.teacherId.isBlank()) {
            _snackbarMessage.value = "Class, Teacher, Subject, and Classroom are required."
            return
        }
        val existing = currentData()?.timetable ?: emptyList()
        val conflict = AcademicCalculations.detectTimetableConflict(slot, existing, slot.id)
        if (conflict != null) {
            _snackbarMessage.value = conflict
            return
        }
        launchAction {
            repository.saveTimetableSlot(currentUserId, slot)
                .onSuccess { _snackbarMessage.value = "Timetable slot scheduled." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save timetable slot" }
        }
    }

    fun deleteTimetableSlot(slotId: String) {
        if (currentRole() != UserRole.Administrator) return
        launchAction {
            repository.deleteTimetableSlot(currentUserId, slotId)
                .onSuccess { _snackbarMessage.value = "Timetable slot removed." }
        }
    }

    // --- ANNOUNCEMENTS & NOTIFICATIONS ---
    fun saveAnnouncement(ann: Announcement) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators can publish announcements."
            return
        }
        if (ann.title.isBlank() || ann.description.isBlank()) {
            _snackbarMessage.value = "Title and description are required."
            return
        }
        launchAction {
            repository.saveAnnouncement(currentUserId, ann)
                .onSuccess { _snackbarMessage.value = "Announcement ${ann.status.lowercase()}." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save announcement" }
        }
    }

    fun deleteAnnouncement(annId: String) {
        if (currentRole() != UserRole.Administrator) return
        launchAction {
            repository.deleteAnnouncement(currentUserId, annId)
                .onSuccess { _snackbarMessage.value = "Announcement removed." }
        }
    }

    fun markNotificationRead(notifId: String) {
        launchAction {
            repository.markNotificationRead(currentUserId, notifId)
        }
    }

    // --- USER MANAGEMENT & SETTINGS ---
    fun saveManagedUser(user: ManagedUser) {
        if (currentRole() != UserRole.Administrator) {
            _snackbarMessage.value = "Permission denied: Only Administrators manage users."
            return
        }
        if (user.fullName.isBlank() || !AcademicCalculations.isValidEmail(user.email)) {
            _snackbarMessage.value = "Valid name and email are required."
            return
        }
        launchAction {
            repository.saveManagedUser(currentUserId, user, currentRole().label)
                .onSuccess { _snackbarMessage.value = "User account saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save user" }
        }
    }

    fun updateSettingsAndProfile(
        fullName: String,
        phone: String,
        address: String,
        institutionName: String,
        academicYear: String,
        dateFormat: String,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        gradingScale: GradingScale
    ) {
        val role = currentRole()
        launchAction {
            prefs.setDarkMode(darkMode)
            val updates = if (role == UserRole.Administrator) {
                mapOf(
                    "fullName" to fullName.ifBlank { "Administrator" },
                    "phone" to phone,
                    "address" to address,
                    "institutionName" to institutionName.ifBlank { "Apex Academic Institute" },
                    "academicYear" to academicYear.ifBlank { "2026-2027" },
                    "dateFormat" to dateFormat.ifBlank { "yyyy-MM-dd" },
                    "darkMode" to darkMode,
                    "notificationsEnabled" to notificationsEnabled,
                    "gradeAPlusMin" to gradingScale.aPlusMin.coerceIn(0, 100).toLong(),
                    "gradeAMin" to gradingScale.aMin.coerceIn(0, 100).toLong(),
                    "gradeBMin" to gradingScale.bMin.coerceIn(0, 100).toLong(),
                    "gradeCMin" to gradingScale.cMin.coerceIn(0, 100).toLong(),
                    "gradeDMin" to gradingScale.dMin.coerceIn(0, 100).toLong()
                )
            } else {
                mapOf(
                    "fullName" to fullName.ifBlank { "User" },
                    "phone" to phone,
                    "address" to address,
                    "darkMode" to darkMode,
                    "notificationsEnabled" to notificationsEnabled
                )
            }
            repository.updateProfile(currentUserId, updates)
                .onSuccess { _snackbarMessage.value = "Settings saved." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save settings" }
        }
    }

    private companion object {
        const val TAG = "SmsViewModel"
    }
}
