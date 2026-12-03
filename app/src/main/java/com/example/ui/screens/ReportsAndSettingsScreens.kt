package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ManagedUser
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentRed
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.util.GradingScale
import com.example.viewmodel.WorkspaceData
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    data: WorkspaceData,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var dateRange by remember { mutableStateOf("This Year") }

    val categories = listOf(
        "Student Enrollment Report",
        "Attendance Report",
        "Academic Performance Report",
        "Examination Results Report",
        "Teacher Report",
        "Course Report",
        "Fee Collection Report",
        "Class Performance Report"
    )

    fun buildReportData(category: String): Pair<List<String>, List<List<String>>> {
        val today = AcademicCalculations.todayIso()
        fun matchesRange(dateStr: String): Boolean = when (dateRange) {
            "Today" -> dateStr == today || dateStr.isBlank()
            "This Month" -> dateStr.take(7) == today.take(7) || dateStr.isBlank()
            else -> true
        }
        return when (category) {
            "Student Enrollment Report" -> listOf("Student ID", "Name", "Level", "Status", "Admission Date") to
                data.students.filter { matchesRange(it.admissionDate) }.map { listOf(it.studentId, it.fullName, it.programLevel, it.status, it.admissionDate) }
            "Attendance Report" -> listOf("Student ID", "Date", "Status", "Remarks") to
                data.attendance.filter { matchesRange(it.date) }.map { a ->
                    val st = data.students.firstOrNull { it.id == a.studentId }?.studentId ?: a.studentId
                    listOf(st, a.date, a.status, a.remarks)
                }
            "Academic Performance Report" -> listOf("Student", "Subject", "Percentage", "Grade", "Result") to
                data.marks.map { m ->
                    val st = data.students.firstOrNull { it.id == m.studentId }?.fullName ?: m.studentId
                    listOf(st, m.subject, "${m.percentage}%", m.grade, if (m.passed) "Pass" else "Fail")
                }
            "Examination Results Report" -> listOf("Exam Code", "Exam Name", "Type", "Date", "Max Marks") to
                data.examinations.filter { matchesRange(it.examDate) }.map { listOf(it.examCode, it.examName, it.examType, it.examDate, it.totalMarks.toString()) }
            "Teacher Report" -> listOf("Teacher ID", "Name", "Qualification", "Specialization", "Status") to
                data.teachers.map { listOf(it.teacherId, it.fullName, it.qualification, it.specialization, it.status) }
            "Course Report" -> listOf("Code", "Course Name", "Department", "Enrolled", "Status") to
                data.courses.map { c -> listOf(c.courseCode, c.courseName, c.department, "${data.students.count { it.courseId == c.id }}", c.status) }
            "Fee Collection Report" -> listOf("Fee Code", "Student", "Type", "Total", "Paid", "Status") to
                data.fees.map { listOf(it.feeCode, it.studentName, it.feeType, "${it.totalAmount}", "${it.paidAmount}", it.status) }
            else -> listOf("Class", "Section", "Enrolled", "Capacity", "Avg Marks") to
                data.classes.map { cls ->
                    val classStudents = data.students.filter { it.classId == cls.id }.map { it.id }.toSet()
                    val classMarks = data.marks.filter { it.studentId in classStudents }
                    val avg = if (classMarks.isNotEmpty()) "${((classMarks.map { it.percentage }.average()) * 10.0).roundToInt() / 10.0}%" else "N/A"
                    listOf(cls.className, cls.section, "${classStudents.size}", "${cls.capacity}", avg)
                }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Reports & Analytics Center", style = MaterialTheme.typography.headlineSmall)
            Text("Export live institutional records in CSV or formatted PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Today", "This Week", "This Month", "Last Month", "This Year").forEach { range ->
                    FilterChip(selected = dateRange == range, onClick = { dateRange = range }, label = { Text(range) })
                }
            }
        }
        items(categories) { category ->
            val (headers, rows) = buildReportData(category)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Assessment, contentDescription = null, tint = PrimaryPurple)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(category, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${rows.size} record(s) • Filter: $dateRange", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            ExportHelper.exportCsv(context, category, headers, rows)
                                .onSuccess { onMessage("$category CSV exported.") }
                        }) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV")
                        }
                        Button(onClick = {
                            ExportHelper.exportPdfReport(
                                context,
                                category,
                                data.profile.institutionName,
                                category,
                                "Range: $dateRange | Total Records: ${rows.size}",
                                headers,
                                rows
                            ).onSuccess { onMessage("$category PDF exported.") }
                        }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserManagementScreen(
    data: WorkspaceData,
    onSwitchRole: (UserRole, String) -> Unit,
    onSaveUser: (ManagedUser) -> Unit
) {
    val isAdmin = data.currentRole == UserRole.Administrator
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<ManagedUser?>(null) }

    Scaffold(
        floatingActionButton = {
            if (isAdmin && tab == 0) {
                FloatingActionButton(onClick = { editing = ManagedUser() }, modifier = Modifier.testTag("add_user_fab")) {
                    Icon(Icons.Filled.Add, contentDescription = "Add User")
                }
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Users & Roles") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Audit Log (${data.auditLogs.size})") })
            }
            if (tab == 0) {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = PrimaryPurple)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Role-Based Access Control (RBAC) Switcher", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("Active Access Mode: ${data.currentRole.label}. Switch role below to verify Teacher or Student permissions.", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UserRole.entries.forEach { r ->
                                        val linkedId = when (r) {
                                            UserRole.Teacher -> data.teachers.firstOrNull()?.id.orEmpty()
                                            UserRole.Student -> data.students.firstOrNull()?.id.orEmpty()
                                            UserRole.Administrator -> ""
                                        }
                                        FilterChip(
                                            selected = data.currentRole == r,
                                            onClick = { onSwitchRole(r, linkedId) },
                                            label = { Text(r.label) },
                                            modifier = Modifier.testTag("switch_role_${r.label.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (!isAdmin) {
                        item {
                            EmptyStateCard(Icons.Filled.AdminPanelSettings, "Administrator Access Required", "User directory management is restricted to Administrators. Use the RBAC switcher above to return to Administrator mode.")
                        }
                    } else if (data.managedUsers.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.AdminPanelSettings, "No Managed Users", "Create Teacher or Student accounts and assign institutional roles.") }
                    } else {
                        items(data.managedUsers, key = { it.id.ifBlank { it.email } }) { u ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                                            StatusPill(u.status)
                                        }
                                        Text("${u.email} • Role: ${u.role}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editing = u }) { Icon(Icons.Filled.Edit, contentDescription = "Edit User") }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (data.auditLogs.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.AdminPanelSettings, "No Audit Events", "Administrative mutations automatically record an audit entry.") }
                    } else {
                        items(data.auditLogs, key = { it.id.ifBlank { it.action + it.details } }) { log ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${log.action} • ${log.targetEntity}", style = MaterialTheme.typography.titleSmall, color = PrimaryPurple)
                                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                                    Text("Actor Role: ${log.actorRole}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var name by remember { mutableStateOf(draft.fullName) }
        var email by remember { mutableStateOf(draft.email) }
        var role by remember { mutableStateOf(draft.role) }
        var status by remember { mutableStateOf(draft.status) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Add User Account" else "Edit User Account") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email *") }, modifier = Modifier.fillMaxWidth())
                    AppDropdownField("Role", role, listOf("Administrator", "Teacher", "Student").map { it to it }) { role = it }
                    AppDropdownField("Account Status", status, listOf("Active" to "Active", "Inactive" to "Inactive")) { status = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveUser(draft.copy(fullName = name.trim(), email = email.trim(), role = role, status = status))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(
    data: WorkspaceData,
    onSaveSettings: (String, String, String, String, String, String, Boolean, Boolean, GradingScale) -> Unit,
    onSignOut: () -> Unit
) {
    val isAdmin = data.currentRole == UserRole.Administrator
    var fullName by remember(data.profile) { mutableStateOf(data.profile.fullName) }
    var phone by remember(data.profile) { mutableStateOf(data.profile.phone) }
    var address by remember(data.profile) { mutableStateOf(data.profile.address) }
    var institutionName by remember(data.profile) { mutableStateOf(data.profile.institutionName) }
    var academicYear by remember(data.profile) { mutableStateOf(data.profile.academicYear) }
    var dateFormat by remember(data.profile) { mutableStateOf(data.profile.dateFormat) }
    var darkMode by remember(data.isDarkMode) { mutableStateOf(data.isDarkMode) }
    var notifications by remember(data.profile) { mutableStateOf(data.profile.notificationsEnabled) }

    var aPlus by remember(data.profile) { mutableStateOf(data.profile.gradeAPlusMin.toString()) }
    var aMin by remember(data.profile) { mutableStateOf(data.profile.gradeAMin.toString()) }
    var bMin by remember(data.profile) { mutableStateOf(data.profile.gradeBMin.toString()) }
    var cMin by remember(data.profile) { mutableStateOf(data.profile.gradeCMin.toString()) }
    var dMin by remember(data.profile) { mutableStateOf(data.profile.gradeDMin.toString()) }

    var showSignOutConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Profile", style = MaterialTheme.typography.headlineSmall)
            Text("Signed in as ${data.profile.email} (${data.currentRole.label})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Profile Details", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Application & Grading Configuration", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = institutionName, onValueChange = { institutionName = it }, label = { Text("Institution Name") }, enabled = isAdmin, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("Academic Year") }, enabled = isAdmin, modifier = Modifier.fillMaxWidth())
                    AppDropdownField("Date Format", dateFormat, listOf("yyyy-MM-dd", "dd/MM/yyyy", "MM/dd/yyyy").map { it to it }) { if (isAdmin) dateFormat = it }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Dark Theme", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = darkMode, onCheckedChange = { darkMode = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("In-App Notifications", style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = notifications, onCheckedChange = { notifications = it })
                    }
                    if (isAdmin) {
                        Text("Grading Scale Minimum Percentages", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = aPlus, onValueChange = { aPlus = it }, label = { Text("A+") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = aMin, onValueChange = { aMin = it }, label = { Text("A") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = bMin, onValueChange = { bMin = it }, label = { Text("B") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cMin, onValueChange = { cMin = it }, label = { Text("C") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = dMin, onValueChange = { dMin = it }, label = { Text("D") }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    val scale = GradingScale(
                        aPlusMin = (aPlus.toIntOrNull() ?: 90).coerceIn(0, 100),
                        aMin = (aMin.toIntOrNull() ?: 80).coerceIn(0, 100),
                        bMin = (bMin.toIntOrNull() ?: 70).coerceIn(0, 100),
                        cMin = (cMin.toIntOrNull() ?: 60).coerceIn(0, 100),
                        dMin = (dMin.toIntOrNull() ?: 50).coerceIn(0, 100)
                    )
                    onSaveSettings(fullName.trim(), phone.trim(), address.trim(), institutionName.trim(), academicYear.trim(), dateFormat, darkMode, notifications, scale)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_settings_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Settings")
            }
        }
        item {
            Button(
                onClick = { showSignOutConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = PureWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showSignOutConfirm) {
        ConfirmActionDialog(
            title = "Sign Out?",
            message = "You will be returned to the Google Sign-In screen. Your cloud data remains safely stored.",
            confirmLabel = "Sign Out",
            onConfirm = {
                showSignOutConfirm = false
                onSignOut()
            },
            onDismiss = { showSignOutConfirm = false }
        )
    }
}
