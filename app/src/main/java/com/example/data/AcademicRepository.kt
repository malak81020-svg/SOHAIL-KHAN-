package com.example.data

import android.content.Context
import com.example.R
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
import com.example.model.UserRole
import com.example.model.UserWorkspaceProfile
import com.example.util.AcademicCalculations
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AcademicRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        uid: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user changed." }
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(uid: String): Flow<UserWorkspaceProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Signed-in user changed." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserWorkspaceProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudents(uid: String) = observeCollection(uid, "students", Student::class.java)
    fun observeTeachers(uid: String) = observeCollection(uid, "teachers", Teacher::class.java)
    fun observeCourses(uid: String) = observeCollection(uid, "courses", Course::class.java)
    fun observeClasses(uid: String) = observeCollection(uid, "classes", ClassRoom::class.java)
    fun observeAttendance(uid: String) = observeCollection(uid, "attendance", AttendanceRecord::class.java)
    fun observeExaminations(uid: String) = observeCollection(uid, "examinations", Examination::class.java)
    fun observeMarks(uid: String) = observeCollection(uid, "marks", MarkRecord::class.java)
    fun observeFees(uid: String) = observeCollection(uid, "fees", FeeRecord::class.java)
    fun observeTimetable(uid: String) = observeCollection(uid, "timetable", TimetableSlot::class.java)
    fun observeAnnouncements(uid: String) = observeCollection(uid, "announcements", Announcement::class.java)
    fun observeNotifications(uid: String) = observeCollection(uid, "notifications", NotificationItem::class.java)
    fun observeManagedUsers(uid: String) = observeCollection(uid, "managed_users", ManagedUser::class.java)
    fun observeAuditLogs(uid: String) = observeCollection(uid, "audit_logs", AuditLog::class.java)

    suspend fun ensureProfileInitialized(
        uid: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val profile = UserWorkspaceProfile(
                    userId = uid,
                    fullName = displayName.ifBlank { "Administrator" },
                    email = email.ifBlank { "admin@campus.edu" },
                    institutionName = "Apex Academic Institute",
                    academicYear = "2026-2027",
                    activeRole = UserRole.Administrator.label
                )
                userDoc(uid).set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(uid: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLogInternal(
        uid: String,
        actorRole: String,
        action: String,
        targetEntity: String,
        details: String
    ) {
        val ref = userDoc(uid).collection("audit_logs").document()
        val log = AuditLog(
            userId = uid,
            actorRole = actorRole.take(40),
            action = action.take(80),
            targetEntity = targetEntity.take(80),
            details = details.take(500)
        )
        ref.set(log.toCreateMap(uid)).await()
    }

    private suspend fun createDocument(
        uid: String,
        collectionName: String,
        docId: String?,
        payload: Map<String, Any>
    ): Result<String> {
        val colRef = userDoc(uid).collection(collectionName)
        val docRef = if (docId.isNullOrBlank()) colRef.document() else colRef.document(AcademicCalculations.sanitizeDocId(docId))
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun updateDocument(
        uid: String,
        collectionName: String,
        docId: String,
        updates: Map<String, Any>
    ): Result<Unit> {
        val docRef = userDoc(uid).collection(collectionName).document(docId)
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDocument(
        uid: String,
        collectionName: String,
        docId: String
    ): Result<Unit> {
        val docRef = userDoc(uid).collection(collectionName).document(docId)
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- STUDENTS ---
    suspend fun saveStudent(uid: String, student: Student, actorRole: String): Result<Unit> {
        return if (student.id.isBlank()) {
            createDocument(uid, "students", null, student.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_STUDENT", "Student", "Added ${student.fullName} (${student.studentId})") }
            }
        } else {
            val updates = mapOf(
                "studentId" to student.studentId,
                "admissionNumber" to student.admissionNumber,
                "rollNumber" to student.rollNumber,
                "fullName" to student.fullName,
                "photoUri" to student.photoUri,
                "gender" to student.gender,
                "dateOfBirth" to student.dateOfBirth,
                "phone" to student.phone,
                "email" to student.email,
                "address" to student.address,
                "courseId" to student.courseId,
                "classId" to student.classId,
                "section" to student.section,
                "academicYear" to student.academicYear,
                "admissionDate" to student.admissionDate,
                "programLevel" to student.programLevel,
                "status" to student.status,
                "parentName" to student.parentName,
                "parentContact" to student.parentContact,
                "guardianEmail" to student.guardianEmail,
                "emergencyContact" to student.emergencyContact,
                "previousSchool" to student.previousSchool,
                "medicalNotes" to student.medicalNotes
            )
            updateDocument(uid, "students", student.id, updates).also {
                if (it.isSuccess) {
                    runCatching { writeAuditLogInternal(uid, actorRole, "UPDATE_STUDENT", "Student", "Updated ${student.fullName} (${student.studentId})") }
                }
            }
        }
    }

    suspend fun deleteStudent(uid: String, student: Student, actorRole: String): Result<Unit> =
        deleteDocument(uid, "students", student.id).also {
            if (it.isSuccess) {
                runCatching { writeAuditLogInternal(uid, actorRole, "DELETE_STUDENT", "Student", "Deleted ${student.fullName} (${student.studentId})") }
            }
        }

    // --- TEACHERS ---
    suspend fun saveTeacher(uid: String, teacher: Teacher, actorRole: String): Result<Unit> {
        return if (teacher.id.isBlank()) {
            createDocument(uid, "teachers", null, teacher.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_TEACHER", "Teacher", "Added ${teacher.fullName} (${teacher.teacherId})") }
            }
        } else {
            val updates = mapOf(
                "teacherId" to teacher.teacherId,
                "fullName" to teacher.fullName,
                "photoUri" to teacher.photoUri,
                "email" to teacher.email,
                "phone" to teacher.phone,
                "address" to teacher.address,
                "qualification" to teacher.qualification,
                "specialization" to teacher.specialization,
                "assignedCourseIds" to teacher.assignedCourseIds.take(50),
                "assignedClassIds" to teacher.assignedClassIds.take(50),
                "joiningDate" to teacher.joiningDate,
                "status" to teacher.status
            )
            updateDocument(uid, "teachers", teacher.id, updates).also {
                if (it.isSuccess) {
                    runCatching { writeAuditLogInternal(uid, actorRole, "UPDATE_TEACHER", "Teacher", "Updated ${teacher.fullName}") }
                }
            }
        }
    }

    suspend fun deleteTeacher(uid: String, teacher: Teacher, actorRole: String): Result<Unit> =
        deleteDocument(uid, "teachers", teacher.id).also {
            if (it.isSuccess) {
                runCatching { writeAuditLogInternal(uid, actorRole, "DELETE_TEACHER", "Teacher", "Deleted ${teacher.fullName}") }
            }
        }

    // --- COURSES ---
    suspend fun saveCourse(uid: String, course: Course, actorRole: String): Result<Unit> {
        return if (course.id.isBlank()) {
            createDocument(uid, "courses", null, course.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_COURSE", "Course", "Created ${course.courseCode} ${course.courseName}") }
            }
        } else {
            val updates = mapOf(
                "courseCode" to course.courseCode,
                "courseName" to course.courseName,
                "description" to course.description,
                "duration" to course.duration,
                "department" to course.department,
                "teacherId" to course.teacherId,
                "status" to course.status
            )
            updateDocument(uid, "courses", course.id, updates)
        }
    }

    suspend fun deleteCourse(uid: String, course: Course): Result<Unit> =
        deleteDocument(uid, "courses", course.id)

    // --- CLASSES ---
    suspend fun saveClassRoom(uid: String, classRoom: ClassRoom, actorRole: String): Result<Unit> {
        return if (classRoom.id.isBlank()) {
            createDocument(uid, "classes", null, classRoom.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_CLASS", "ClassRoom", "Created ${classRoom.className} - ${classRoom.section}") }
            }
        } else {
            val updates = mapOf(
                "className" to classRoom.className,
                "section" to classRoom.section,
                "academicYear" to classRoom.academicYear,
                "teacherId" to classRoom.teacherId,
                "courseId" to classRoom.courseId,
                "classroom" to classRoom.classroom,
                "capacity" to classRoom.capacity.coerceIn(1L, 500L)
            )
            updateDocument(uid, "classes", classRoom.id, updates)
        }
    }

    suspend fun deleteClassRoom(uid: String, classRoom: ClassRoom): Result<Unit> =
        deleteDocument(uid, "classes", classRoom.id)

    // --- ATTENDANCE (Deterministic ID prevents duplicates for same student + class + date) ---
    suspend fun saveAttendanceBatch(
        uid: String,
        records: List<AttendanceRecord>,
        existingMap: Map<String, AttendanceRecord>
    ): Result<Unit> {
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val batch = db.batch()
            for (record in records) {
                val deterministicId = AcademicCalculations.sanitizeDocId("${record.date}_${record.classId}_${record.studentId}")
                val docRef = userDoc(uid).collection("attendance").document(deterministicId)
                if (existingMap.containsKey(deterministicId)) {
                    batch.update(
                        docRef,
                        mapOf(
                            "status" to record.status,
                            "remarks" to record.remarks,
                            "recordedBy" to record.recordedBy.ifBlank { "Administrator" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(docRef, record.toCreateMap(uid))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/attendance")
            Result.failure(e)
        }
    }

    // --- EXAMINATIONS ---
    suspend fun saveExamination(uid: String, exam: Examination, actorRole: String): Result<Unit> {
        return if (exam.id.isBlank()) {
            createDocument(uid, "examinations", null, exam.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_EXAM", "Examination", "Scheduled ${exam.examName}") }
            }
        } else {
            val updates = mapOf(
                "examCode" to exam.examCode,
                "examName" to exam.examName,
                "examType" to exam.examType,
                "courseId" to exam.courseId,
                "classId" to exam.classId,
                "subject" to exam.subject,
                "examDate" to exam.examDate,
                "totalMarks" to exam.totalMarks.coerceIn(1L, 1000L),
                "passingMarks" to exam.passingMarks.coerceIn(0L, exam.totalMarks),
                "academicYear" to exam.academicYear
            )
            updateDocument(uid, "examinations", exam.id, updates)
        }
    }

    suspend fun deleteExamination(uid: String, examId: String): Result<Unit> =
        deleteDocument(uid, "examinations", examId)

    // --- MARKS (Deterministic ID prevents duplicate marks per student + exam) ---
    suspend fun saveMark(uid: String, mark: MarkRecord, exists: Boolean): Result<Unit> {
        val deterministicId = AcademicCalculations.sanitizeDocId("${mark.examinationId}_${mark.studentId}")
        return if (!exists) {
            createDocument(uid, "marks", deterministicId, mark.toCreateMap(uid)).map { }
        } else {
            val updates = mapOf(
                "obtainedMarks" to mark.obtainedMarks,
                "totalMarks" to mark.totalMarks,
                "percentage" to mark.percentage,
                "grade" to mark.grade,
                "passed" to mark.passed,
                "remarks" to mark.remarks
            )
            updateDocument(uid, "marks", deterministicId, updates)
        }
    }

    // --- FEES ---
    suspend fun saveFee(uid: String, fee: FeeRecord, actorRole: String): Result<Unit> {
        return if (fee.id.isBlank()) {
            createDocument(uid, "fees", null, fee.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_FEE", "FeeRecord", "Created ${fee.feeCode} for ${fee.studentName}") }
            }
        } else {
            val updates = mapOf(
                "feeType" to fee.feeType,
                "totalAmount" to fee.totalAmount,
                "paidAmount" to fee.paidAmount,
                "remainingAmount" to fee.remainingAmount,
                "dueDate" to fee.dueDate,
                "paymentDate" to fee.paymentDate,
                "status" to fee.status
            )
            updateDocument(uid, "fees", fee.id, updates).also {
                if (it.isSuccess) {
                    runCatching { writeAuditLogInternal(uid, actorRole, "UPDATE_FEE", "FeeRecord", "Recorded fee update ${fee.feeCode} (${fee.status})") }
                }
            }
        }
    }

    suspend fun deleteFee(uid: String, feeId: String): Result<Unit> =
        deleteDocument(uid, "fees", feeId)

    // --- TIMETABLE ---
    suspend fun saveTimetableSlot(uid: String, slot: TimetableSlot): Result<Unit> {
        return if (slot.id.isBlank()) {
            createDocument(uid, "timetable", null, slot.toCreateMap(uid)).map { }
        } else {
            val updates = mapOf(
                "classId" to slot.classId,
                "courseId" to slot.courseId,
                "teacherId" to slot.teacherId,
                "subject" to slot.subject,
                "day" to slot.day,
                "startTime" to slot.startTime,
                "endTime" to slot.endTime,
                "classroom" to slot.classroom
            )
            updateDocument(uid, "timetable", slot.id, updates)
        }
    }

    suspend fun deleteTimetableSlot(uid: String, slotId: String): Result<Unit> =
        deleteDocument(uid, "timetable", slotId)

    // --- ANNOUNCEMENTS & NOTIFICATIONS ---
    suspend fun saveAnnouncement(uid: String, ann: Announcement): Result<Unit> {
        return if (ann.id.isBlank()) {
            val res = createDocument(uid, "announcements", null, ann.toCreateMap(uid))
            if (res.isSuccess && ann.status == "Published") {
                val notif = NotificationItem(
                    userId = uid,
                    title = "Announcement: ${ann.title}",
                    message = ann.description.take(200),
                    readStatus = false
                )
                createDocument(uid, "notifications", null, notif.toCreateMap(uid))
            }
            res.map { }
        } else {
            val updates = mapOf(
                "title" to ann.title,
                "description" to ann.description,
                "targetRole" to ann.targetRole,
                "publicationDate" to ann.publicationDate,
                "status" to ann.status
            )
            updateDocument(uid, "announcements", ann.id, updates)
        }
    }

    suspend fun deleteAnnouncement(uid: String, annId: String): Result<Unit> =
        deleteDocument(uid, "announcements", annId)

    suspend fun markNotificationRead(uid: String, notifId: String): Result<Unit> =
        updateDocument(uid, "notifications", notifId, mapOf("readStatus" to true))

    // --- MANAGED USERS ---
    suspend fun saveManagedUser(uid: String, user: ManagedUser, actorRole: String): Result<Unit> {
        return if (user.id.isBlank()) {
            createDocument(uid, "managed_users", null, user.toCreateMap(uid)).map {
                runCatching { writeAuditLogInternal(uid, actorRole, "CREATE_USER", "ManagedUser", "Created ${user.role} account for ${user.fullName}") }
            }
        } else {
            val updates = mapOf(
                "fullName" to user.fullName,
                "email" to user.email,
                "role" to user.role,
                "linkedEntityId" to user.linkedEntityId,
                "status" to user.status
            )
            updateDocument(uid, "managed_users", user.id, updates).also {
                if (it.isSuccess) {
                    runCatching { writeAuditLogInternal(uid, actorRole, "UPDATE_USER", "ManagedUser", "Updated ${user.fullName} (${user.role}, ${user.status})") }
                }
            }
        }
    }

    // --- SAMPLE DEMO DATA & CLEAR WORKSPACE ---
    suspend fun seedDemoData(uid: String): Result<Unit> {
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val today = AcademicCalculations.todayIso()
            val batch = db.batch()

            fun setInBatch(col: String, id: String, payload: Map<String, Any>) {
                batch.set(userDoc(uid).collection(col).document(id), payload)
            }

            // Courses
            val courses = listOf(
                "crs_cs" to Course(courseCode = "CS101", courseName = "Computer Science", description = "Foundations of computing, algorithms, and software systems.", duration = "2 Years", department = "Computing", teacherId = "tch_1", status = "Active"),
                "crs_se" to Course(courseCode = "SE201", courseName = "Software Engineering", description = "Agile architecture, testing, and enterprise engineering.", duration = "2 Years", department = "Computing", teacherId = "tch_1", status = "Active"),
                "crs_it" to Course(courseCode = "IT105", courseName = "Information Technology", description = "Networks, cloud infrastructure, and cybersecurity.", duration = "2 Years", department = "IT & Systems", teacherId = "tch_2", status = "Active"),
                "crs_bm" to Course(courseCode = "BM110", courseName = "Business Management", description = "Operations, organizational leadership, and strategy.", duration = "2 Years", department = "Business", teacherId = "tch_3", status = "Active")
            )
            courses.forEach { (id, c) -> setInBatch("courses", id, c.toCreateMap(uid)) }

            // Teachers
            val teachers = listOf(
                "tch_1" to Teacher(teacherId = "TCH-101", fullName = "Ahmed Khan", email = "ahmed.khan@campus.edu", phone = "+1-555-0141", address = "42 Academic Way", qualification = "MSc Computer Science", specialization = "Algorithms & Software Design", assignedCourseIds = listOf("crs_cs", "crs_se"), assignedClassIds = listOf("cls_cs_a", "cls_se_a"), joiningDate = "2023-09-01", status = "Active"),
                "tch_2" to Teacher(teacherId = "TCH-102", fullName = "Fatima Ali", email = "fatima.ali@campus.edu", phone = "+1-555-0142", address = "18 Scholars Blvd", qualification = "MEng Information Systems", specialization = "Cloud & Networking", assignedCourseIds = listOf("crs_it"), assignedClassIds = listOf("cls_it_a"), joiningDate = "2024-01-15", status = "Active"),
                "tch_3" to Teacher(teacherId = "TCH-103", fullName = "Dr. Sarah Jenkins", email = "sarah.jenkins@campus.edu", phone = "+1-555-0143", address = "9 Regent Road", qualification = "PhD Management", specialization = "Strategic Operations", assignedCourseIds = listOf("crs_bm"), assignedClassIds = listOf("cls_bm_a"), joiningDate = "2022-08-20", status = "Active")
            )
            teachers.forEach { (id, t) -> setInBatch("teachers", id, t.toCreateMap(uid)) }

            // Classes
            val classes = listOf(
                "cls_cs_a" to ClassRoom(className = "HND Computing Y2", section = "A", academicYear = "2026-2027", teacherId = "tch_1", courseId = "crs_cs", classroom = "Lab 204", capacity = 35L),
                "cls_se_a" to ClassRoom(className = "Software Eng Y2", section = "A", academicYear = "2026-2027", teacherId = "tch_1", courseId = "crs_se", classroom = "Room 301", capacity = 30L),
                "cls_it_a" to ClassRoom(className = "Info Tech Y1", section = "B", academicYear = "2026-2027", teacherId = "tch_2", courseId = "crs_it", classroom = "Net Lab 102", capacity = 30L),
                "cls_bm_a" to ClassRoom(className = "Business Mgmt Y1", section = "A", academicYear = "2026-2027", teacherId = "tch_3", courseId = "crs_bm", classroom = "Hall B", capacity = 40L)
            )
            classes.forEach { (id, c) -> setInBatch("classes", id, c.toCreateMap(uid)) }

            // Students
            val students = listOf(
                "stu_1" to Student(studentId = "STU-2026-001", admissionNumber = "ADM-1001", rollNumber = "101", fullName = "Ayesha Khan", gender = "Female", dateOfBirth = "2005-03-14", phone = "+1-555-0201", email = "ayesha.khan@student.edu", address = "14 Maple St", courseId = "crs_cs", classId = "cls_cs_a", section = "A", academicYear = "2026-2027", admissionDate = "2026-09-02", programLevel = "Undergraduate", status = "Active", parentName = "Tariq Khan", parentContact = "+1-555-0901"),
                "stu_2" to Student(studentId = "STU-2026-002", admissionNumber = "ADM-1002", rollNumber = "102", fullName = "Ali Raza", gender = "Male", dateOfBirth = "2004-11-22", phone = "+1-555-0202", email = "ali.raza@student.edu", address = "28 Pine Ave", courseId = "crs_se", classId = "cls_se_a", section = "A", academicYear = "2026-2027", admissionDate = "2026-09-03", programLevel = "Undergraduate", status = "Active", parentName = "Hassan Raza", parentContact = "+1-555-0902"),
                "stu_3" to Student(studentId = "STU-2026-003", admissionNumber = "ADM-1003", rollNumber = "103", fullName = "Sara Ahmed", gender = "Female", dateOfBirth = "2005-07-08", phone = "+1-555-0203", email = "sara.ahmed@student.edu", address = "77 Cedar Ln", courseId = "crs_it", classId = "cls_it_a", section = "B", academicYear = "2026-2027", admissionDate = "2026-09-05", programLevel = "Diploma", status = "Active", parentName = "Nadia Ahmed", parentContact = "+1-555-0903"),
                "stu_4" to Student(studentId = "STU-2026-004", admissionNumber = "ADM-1004", rollNumber = "104", fullName = "Usman Tariq", gender = "Male", dateOfBirth = "2003-01-19", phone = "+1-555-0204", email = "usman.tariq@student.edu", address = "5 Birch Rd", courseId = "crs_cs", classId = "cls_cs_a", section = "A", academicYear = "2026-2027", admissionDate = "2026-10-12", programLevel = "Postgraduate", status = "Active", parentName = "Imran Tariq", parentContact = "+1-555-0904"),
                "stu_5" to Student(studentId = "STU-2026-005", admissionNumber = "ADM-1005", rollNumber = "105", fullName = "Maya Patel", gender = "Female", dateOfBirth = "2005-09-30", phone = "+1-555-0205", email = "maya.patel@student.edu", address = "63 Elm Court", courseId = "crs_bm", classId = "cls_bm_a", section = "A", academicYear = "2026-2027", admissionDate = "2026-11-18", programLevel = "Undergraduate", status = "Pending", parentName = "Raj Patel", parentContact = "+1-555-0905"),
                "stu_6" to Student(studentId = "STU-2026-006", admissionNumber = "ADM-1006", rollNumber = "106", fullName = "Daniel Brooks", gender = "Male", dateOfBirth = "2004-05-11", phone = "+1-555-0206", email = "daniel.brooks@student.edu", address = "91 Willow Dr", courseId = "crs_cs", classId = "cls_cs_a", section = "A", academicYear = "2026-2027", admissionDate = "2026-11-28", programLevel = "Undergraduate", status = "Active", parentName = "Claire Brooks", parentContact = "+1-555-0906")
            )
            students.forEach { (id, s) -> setInBatch("students", id, s.toCreateMap(uid)) }

            // Today's Attendance
            val attendance = listOf(
                AttendanceRecord(studentId = "stu_1", classId = "cls_cs_a", courseId = "crs_cs", date = today, status = "Present", remarks = "On time", recordedBy = "Administrator"),
                AttendanceRecord(studentId = "stu_4", classId = "cls_cs_a", courseId = "crs_cs", date = today, status = "Present", remarks = "Lab attendance", recordedBy = "Administrator"),
                AttendanceRecord(studentId = "stu_6", classId = "cls_cs_a", courseId = "crs_cs", date = today, status = "Late", remarks = "Arrived 10m late", recordedBy = "Administrator"),
                AttendanceRecord(studentId = "stu_2", classId = "cls_se_a", courseId = "crs_se", date = today, status = "Present", remarks = "", recordedBy = "Administrator"),
                AttendanceRecord(studentId = "stu_3", classId = "cls_it_a", courseId = "crs_it", date = today, status = "Present", remarks = "", recordedBy = "Administrator"),
                AttendanceRecord(studentId = "stu_5", classId = "cls_bm_a", courseId = "crs_bm", date = today, status = "Excused", remarks = "Medical note", recordedBy = "Administrator")
            )
            attendance.forEach { a ->
                val docId = AcademicCalculations.sanitizeDocId("${a.date}_${a.classId}_${a.studentId}")
                setInBatch("attendance", docId, a.toCreateMap(uid))
            }

            // Examinations
            val exams = listOf(
                "ex_1" to Examination(examCode = "EX-CS22", examName = "Application Development Midterm", examType = "Midterm", courseId = "crs_cs", classId = "cls_cs_a", subject = "Application Development", examDate = "2026-11-20", totalMarks = 100L, passingMarks = 50L),
                "ex_2" to Examination(examCode = "EX-SE20", examName = "Software Architecture Quiz", examType = "Quiz", courseId = "crs_se", classId = "cls_se_a", subject = "Software Architecture", examDate = "2026-11-25", totalMarks = 100L, passingMarks = 50L),
                "ex_3" to Examination(examCode = "EX-IT10", examName = "Network Security Practical", examType = "Practical Examination", courseId = "crs_it", classId = "cls_it_a", subject = "Network Security", examDate = "2026-11-28", totalMarks = 100L, passingMarks = 50L)
            )
            exams.forEach { (id, e) -> setInBatch("examinations", id, e.toCreateMap(uid)) }

            // Marks
            val marks = listOf(
                MarkRecord(studentId = "stu_1", examinationId = "ex_1", courseId = "crs_cs", subject = "Application Development", obtainedMarks = 92.0, totalMarks = 100.0, percentage = 92.0, grade = "A+", passed = true, remarks = "Distinction work"),
                MarkRecord(studentId = "stu_4", examinationId = "ex_1", courseId = "crs_cs", subject = "Application Development", obtainedMarks = 81.0, totalMarks = 100.0, percentage = 81.0, grade = "A", passed = true, remarks = "Solid implementation"),
                MarkRecord(studentId = "stu_6", examinationId = "ex_1", courseId = "crs_cs", subject = "Application Development", obtainedMarks = 68.0, totalMarks = 100.0, percentage = 68.0, grade = "C", passed = true, remarks = "Merit pass"),
                MarkRecord(studentId = "stu_2", examinationId = "ex_2", courseId = "crs_se", subject = "Software Architecture", obtainedMarks = 85.0, totalMarks = 100.0, percentage = 85.0, grade = "A", passed = true, remarks = "Clean modular diagrams"),
                MarkRecord(studentId = "stu_3", examinationId = "ex_3", courseId = "crs_it", subject = "Network Security", obtainedMarks = 76.0, totalMarks = 100.0, percentage = 76.0, grade = "B", passed = true, remarks = "Good firewall lab")
            )
            marks.forEach { m ->
                val docId = AcademicCalculations.sanitizeDocId("${m.examinationId}_${m.studentId}")
                setInBatch("marks", docId, m.toCreateMap(uid))
            }

            // Fees
            val fees = listOf(
                "fee_1" to FeeRecord(feeCode = "FEE-2026-01", studentId = "stu_1", studentName = "Ayesha Khan", feeType = "Tuition Fee", totalAmount = 1800.0, paidAmount = 1800.0, remainingAmount = 0.0, dueDate = "2026-12-15", paymentDate = "2026-11-10", status = "Paid"),
                "fee_2" to FeeRecord(feeCode = "FEE-2026-02", studentId = "stu_2", studentName = "Ali Raza", feeType = "Tuition Fee", totalAmount = 1800.0, paidAmount = 1000.0, remainingAmount = 800.0, dueDate = "2026-12-20", paymentDate = "2026-11-15", status = "Partially Paid"),
                "fee_3" to FeeRecord(feeCode = "FEE-2026-03", studentId = "stu_3", studentName = "Sara Ahmed", feeType = "Examination Fee", totalAmount = 250.0, paidAmount = 0.0, remainingAmount = 250.0, dueDate = "2026-12-30", paymentDate = "", status = "Unpaid")
            )
            fees.forEach { (id, f) -> setInBatch("fees", id, f.toCreateMap(uid)) }

            // Timetable
            val slots = listOf(
                "tt_1" to TimetableSlot(classId = "cls_cs_a", courseId = "crs_cs", teacherId = "tch_1", subject = "Application Development", day = "Monday", startTime = "09:00", endTime = "10:30", classroom = "Lab 204"),
                "tt_2" to TimetableSlot(classId = "cls_se_a", courseId = "crs_se", teacherId = "tch_1", subject = "Software Architecture", day = "Tuesday", startTime = "11:00", endTime = "12:30", classroom = "Room 301"),
                "tt_3" to TimetableSlot(classId = "cls_it_a", courseId = "crs_it", teacherId = "tch_2", subject = "Network Security", day = "Wednesday", startTime = "10:00", endTime = "11:30", classroom = "Net Lab 102"),
                "tt_4" to TimetableSlot(classId = "cls_bm_a", courseId = "crs_bm", teacherId = "tch_3", subject = "Organizational Strategy", day = "Thursday", startTime = "14:00", endTime = "15:30", classroom = "Hall B")
            )
            slots.forEach { (id, s) -> setInBatch("timetable", id, s.toCreateMap(uid)) }

            // Announcements
            val announcements = listOf(
                "ann_1" to Announcement(title = "Final Examination Timetable Published", description = "HND Level 5 examination schedules are now active under the Timetable and Examinations tabs.", targetRole = "All", publicationDate = today, status = "Published"),
                "ann_2" to Announcement(title = "Unit 22 Project Submission Reminder", description = "All Computing students must submit their Application Development project portfolio by Friday.", targetRole = "Student", publicationDate = today, status = "Published"),
                "ann_3" to Announcement(title = "Faculty Grading Moderation Meeting", description = "Teachers please finalize midterm marks before the moderation review.", targetRole = "Teacher", publicationDate = today, status = "Published")
            )
            announcements.forEach { (id, a) -> setInBatch("announcements", id, a.toCreateMap(uid)) }

            // Notifications
            val notifs = listOf(
                "not_1" to NotificationItem(title = "Sample Dataset Loaded", message = "Demonstration records for students, teachers, attendance, marks, and fees are ready.", readStatus = false),
                "not_2" to NotificationItem(title = "1 Pending Admission", message = "Maya Patel (STU-2026-005) is awaiting enrollment approval.", readStatus = false)
            )
            notifs.forEach { (id, n) -> setInBatch("notifications", id, n.toCreateMap(uid)) }

            // Managed Users
            val managedUsers = listOf(
                "mu_admin" to ManagedUser(fullName = "Institution Administrator", email = auth.currentUser?.email ?: "admin@campus.edu", role = "Administrator", linkedEntityId = "", status = "Active"),
                "mu_tch1" to ManagedUser(fullName = "Ahmed Khan", email = "ahmed.khan@campus.edu", role = "Teacher", linkedEntityId = "tch_1", status = "Active"),
                "mu_stu1" to ManagedUser(fullName = "Ayesha Khan", email = "ayesha.khan@student.edu", role = "Student", linkedEntityId = "stu_1", status = "Active")
            )
            managedUsers.forEach { (id, u) -> setInBatch("managed_users", id, u.toCreateMap(uid)) }

            batch.commit().await()
            writeAuditLogInternal(uid, "Administrator", "SEED_DEMO", "Workspace", "Loaded sample demonstration dataset")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/seed")
            Result.failure(e)
        }
    }

    suspend fun clearAllWorkspaceData(uid: String): Result<Unit> {
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid)
            val collections = listOf(
                "students", "teachers", "courses", "classes", "attendance",
                "examinations", "marks", "fees", "timetable", "announcements",
                "notifications", "managed_users", "audit_logs"
            )
            for (col in collections) {
                val snap = userDoc(uid).collection(col).get().await()
                if (!snap.isEmpty) {
                    val chunks = snap.documents.chunked(400)
                    for (chunk in chunks) {
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
