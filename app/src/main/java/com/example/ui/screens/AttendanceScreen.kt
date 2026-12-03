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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AttendanceRecord
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRed
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.viewmodel.WorkspaceData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendanceScreen(
    data: WorkspaceData,
    onSaveAttendance: (List<AttendanceRecord>) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val role = data.currentRole
    var selectedDate by remember { mutableStateOf(AcademicCalculations.todayIso()) }
    var selectedClassId by remember(data.classes) {
        mutableStateOf(data.classes.firstOrNull()?.id.orEmpty())
    }

    val enrolledInClass = remember(data.students, selectedClassId, role, data.profile.activeLinkedId) {
        val list = if (selectedClassId.isBlank()) data.students else data.students.filter { it.classId == selectedClassId }
        if (role == UserRole.Student && data.profile.activeLinkedId.isNotBlank()) {
            list.filter { it.id == data.profile.activeLinkedId || it.studentId == data.profile.activeLinkedId }
        } else {
            list
        }
    }

    // Track in-progress status per student for selected date & class
    val statusDrafts = remember(selectedDate, selectedClassId, data.attendance) {
        mutableStateMapOf<String, String>().apply {
            enrolledInClass.forEach { st ->
                val existing = data.attendance.firstOrNull {
                    it.studentId == st.id && it.classId == selectedClassId && it.date == selectedDate
                }
                put(st.id, existing?.status ?: "Present")
            }
        }
    }
    val remarkDrafts = remember(selectedDate, selectedClassId, data.attendance) {
        mutableStateMapOf<String, String>().apply {
            enrolledInClass.forEach { st ->
                val existing = data.attendance.firstOrNull {
                    it.studentId == st.id && it.classId == selectedClassId && it.date == selectedDate
                }
                put(st.id, existing?.remarks ?: "")
            }
        }
    }

    val filteredHistory = remember(data.attendance, selectedClassId, role, data.profile.activeLinkedId) {
        data.attendance.filter { rec ->
            val matchesClass = selectedClassId.isBlank() || rec.classId == selectedClassId
            val matchesStudent = role != UserRole.Student || data.profile.activeLinkedId.isBlank() || rec.studentId == data.profile.activeLinkedId
            matchesClass && matchesStudent
        }
    }
    val summary = remember(filteredHistory) { AcademicCalculations.summarizeAttendance(filteredHistory) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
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
                    Text("Attendance Management", style = MaterialTheme.typography.headlineSmall)
                    Text("Rate = Present / Eligible Enrolled (Excused excluded)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        val rows = filteredHistory.map { a ->
                            val st = data.students.firstOrNull { it.id == a.studentId }
                            listOf(st?.studentId ?: a.studentId, st?.fullName ?: "Student", a.date, a.status, a.remarks)
                        }
                        ExportHelper.exportCsv(
                            context,
                            "Attendance_${selectedDate}",
                            listOf("Student ID", "Student Name", "Date", "Status", "Remarks"),
                            rows
                        ).onSuccess { onMessage("Attendance CSV ready.") }
                    }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                    OutlinedButton(onClick = {
                        val rows = filteredHistory.map { a ->
                            val st = data.students.firstOrNull { it.id == a.studentId }
                            listOf(st?.studentId ?: a.studentId, st?.fullName ?: "Student", a.date, a.status, a.remarks)
                        }
                        ExportHelper.exportPdfReport(
                            context,
                            "Attendance_Report_${selectedDate}",
                            data.profile.institutionName,
                            "Attendance Summary Report",
                            "Rate: ${summary.ratePercent}% | Present: ${summary.present} | Absent: ${summary.absent} | Late: ${summary.late} | Excused: ${summary.excused}",
                            listOf("Student ID", "Student Name", "Date", "Status", "Remarks"),
                            rows
                        ).onSuccess { onMessage("Attendance PDF generated.") }
                    }) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
            }
        }

        // Attendance KPI Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatKpiCard("Attendance Rate", "${summary.ratePercent}%", "${summary.eligible} eligible", Icons.Filled.FactCheck, AccentGreen, Modifier.weight(1f))
                StatKpiCard("Present / Late", "${summary.present} / ${summary.late}", "Absent: ${summary.absent} • Excused: ${summary.excused}", Icons.Filled.FactCheck, AccentBlue, Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (data.classes.isNotEmpty()) {
                    AppDropdownField(
                        label = "Class",
                        selectedValue = selectedClassId,
                        options = data.classes.map { it.id to "${it.className} (${it.section})" },
                        onOptionSelected = { selectedClassId = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = selectedDate,
                    onValueChange = { selectedDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (role != UserRole.Student) {
            item {
                Text("Mark Attendance for $selectedDate", style = MaterialTheme.typography.titleMedium)
            }
            if (enrolledInClass.isEmpty()) {
                item {
                    EmptyStateCard(Icons.Filled.FactCheck, "No Enrolled Students", "Select a class with enrolled students to mark daily attendance.")
                }
            } else {
                items(enrolledInClass, key = { it.id }) { student ->
                    val currentStatus = statusDrafts[student.id] ?: "Present"
                    val currentRemark = remarkDrafts[student.id] ?: ""
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${student.studentId} • Roll ${student.rollNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(currentStatus)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Present", "Absent", "Late", "Excused").forEach { st ->
                                    FilterChip(
                                        selected = currentStatus == st,
                                        onClick = { statusDrafts[student.id] = st },
                                        label = { Text(st) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = currentRemark,
                                onValueChange = { remarkDrafts[student.id] = it },
                                label = { Text("Remarks (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            val selectedClass = data.classes.firstOrNull { it.id == selectedClassId }
                            val records = enrolledInClass.map { st ->
                                AttendanceRecord(
                                    studentId = st.id,
                                    classId = selectedClassId.ifBlank { st.classId },
                                    courseId = selectedClass?.courseId ?: st.courseId,
                                    academicYear = data.profile.academicYear,
                                    date = selectedDate.trim(),
                                    status = statusDrafts[st.id] ?: "Present",
                                    remarks = remarkDrafts[st.id].orEmpty().trim(),
                                    recordedBy = data.profile.fullName.ifBlank { role.label }
                                )
                            }
                            onSaveAttendance(records)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_attendance_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Daily Attendance")
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Attendance History (${filteredHistory.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(filteredHistory.take(25), key = { it.id.ifBlank { "${it.date}_${it.studentId}_${it.classId}" } }) { rec ->
            val st = data.students.firstOrNull { it.id == rec.studentId }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st?.fullName ?: rec.studentId, style = MaterialTheme.typography.titleSmall)
                        Text("${rec.date} • Recorded by ${rec.recordedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (rec.remarks.isNotBlank()) {
                            Text("Note: ${rec.remarks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    StatusPill(rec.status)
                }
            }
        }
    }
}
