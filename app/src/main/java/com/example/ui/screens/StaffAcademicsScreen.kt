package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ClassRoom
import com.example.model.Course
import com.example.model.Teacher
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.viewmodel.WorkspaceData

@Composable
fun TeachersScreen(
    data: WorkspaceData,
    onSaveTeacher: (Teacher) -> Unit,
    onDeleteTeacher: (Teacher) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isAdmin = data.currentRole == UserRole.Administrator
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Teacher?>(null) }
    var deleting by remember { mutableStateOf<Teacher?>(null) }

    val filtered = remember(data.teachers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) data.teachers
        else data.teachers.filter {
            it.fullName.lowercase().contains(q) ||
                it.teacherId.lowercase().contains(q) ||
                it.specialization.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        val n = (data.teachers.size + 1).toString().padStart(2, '0')
                        editing = Teacher(
                            teacherId = "TCH-1$n",
                            joiningDate = AcademicCalculations.todayIso()
                        )
                    },
                    modifier = Modifier.testTag("add_teacher_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add Teacher") }
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Teachers & Faculty", style = MaterialTheme.typography.headlineSmall)
                        Text("${filtered.size} faculty member(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = {
                        ExportHelper.exportCsv(
                            context,
                            "Teachers_Export",
                            listOf("Teacher ID", "Name", "Email", "Qualification", "Specialization", "Status"),
                            filtered.map { listOf(it.teacherId, it.fullName, it.email, it.qualification, it.specialization, it.status) }
                        ).onSuccess { onMessage("Teachers CSV ready.") }
                    }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CSV")
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search teachers by name, ID, or specialization") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.School,
                        title = "No Teachers Recorded",
                        message = "Add teachers to assign courses, classes, and timetables."
                    )
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.teacherId } }) { teacher ->
                    val courseCount = data.courses.count { it.teacherId == teacher.id }
                    val classCount = data.classes.count { it.teacherId == teacher.id }
                    val slotCount = data.timetable.count { it.teacherId == teacher.id }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(teacher.fullName.take(2).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(teacher.fullName, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(teacher.status)
                                }
                                Text("${teacher.teacherId} • ${teacher.qualification}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Specialization: ${teacher.specialization}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("Workload: $courseCount course(s) • $classCount class(es) • $slotCount weekly slot(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isAdmin) {
                                IconButton(onClick = { editing = teacher }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Teacher")
                                }
                                IconButton(onClick = { deleting = teacher }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Teacher", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var teacherId by remember { mutableStateOf(draft.teacherId) }
        var fullName by remember { mutableStateOf(draft.fullName) }
        var email by remember { mutableStateOf(draft.email) }
        var phone by remember { mutableStateOf(draft.phone) }
        var qualification by remember { mutableStateOf(draft.qualification) }
        var specialization by remember { mutableStateOf(draft.specialization) }
        var status by remember { mutableStateOf(draft.status) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Add Teacher" else "Edit Teacher") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = teacherId, onValueChange = { teacherId = it }, label = { Text("Teacher ID *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qualification, onValueChange = { qualification = it }, label = { Text("Qualification *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = specialization, onValueChange = { specialization = it }, label = { Text("Specialization *") }, modifier = Modifier.fillMaxWidth())
                    AppDropdownField(
                        label = "Employment Status",
                        selectedValue = status,
                        options = listOf("Active", "On Leave", "Inactive").map { it to it },
                        onOptionSelected = { status = it }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveTeacher(draft.copy(teacherId = teacherId.trim(), fullName = fullName.trim(), email = email.trim(), phone = phone.trim(), qualification = qualification.trim(), specialization = specialization.trim(), status = status))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    deleting?.let { t ->
        ConfirmActionDialog(
            title = "Delete Teacher?",
            message = "Remove ${t.fullName} from faculty records?",
            confirmLabel = "Delete",
            onConfirm = { onDeleteTeacher(t); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
fun CoursesScreen(
    data: WorkspaceData,
    onSaveCourse: (Course) -> Unit,
    onDeleteCourse: (Course) -> Unit
) {
    val isAdmin = data.currentRole == UserRole.Administrator
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Course?>(null) }
    var deleting by remember { mutableStateOf<Course?>(null) }

    val filtered = remember(data.courses, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) data.courses
        else data.courses.filter {
            it.courseName.lowercase().contains(q) || it.courseCode.lowercase().contains(q) || it.department.lowercase().contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = { editing = Course(teacherId = data.teachers.firstOrNull()?.id.orEmpty()) },
                    modifier = Modifier.testTag("add_course_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add Course") }
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Courses & Programs", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search course code, name, or department") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Filled.MenuBook, "No Courses", "Create academic courses like Computer Science or Business Management.")
                }
            } else {
                items(filtered, key = { it.id.ifBlank { it.courseCode } }) { course ->
                    val enrolled = data.students.count { it.courseId == course.id }
                    val teacherName = data.teachers.firstOrNull { it.id == course.teacherId }?.fullName ?: "Unassigned"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${course.courseCode} — ${course.courseName}", style = MaterialTheme.typography.titleMedium)
                                    StatusPill(course.status)
                                }
                                Text("${course.department} • Duration: ${course.duration}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Lead Faculty: $teacherName • Enrolled: $enrolled student(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                if (course.description.isNotBlank()) {
                                    Text(course.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                            }
                            if (isAdmin) {
                                IconButton(onClick = { editing = course }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Course") }
                                IconButton(onClick = { deleting = course }) { Icon(Icons.Filled.Delete, contentDescription = "Delete Course", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var code by remember { mutableStateOf(draft.courseCode) }
        var name by remember { mutableStateOf(draft.courseName) }
        var dept by remember { mutableStateOf(draft.department) }
        var duration by remember { mutableStateOf(draft.duration) }
        var desc by remember { mutableStateOf(draft.description) }
        var teacherId by remember { mutableStateOf(draft.teacherId) }
        var status by remember { mutableStateOf(draft.status) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Create Course" else "Edit Course") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Course Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    if (data.teachers.isNotEmpty()) {
                        AppDropdownField(
                            label = "Assigned Teacher",
                            selectedValue = teacherId,
                            options = data.teachers.map { it.id to it.fullName },
                            onOptionSelected = { teacherId = it }
                        )
                    }
                    AppDropdownField("Status", status, listOf("Active" to "Active", "Inactive" to "Inactive")) { status = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCourse(draft.copy(courseCode = code.trim(), courseName = name.trim(), department = dept.trim(), duration = duration.trim(), description = desc.trim(), teacherId = teacherId, status = status))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    deleting?.let { c ->
        ConfirmActionDialog("Delete Course?", "Delete ${c.courseName}?", "Delete", true, { onDeleteCourse(c); deleting = null }, { deleting = null })
    }
}

@Composable
fun ClassesScreen(
    data: WorkspaceData,
    onSaveClass: (ClassRoom) -> Unit,
    onDeleteClass: (ClassRoom) -> Unit
) {
    val isAdmin = data.currentRole == UserRole.Administrator
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<ClassRoom?>(null) }
    var deleting by remember { mutableStateOf<ClassRoom?>(null) }

    val filtered = remember(data.classes, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) data.classes
        else data.classes.filter { it.className.lowercase().contains(q) || it.section.lowercase().contains(q) || it.classroom.lowercase().contains(q) }
    }

    Scaffold(
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        editing = ClassRoom(
                            academicYear = data.profile.academicYear,
                            courseId = data.courses.firstOrNull()?.id.orEmpty(),
                            teacherId = data.teachers.firstOrNull()?.id.orEmpty()
                        )
                    },
                    modifier = Modifier.testTag("add_class_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add Class") }
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Classes & Sections", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search classes, sections, or rooms") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Class, "No Classes Configured", "Create classes and set capacity limits for enrollment.") }
            } else {
                items(filtered, key = { it.id.ifBlank { it.className + it.section } }) { cls ->
                    val enrolled = data.students.count { it.classId == cls.id && it.status == "Active" }
                    val ratio = (enrolled.toFloat() / cls.capacity.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                    val courseName = data.courses.firstOrNull { it.id == cls.courseId }?.courseName ?: cls.courseId
                    val teacherName = data.teachers.firstOrNull { it.id == cls.teacherId }?.fullName ?: "Unassigned"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${cls.className} • Section ${cls.section}", style = MaterialTheme.typography.titleMedium)
                                    Text("$courseName • Room ${cls.classroom.ifBlank { "TBD" }} • $teacherName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (isAdmin) {
                                    IconButton(onClick = { editing = cls }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Class") }
                                    IconButton(onClick = { deleting = cls }) { Icon(Icons.Filled.Delete, contentDescription = "Delete Class", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Seat Occupancy", style = MaterialTheme.typography.labelSmall)
                                Text("$enrolled / ${cls.capacity} enrolled", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var name by remember { mutableStateOf(draft.className) }
        var section by remember { mutableStateOf(draft.section) }
        var room by remember { mutableStateOf(draft.classroom) }
        var capacity by remember { mutableStateOf(draft.capacity.toString()) }
        var courseId by remember { mutableStateOf(draft.courseId) }
        var teacherId by remember { mutableStateOf(draft.teacherId) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Create Class" else "Edit Class") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Class Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Classroom") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Max Capacity *") }, modifier = Modifier.fillMaxWidth())
                    if (data.courses.isNotEmpty()) {
                        AppDropdownField("Course *", courseId, data.courses.map { it.id to it.courseName }) { courseId = it }
                    } else {
                        OutlinedTextField(value = courseId, onValueChange = { courseId = it }, label = { Text("Course ID *") }, modifier = Modifier.fillMaxWidth())
                    }
                    if (data.teachers.isNotEmpty()) {
                        AppDropdownField("Class Teacher", teacherId, data.teachers.map { it.id to it.fullName }) { teacherId = it }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveClass(draft.copy(className = name.trim(), section = section.trim(), classroom = room.trim(), capacity = capacity.toLongOrNull() ?: 30L, courseId = courseId, teacherId = teacherId))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    deleting?.let { cls ->
        ConfirmActionDialog("Delete Class?", "Delete ${cls.className} (${cls.section})?", "Delete", true, { onDeleteClass(cls); deleting = null }, { deleting = null })
    }
}
