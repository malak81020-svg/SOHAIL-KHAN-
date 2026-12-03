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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.Surface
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
import com.example.model.Announcement
import com.example.model.FeeRecord
import com.example.model.TimetableSlot
import com.example.model.UserRole
import com.example.ui.components.AppDropdownField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.PrimaryPurple
import com.example.util.AcademicCalculations
import com.example.util.ExportHelper
import com.example.viewmodel.WorkspaceData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeesScreen(
    data: WorkspaceData,
    onSaveFee: (FeeRecord) -> Unit,
    onDeleteFee: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val role = data.currentRole
    val isAdmin = role == UserRole.Administrator
    var statusFilter by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<FeeRecord?>(null) }

    val visibleFees = remember(data.fees, statusFilter, role, data.profile.activeLinkedId) {
        data.fees.filter { f ->
            val roleOk = role != UserRole.Student || data.profile.activeLinkedId.isBlank() || f.studentId == data.profile.activeLinkedId
            val statusOk = statusFilter == "All" || (statusFilter == "Outstanding" && f.remainingAmount > 0.0) || f.status == statusFilter
            roleOk && statusOk
        }
    }

    val totalCollected = visibleFees.sumOf { it.paidAmount }
    val totalPending = visibleFees.sumOf { it.remainingAmount }

    Scaffold(
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        val firstStudent = data.students.firstOrNull()
                        editing = FeeRecord(
                            feeCode = "FEE-2026-${(data.fees.size + 1).toString().padStart(2, '0')}",
                            studentId = firstStudent?.id.orEmpty(),
                            studentName = firstStudent?.fullName.orEmpty(),
                            dueDate = AcademicCalculations.todayIso(),
                            paymentDate = AcademicCalculations.todayIso()
                        )
                    },
                    modifier = Modifier.testTag("add_fee_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Record Fee") }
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Educational Fee Ledger", style = MaterialTheme.typography.headlineSmall)
                        Text("Internal tuition & fee record tracking only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = {
                        ExportHelper.exportCsv(
                            context,
                            "Fee_Report",
                            listOf("Fee Code", "Student", "Type", "Total", "Paid", "Remaining", "Due Date", "Status"),
                            visibleFees.map { listOf(it.feeCode, it.studentName, it.feeType, "${it.totalAmount}", "${it.paidAmount}", "${it.remainingAmount}", it.dueDate, it.status) }
                        ).onSuccess { onMessage("Fee CSV ready.") }
                    }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV")
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatKpiCard("Collected", "$${String.format("%.2f", totalCollected)}", "${visibleFees.count { it.status == "Paid" }} paid", Icons.Filled.Payments, AccentGreen, Modifier.weight(1f))
                    StatKpiCard("Outstanding", "$${String.format("%.2f", totalPending)}", "${visibleFees.count { it.remainingAmount > 0 }} pending", Icons.Filled.Payments, AccentOrange, Modifier.weight(1f))
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Outstanding", "Paid", "Partially Paid", "Unpaid", "Overdue").forEach { st ->
                        FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                    }
                }
            }
            if (visibleFees.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Payments, "No Fee Records", "Record student tuition, admission, or exam fee invoices.") }
            } else {
                items(visibleFees, key = { it.id.ifBlank { it.feeCode } }) { fee ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${fee.feeCode} • ${fee.studentName}", style = MaterialTheme.typography.titleMedium)
                                    StatusPill(fee.status)
                                }
                                Text("${fee.feeType} • Due: ${fee.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Total: $${fee.totalAmount} | Paid: $${fee.paidAmount} | Remaining: $${fee.remainingAmount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                ExportHelper.exportFeeReceiptPdf(context, data.profile.institutionName, fee)
                                    .onSuccess { onMessage("Fee receipt PDF ready.") }
                            }) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Fee Receipt PDF", tint = PrimaryPurple)
                            }
                            if (isAdmin) {
                                IconButton(onClick = { editing = fee }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Fee") }
                                IconButton(onClick = { onDeleteFee(fee.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete Fee", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var feeCode by remember { mutableStateOf(draft.feeCode) }
        var studentId by remember { mutableStateOf(draft.studentId) }
        var feeType by remember { mutableStateOf(draft.feeType) }
        var totalStr by remember { mutableStateOf(if (draft.totalAmount > 0) draft.totalAmount.toString() else "") }
        var paidStr by remember { mutableStateOf(draft.paidAmount.toString()) }
        var dueDate by remember { mutableStateOf(draft.dueDate) }
        var payDate by remember { mutableStateOf(draft.paymentDate) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Record Educational Fee" else "Update Fee Payment") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = feeCode, onValueChange = { feeCode = it }, label = { Text("Fee Code *") }, modifier = Modifier.fillMaxWidth())
                    if (data.students.isNotEmpty()) {
                        AppDropdownField("Student *", studentId, data.students.map { it.id to "${it.studentId} — ${it.fullName}" }) { studentId = it }
                    }
                    AppDropdownField("Fee Type", feeType, listOf("Admission Fee", "Tuition Fee", "Examination Fee", "Library Fee", "Other Charges").map { it to it }) { feeType = it }
                    OutlinedTextField(value = totalStr, onValueChange = { totalStr = it }, label = { Text("Total Amount *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = paidStr, onValueChange = { paidStr = it }, label = { Text("Paid Amount *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = payDate, onValueChange = { payDate = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val st = data.students.firstOrNull { it.id == studentId }
                    onSaveFee(
                        draft.copy(
                            feeCode = feeCode.trim(),
                            studentId = studentId,
                            studentName = st?.fullName ?: draft.studentName.ifBlank { "Student" },
                            feeType = feeType,
                            totalAmount = totalStr.toDoubleOrNull() ?: 0.0,
                            paidAmount = paidStr.toDoubleOrNull() ?: 0.0,
                            dueDate = dueDate.trim(),
                            paymentDate = payDate.trim()
                        )
                    )
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimetableScreen(
    data: WorkspaceData,
    onSaveSlot: (TimetableSlot) -> Unit,
    onDeleteSlot: (String) -> Unit
) {
    val isAdmin = data.currentRole == UserRole.Administrator
    val days = listOf("All", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    var selectedDay by remember { mutableStateOf("All") }
    var filterClassId by remember { mutableStateOf("All") }
    var editing by remember { mutableStateOf<TimetableSlot?>(null) }

    val filtered = remember(data.timetable, selectedDay, filterClassId) {
        data.timetable.filter { slot ->
            (selectedDay == "All" || slot.day == selectedDay) &&
                (filterClassId == "All" || slot.classId == filterClassId)
        }.sortedWith(compareBy({ days.indexOf(it.day) }, { it.startTime }))
    }

    Scaffold(
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        editing = TimetableSlot(
                            classId = data.classes.firstOrNull()?.id.orEmpty(),
                            courseId = data.courses.firstOrNull()?.id.orEmpty(),
                            teacherId = data.teachers.firstOrNull()?.id.orEmpty()
                        )
                    },
                    modifier = Modifier.testTag("add_timetable_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Add Timetable Slot") }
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
                Text("Weekly Timetable", style = MaterialTheme.typography.headlineSmall)
                Text("Automatic teacher & classroom conflict detection enabled", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEach { d ->
                        FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d.take(3)) })
                    }
                }
            }
            if (data.classes.isNotEmpty()) {
                item {
                    AppDropdownField(
                        label = "Filter by Class",
                        selectedValue = filterClassId,
                        options = listOf("All" to "All Classes") + data.classes.map { it.id to "${it.className} (${it.section})" },
                        onOptionSelected = { filterClassId = it }
                    )
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateCard(Icons.Filled.Schedule, "No Timetable Slots", "Add weekly class schedules without overlapping teachers or rooms.") }
            } else {
                items(filtered, key = { it.id.ifBlank { "${it.day}_${it.startTime}_${it.classId}" } }) { slot ->
                    val clsName = data.classes.firstOrNull { it.id == slot.classId }?.let { "${it.className} (${it.section})" } ?: slot.classId
                    val teacherName = data.teachers.firstOrNull { it.id == slot.teacherId }?.fullName ?: slot.teacherId
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = PrimaryPurple.copy(alpha = 0.12f), shape = MaterialTheme.shapes.small) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(slot.day.take(3).uppercase(), style = MaterialTheme.typography.labelSmall, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                                    Text(slot.startTime, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(slot.endTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.subject, style = MaterialTheme.typography.titleMedium)
                                Text("$clsName • Room ${slot.classroom}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("Instructor: $teacherName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isAdmin) {
                                IconButton(onClick = { editing = slot }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Slot") }
                                IconButton(onClick = { onDeleteSlot(slot.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete Slot", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var day by remember { mutableStateOf(draft.day) }
        var start by remember { mutableStateOf(draft.startTime) }
        var end by remember { mutableStateOf(draft.endTime) }
        var subject by remember { mutableStateOf(draft.subject) }
        var room by remember { mutableStateOf(draft.classroom) }
        var classId by remember { mutableStateOf(draft.classId) }
        var courseId by remember { mutableStateOf(draft.courseId) }
        var teacherId by remember { mutableStateOf(draft.teacherId) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Schedule Class Slot" else "Edit Timetable Slot") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppDropdownField("Day", day, listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday").map { it to it }) { day = it }
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Time (HH:mm) *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Time (HH:mm) *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Classroom *") }, modifier = Modifier.fillMaxWidth())
                    if (data.classes.isNotEmpty()) AppDropdownField("Class *", classId, data.classes.map { it.id to "${it.className} (${it.section})" }) { classId = it }
                    if (data.courses.isNotEmpty()) AppDropdownField("Course *", courseId, data.courses.map { it.id to it.courseName }) { courseId = it }
                    if (data.teachers.isNotEmpty()) AppDropdownField("Teacher *", teacherId, data.teachers.map { it.id to it.fullName }) { teacherId = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSlot(draft.copy(day = day, startTime = start.trim(), endTime = end.trim(), subject = subject.trim(), classroom = room.trim(), classId = classId, courseId = courseId, teacherId = teacherId))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AnnouncementsScreen(
    data: WorkspaceData,
    onSaveAnnouncement: (Announcement) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val role = data.currentRole
    val isAdmin = role == UserRole.Administrator
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Announcement?>(null) }

    val visibleAnnouncements = remember(data.announcements, role) {
        data.announcements.filter { ann ->
            isAdmin || (ann.status == "Published" && (ann.targetRole == "All" || ann.targetRole == role.label))
        }
    }

    Scaffold(
        floatingActionButton = {
            if (isAdmin && tab == 0) {
                FloatingActionButton(
                    onClick = { editing = Announcement(publicationDate = AcademicCalculations.todayIso()) },
                    modifier = Modifier.testTag("add_announcement_fab")
                ) { Icon(Icons.Filled.Add, contentDescription = "Create Announcement") }
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Announcements (${visibleAnnouncements.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Notifications (${data.unreadNotificationCount} unread)") })
            }
            if (tab == 0) {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (visibleAnnouncements.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Campaign, "No Announcements", "Published institutional notices appear here.") }
                    } else {
                        items(visibleAnnouncements, key = { it.id.ifBlank { it.title } }) { ann ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(ann.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        StatusPill(ann.status)
                                    }
                                    Text(ann.description, style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text("Target: ${ann.targetRole} • ${ann.publicationDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (isAdmin) {
                                            Row {
                                                IconButton(onClick = { editing = ann }) { Icon(Icons.Filled.Edit, contentDescription = "Edit Announcement") }
                                                IconButton(onClick = { onDeleteAnnouncement(ann.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete Announcement", tint = MaterialTheme.colorScheme.error) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (data.notifications.isEmpty()) {
                        item { EmptyStateCard(Icons.Filled.Notifications, "No Notifications", "In-app alerts will appear here when announcements or updates occur.") }
                    } else {
                        items(data.notifications, key = { it.id.ifBlank { it.title } }) { notif ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.readStatus) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!notif.readStatus && notif.id.isNotBlank()) {
                                        IconButton(onClick = { onMarkNotificationRead(notif.id) }) {
                                            Icon(Icons.Filled.Check, contentDescription = "Mark Read", tint = PrimaryPurple)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { draft ->
        var title by remember { mutableStateOf(draft.title) }
        var desc by remember { mutableStateOf(draft.description) }
        var target by remember { mutableStateOf(draft.targetRole) }
        var pubDate by remember { mutableStateOf(draft.publicationDate) }
        var status by remember { mutableStateOf(draft.status) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (draft.id.isBlank()) "Create Announcement" else "Edit Announcement") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    AppDropdownField("Target Audience", target, listOf("All", "Administrator", "Teacher", "Student").map { it to it }) { target = it }
                    OutlinedTextField(value = pubDate, onValueChange = { pubDate = it }, label = { Text("Publication Date") }, modifier = Modifier.fillMaxWidth())
                    AppDropdownField("Status", status, listOf("Published" to "Published", "Draft" to "Draft")) { status = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAnnouncement(draft.copy(title = title.trim(), description = desc.trim(), targetRole = target, publicationDate = pubDate.trim(), status = status))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}
