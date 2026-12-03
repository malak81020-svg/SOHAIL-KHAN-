package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.UserRole
import com.example.ui.components.BarChartCard
import com.example.ui.components.BarEntry
import com.example.ui.components.ChartSlice
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DonutChartCard
import com.example.ui.components.EnrollmentTrendChartCard
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TrendPoint
import com.example.ui.theme.AccentBlue
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRed
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryPurple
import com.example.util.AcademicCalculations
import com.example.viewmodel.WorkspaceData
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    data: WorkspaceData,
    onNavigate: (String) -> Unit,
    onLoadSampleData: () -> Unit,
    onClearData: () -> Unit
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    val role = data.currentRole
    val totalStudents = data.students.size
    val todayAttendance = data.todayAttendance
    val presentToday = todayAttendance.count { it.status == "Present" }
    val attendanceSummary = AcademicCalculations.summarizeAttendance(data.attendance)
    val avgMarks = if (data.marks.isNotEmpty()) {
        ((data.marks.map { it.percentage }.average()) * 10.0).roundToInt() / 10.0
    } else 0.0
    val totalTeachers = data.teachers.size
    val activeCourses = data.courses.count { it.status == "Active" }
    val totalClasses = data.classes.size
    val pendingAdmissions = data.students.count { it.status == "Pending" }

    val heading = when (role) {
        UserRole.Administrator -> "Welcome Back, Administrator!"
        UserRole.Teacher -> "Welcome Back, Faculty!"
        UserRole.Student -> "Welcome Back, Student!"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Purple gradient welcome banner matching reference image
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(PrimaryPurple, SecondaryPurple)))
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Here's your academic overview for ${data.profile.institutionName} (${data.profile.academicYear}).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite.copy(alpha = 0.88f)
                            )
                        }
                        Surface(
                            color = AccentGold,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = role.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (role == UserRole.Administrator) {
                        Spacer(modifier = Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onLoadSampleData,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentGold,
                                    contentColor = Color(0xFF111827)
                                ),
                                modifier = Modifier.testTag("load_demo_data_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Load Sample Demo Data")
                            }
                            if (totalStudents > 0 || data.courses.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { showClearConfirm = true },
                                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                    modifier = Modifier.testTag("clear_demo_data_button")
                                ) {
                                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Clear Workspace")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8 Summary KPI Cards (2-column responsive flow)
        item {
            val kpis = listOf(
                Triple("Total Students", "$totalStudents", "${data.students.count { it.status == "Active" }} active") to (Icons.Filled.Groups to PrimaryPurple),
                Triple("Present Today", "$presentToday", "${todayAttendance.size} marked today") to (Icons.Filled.CheckCircle to AccentGreen),
                Triple("Attendance Rate", "${attendanceSummary.ratePercent}%", "${attendanceSummary.eligible} eligible records") to (Icons.Filled.FactCheck to AccentBlue),
                Triple("Average Marks", "$avgMarks%", "${data.marks.size} graded entries") to (Icons.Filled.Grade to AccentOrange),
                Triple("Total Teachers", "$totalTeachers", "${data.teachers.count { it.status == "Active" }} active faculty") to (Icons.Filled.School to SecondaryPurple),
                Triple("Active Courses", "$activeCourses", "${data.courses.size} total programs") to (Icons.Filled.MenuBook to AccentBlue),
                Triple("Total Classes", "$totalClasses", "Capacity ${data.classes.sumOf { it.capacity }} seats") to (Icons.Filled.Class to AccentGreen),
                Triple("Pending Admissions", "$pendingAdmissions", "Awaiting approval") to (Icons.Filled.HourglassTop to AccentRed)
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                kpis.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (info, visual) ->
                            val target = when (info.first) {
                                "Total Students", "Pending Admissions" -> "students"
                                "Present Today", "Attendance Rate" -> "attendance"
                                "Average Marks" -> "marks"
                                "Total Teachers" -> "teachers"
                                "Active Courses" -> "courses"
                                else -> "classes"
                            }
                            StatKpiCard(
                                title = info.first,
                                value = info.second,
                                subtitle = info.third,
                                icon = visual.first,
                                accentColor = visual.second,
                                modifier = Modifier.weight(1f),
                                onClick = { onNavigate(target) }
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Quick Actions", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (role == UserRole.Administrator) {
                            QuickActionChip("Add Student", Icons.Filled.PersonAdd, "qa_add_student") { onNavigate("students") }
                            QuickActionChip("Add Teacher", Icons.Filled.School, "qa_add_teacher") { onNavigate("teachers") }
                            QuickActionChip("Add Course", Icons.Filled.AddCircle, "qa_add_course") { onNavigate("courses") }
                        }
                        if (role != UserRole.Student) {
                            QuickActionChip("Take Attendance", Icons.Filled.FactCheck, "qa_take_attendance") { onNavigate("attendance") }
                            QuickActionChip("Add Marks", Icons.AutoMirrored.Filled.Assignment, "qa_add_marks") { onNavigate("marks") }
                        }
                        QuickActionChip("View Reports", Icons.Filled.Assessment, "qa_view_reports") { onNavigate("reports") }
                    }
                }
            }
        }

        // Interactive Charts
        item {
            val ugCount = data.students.count { it.programLevel == "Undergraduate" }.toFloat()
            val pgCount = data.students.count { it.programLevel == "Postgraduate" }.toFloat()
            val dipCount = data.students.count { it.programLevel == "Diploma" }.toFloat()
            DonutChartCard(
                title = "Student Overview",
                subtitle = "Enrollment breakdown by academic level",
                centerLabel = "Students",
                slices = listOf(
                    ChartSlice("Undergraduate", ugCount, PrimaryPurple),
                    ChartSlice("Postgraduate", pgCount, AccentBlue),
                    ChartSlice("Diploma", dipCount, AccentGold)
                )
            )
        }

        item {
            val summary = AcademicCalculations.summarizeAttendance(data.attendance)
            DonutChartCard(
                title = "Attendance Overview",
                subtitle = "Cumulative status across recorded sessions",
                centerLabel = "Records",
                slices = listOf(
                    ChartSlice("Present", summary.present.toFloat(), AccentGreen),
                    ChartSlice("Absent", summary.absent.toFloat(), AccentRed),
                    ChartSlice("Late", summary.late.toFloat(), AccentOrange),
                    ChartSlice("Excused", summary.excused.toFloat(), AccentBlue)
                )
            )
        }

        item {
            val coursePerf = data.courses.mapNotNull { course ->
                val courseMarks = data.marks.filter { it.courseId == course.id }
                if (courseMarks.isEmpty()) null
                else BarEntry(
                    label = course.courseCode,
                    value = courseMarks.map { it.percentage }.average().toFloat(),
                    color = PrimaryPurple
                )
            }
            BarChartCard(
                title = "Student Performance by Course",
                subtitle = "Average examination percentage per course",
                entries = coursePerf
            )
        }

        item {
            val monthlyGroups = data.students
                .filter { it.admissionDate.length >= 7 }
                .groupBy { it.admissionDate.substring(0, 7) }
                .toSortedMap()
                .map { (month, list) -> TrendPoint(month.takeLast(5), list.size.toFloat()) }
            EnrollmentTrendChartCard(
                title = "Student Enrollment Trend",
                subtitle = "Monthly admissions based on stored student records",
                points = monthlyGroups
            )
        }

        // Recent Activities & Announcements
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Activities & Notices", style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = PrimaryPurple)
                    }
                    if (data.students.isEmpty() && data.announcements.isEmpty()) {
                        Text(
                            "No activity yet. Load Sample Demo Data or add students and courses to see live updates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        data.students.takeLast(3).reversed().forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Student: ${s.fullName}", style = MaterialTheme.typography.titleSmall)
                                    Text("ID ${s.studentId} • Admitted ${s.admissionDate.ifBlank { "Recently" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(s.status)
                            }
                        }
                        data.announcements.take(2).forEach { ann ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                    Text(ann.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmActionDialog(
            title = "Clear All Workspace Data?",
            message = "This permanently deletes all students, teachers, courses, classes, attendance, marks, fees, and announcements from your cloud workspace.",
            confirmLabel = "Clear All",
            onConfirm = {
                showClearConfirm = false
                onClearData()
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label)
    }
}
