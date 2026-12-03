package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Student
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.viewmodel.WorkspaceData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentsScreen(
    data: WorkspaceData,
    onSaveStudent: (Student) -> Unit,
    onDeleteStudent: (Student) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val role = data.currentRole
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var courseFilter by remember { mutableStateOf("All") }
    var sortAsc by remember { mutableStateOf(true) }
    var page by remember { mutableIntStateOf(0) }
    val pageSize = 8

    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var viewingStudent by remember { mutableStateOf<Student?>(null) }
    var deletingStudent by remember { mutableStateOf<Student?>(null) }

    val baseList = remember(data.students, role, data.profile.activeLinkedId) {
        if (role == UserRole.Student && data.profile.activeLinkedId.isNotBlank()) {
            data.students.filter { it.id == data.profile.activeLinkedId || it.studentId == data.profile.activeLinkedId }
        } else {
            data.students
        }
    }

    val filtered = remember(baseList, query, statusFilter, courseFilter, sortAsc) {
        baseList.filter { s ->
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                s.fullName.lowercase().contains(q) ||
                s.studentId.lowercase().contains(q) ||
                s.admissionNumber.lowercase().contains(q) ||
                s.rollNumber.lowercase().contains(q) ||
                s.email.lowercase().contains(q) ||
                s.courseId.lowercase().contains(q)
            val matchesStatus = statusFilter == "All" || s.status == statusFilter
            val matchesCourse = courseFilter == "All" || s.courseId == courseFilter
            matchesQuery && matchesStatus && matchesCourse
        }.let { list ->
            if (sortAsc) list.sortedBy { it.fullName.lowercase() } else list.sortedByDescending { it.fullName.lowercase() }
        }
    }

    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = filtered.drop(safePage * pageSize).take(pageSize)

    Scaffold(
        floatingActionButton = {
            if (role == UserRole.Administrator) {
                FloatingActionButton(
                    onClick = {
                        val nextNum = (data.students.size + 1).toString().padStart(3, '0')
                        editingStudent = Student(
                            studentId = "STU-2026-$nextNum",
                            admissionNumber = "ADM-10$nextNum",
                            rollNumber = "1$nextNum",
                            academicYear = data.profile.academicYear,
                            admissionDate = AcademicCalculations.todayIso(),
                            courseId = data.courses.firstOrNull()?.id.orEmpty(),
                            classId = data.classes.firstOrNull()?.id.orEmpty()
                        )
                    },
                    modifier = Modifier.testTag("add_student_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Student")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Student Records", style = MaterialTheme.typography.headlineSmall)
                        Text("${filtered.size} student(s) matching filters", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            val rows = filtered.map { s ->
                                val cName = data.courses.firstOrNull { it.id == s.courseId }?.courseName ?: s.courseId
                                val clsName = data.classes.firstOrNull { it.id == s.classId }?.className ?: s.classId
                                listOf(s.studentId, s.admissionNumber, s.fullName, s.rollNumber, cName, clsName, s.email, s.status)
                            }
                            ExportHelper.exportCsv(
                                context,
                                "Students_Export",
                                listOf("Student ID", "Admission No", "Full Name", "Roll No", "Course", "Class", "Email", "Status"),
                                rows
                            ).onSuccess { onMessage("Student CSV ready to share.") }
                                .onFailure { onMessage("Export failed: ${it.localizedMessage}") }
                        },
                        modifier = Modifier.testTag("export_students_csv_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV")
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; page = 0 },
                    label = { Text("Search name, ID, admission, roll, email") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_students_input")
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Active", "Pending", "Graduated", "Inactive", "Suspended", "Transferred").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st; page = 0 },
                            label = { Text(st) }
                        )
                    }
                    FilterChip(
                        selected = !sortAsc,
                        onClick = { sortAsc = !sortAsc },
                        label = { Text(if (sortAsc) "Sort: A-Z" else "Sort: Z-A") }
                    )
                }
            }

            if (data.courses.isNotEmpty()) {
                item {
                    val courseOptions = listOf("All" to "All Courses") + data.courses.map { it.id to it.courseName }
                    AppDropdownField(
                        label = "Filter by Course",
                        selectedValue = courseFilter,
                        options = courseOptions,
                        onOptionSelected = { courseFilter = it; page = 0 }
                    )
                }
            }

            if (pageItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Person,
                        title = "No Students Found",
                        message = if (data.students.isEmpty()) "Add your first student or load Sample Demo Data from the Dashboard." else "Try adjusting your search query or filters."
                    )
                }
            } else {
                items(pageItems, key = { it.id.ifBlank { it.studentId } }) { student ->
                    val courseName = data.courses.firstOrNull { it.id == student.courseId }?.courseName ?: student.courseId
                    val className = data.classes.firstOrNull { it.id == student.classId }?.let { "${it.className} (${it.section})" } ?: student.classId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewingStudent = student },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (student.photoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(student.photoUri),
                                    contentDescription = student.fullName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = student.fullName.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(student.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    StatusPill(student.status)
                                }
                                Text("${student.studentId} • Roll ${student.rollNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$courseName • $className", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text(student.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(onClick = { viewingStudent = student }) {
                                    Icon(Icons.Filled.Visibility, contentDescription = "View Student")
                                }
                                if (role == UserRole.Administrator || (role == UserRole.Student && student.id == data.profile.activeLinkedId)) {
                                    IconButton(onClick = { editingStudent = student }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Student")
                                    }
                                }
                                if (role == UserRole.Administrator) {
                                    IconButton(onClick = { deletingStudent = student }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Student", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                if (totalPages > 1) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = { if (safePage > 0) page = safePage - 1 }, enabled = safePage > 0) {
                                Text("Previous")
                            }
                            Text("Page ${safePage + 1} of $totalPages", style = MaterialTheme.typography.labelMedium)
                            OutlinedButton(onClick = { if (safePage < totalPages - 1) page = safePage + 1 }, enabled = safePage < totalPages - 1) {
                                Text("Next")
                            }
                        }
                    }
                }
            }
        }
    }

    editingStudent?.let { draft ->
        StudentFormDialog(
            initial = draft,
            data = data,
            isStudentSelfEdit = role == UserRole.Student,
            onDismiss = { editingStudent = null },
            onSave = { saved ->
                onSaveStudent(saved)
                editingStudent = null
            }
        )
    }

    viewingStudent?.let { s ->
        val courseName = data.courses.firstOrNull { it.id == s.courseId }?.courseName ?: s.courseId
        val className = data.classes.firstOrNull { it.id == s.classId }?.let { "${it.className} - ${it.section}" } ?: s.classId
        AlertDialog(
            onDismissRequest = { viewingStudent = null },
            title = { Text(s.fullName) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Student ID: ${s.studentId}", style = MaterialTheme.typography.bodyMedium)
                    Text("Admission No: ${s.admissionNumber} | Roll: ${s.rollNumber}", style = MaterialTheme.typography.bodyMedium)
                    Text("Status: ${s.status} | Level: ${s.programLevel}", style = MaterialTheme.typography.bodyMedium)
                    Text("Course: $courseName", style = MaterialTheme.typography.bodyMedium)
                    Text("Class: $className (${s.academicYear})", style = MaterialTheme.typography.bodyMedium)
                    Text("Email: ${s.email}", style = MaterialTheme.typography.bodyMedium)
                    Text("Phone: ${s.phone.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("DOB: ${s.dateOfBirth.ifBlank { "N/A" }} | Gender: ${s.gender}", style = MaterialTheme.typography.bodyMedium)
                    Text("Address: ${s.address.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Guardian: ${s.parentName.ifBlank { "N/A" }} (${s.parentContact.ifBlank { "N/A" }})", style = MaterialTheme.typography.bodyMedium)
                    if (role == UserRole.Administrator && s.medicalNotes.isNotBlank()) {
                        Text("Authorized Notes: ${s.medicalNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { viewingStudent = null }) { Text("Close") } }
        )
    }

    deletingStudent?.let { s ->
        ConfirmActionDialog(
            title = "Delete Student Record?",
            message = "Remove ${s.fullName} (${s.studentId}) permanently?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteStudent(s)
                deletingStudent = null
            },
            onDismiss = { deletingStudent = null }
        )
    }
}

@Composable
private fun StudentFormDialog(
    initial: Student,
    data: WorkspaceData,
    isStudentSelfEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var studentId by remember { mutableStateOf(initial.studentId) }
    var admissionNumber by remember { mutableStateOf(initial.admissionNumber) }
    var rollNumber by remember { mutableStateOf(initial.rollNumber) }
    var email by remember { mutableStateOf(initial.email) }
    var phone by remember { mutableStateOf(initial.phone) }
    var address by remember { mutableStateOf(initial.address) }
    var gender by remember { mutableStateOf(initial.gender) }
    var dob by remember { mutableStateOf(initial.dateOfBirth) }
    var courseId by remember { mutableStateOf(initial.courseId) }
    var classId by remember { mutableStateOf(initial.classId) }
    var programLevel by remember { mutableStateOf(initial.programLevel) }
    var status by remember { mutableStateOf(initial.status) }
    var parentName by remember { mutableStateOf(initial.parentName) }
    var parentContact by remember { mutableStateOf(initial.parentContact) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Enroll New Student" else "Edit Student Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri.isBlank()) "Choose Profile Photo" else "Photo Selected (Change)")
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, enabled = !isStudentSelfEdit, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = studentId, onValueChange = { studentId = it }, label = { Text("Student ID *") }, enabled = !isStudentSelfEdit, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = admissionNumber, onValueChange = { admissionNumber = it }, label = { Text("Admission Number *") }, enabled = !isStudentSelfEdit, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = rollNumber, onValueChange = { rollNumber = it }, label = { Text("Roll Number *") }, enabled = !isStudentSelfEdit, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Home Address") }, modifier = Modifier.fillMaxWidth())

                if (!isStudentSelfEdit) {
                    AppDropdownField(
                        label = "Gender",
                        selectedValue = gender,
                        options = listOf("Female" to "Female", "Male" to "Male", "Other" to "Other"),
                        onOptionSelected = { gender = it }
                    )
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    if (data.courses.isNotEmpty()) {
                        AppDropdownField(
                            label = "Course *",
                            selectedValue = courseId,
                            options = data.courses.map { it.id to "${it.courseCode} - ${it.courseName}" },
                            onOptionSelected = { courseId = it }
                        )
                    } else {
                        OutlinedTextField(value = courseId, onValueChange = { courseId = it }, label = { Text("Course ID *") }, modifier = Modifier.fillMaxWidth())
                    }
                    if (data.classes.isNotEmpty()) {
                        AppDropdownField(
                            label = "Class *",
                            selectedValue = classId,
                            options = data.classes.map { it.id to "${it.className} (${it.section})" },
                            onOptionSelected = { classId = it }
                        )
                    } else {
                        OutlinedTextField(value = classId, onValueChange = { classId = it }, label = { Text("Class ID *") }, modifier = Modifier.fillMaxWidth())
                    }
                    AppDropdownField(
                        label = "Program Level",
                        selectedValue = programLevel,
                        options = listOf("Undergraduate" to "Undergraduate", "Postgraduate" to "Postgraduate", "Diploma" to "Diploma"),
                        onOptionSelected = { programLevel = it }
                    )
                    AppDropdownField(
                        label = "Student Status",
                        selectedValue = status,
                        options = listOf("Active", "Pending", "Inactive", "Graduated", "Suspended", "Transferred").map { it to it },
                        onOptionSelected = { status = it }
                    )
                    OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent / Guardian Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = parentContact, onValueChange = { parentContact = it }, label = { Text("Parent Contact") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            fullName = fullName.trim(),
                            studentId = studentId.trim(),
                            admissionNumber = admissionNumber.trim(),
                            rollNumber = rollNumber.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            address = address.trim(),
                            gender = gender,
                            dateOfBirth = dob.trim(),
                            courseId = courseId.trim(),
                            classId = classId.trim(),
                            programLevel = programLevel,
                            status = status,
                            parentName = parentName.trim(),
                            parentContact = parentContact.trim(),
                            photoUri = photoUri
                        )
                    )
                },
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
