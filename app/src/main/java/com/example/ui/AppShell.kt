package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SmsBrandLogo
import com.example.ui.screens.AnnouncementsScreen
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamsMarksScreen
import com.example.ui.screens.FeesScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.screens.TeachersScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.UserManagementScreen
import com.example.ui.theme.AccentGold
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryPurple
import com.example.viewmodel.SmsViewModel
import com.example.viewmodel.WorkspaceData
import kotlinx.coroutines.launch

private data class NavDest(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val allDestinations = listOf(
    NavDest("dashboard", "Dashboard", Icons.Filled.Dashboard),
    NavDest("students", "Students", Icons.Filled.Groups),
    NavDest("teachers", "Teachers", Icons.Filled.School),
    NavDest("courses", "Courses", Icons.Filled.MenuBook),
    NavDest("classes", "Classes", Icons.Filled.Class),
    NavDest("attendance", "Attendance", Icons.Filled.FactCheck),
    NavDest("marks", "Exams & Marks", Icons.AutoMirrored.Filled.Assignment),
    NavDest("fees", "Fees", Icons.Filled.Payments),
    NavDest("timetable", "Timetable", Icons.Filled.Schedule),
    NavDest("announcements", "Announcements", Icons.Filled.Campaign),
    NavDest("reports", "Reports", Icons.Filled.Assessment),
    NavDest("users", "User Management", Icons.Filled.AdminPanelSettings),
    NavDest("settings", "Settings", Icons.Filled.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: SmsViewModel,
    onThemeChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val uiState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var currentRoute by rememberSaveable { mutableStateOf("dashboard") }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    LaunchedEffect(uiState) {
        val data = (uiState as? UiState.Success)?.data
        if (data != null) {
            onThemeChanged(data.isDarkMode)
        }
    }

    if (currentRoute != "dashboard") {
        BackHandler {
            currentRoute = "dashboard"
        }
    }

    val currentData = (uiState as? UiState.Success)?.data
    val unreadCount = currentData?.unreadNotificationCount ?: 0

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            // Persistent Dark Navy Desktop/Tablet Sidebar matching reference image
            Row(modifier = Modifier.fillMaxSize()) {
                SidebarContent(
                    currentRoute = currentRoute,
                    data = currentData,
                    onSelectRoute = { currentRoute = it },
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                )
                MainScaffoldPane(
                    currentRoute = currentRoute,
                    unreadCount = unreadCount,
                    isBusy = isBusy,
                    showMenuButton = false,
                    showBottomBar = false,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = {},
                    onNavigate = { currentRoute = it },
                    uiState = uiState,
                    viewModel = viewModel,
                    onSignOut = { signOut(credentialManager, scope) }
                )
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = DarkNavy,
                        drawerContentColor = PureWhite,
                        modifier = Modifier.width(280.dp)
                    ) {
                        SidebarContent(
                            currentRoute = currentRoute,
                            data = currentData,
                            onSelectRoute = { route ->
                                currentRoute = route
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            ) {
                MainScaffoldPane(
                    currentRoute = currentRoute,
                    unreadCount = unreadCount,
                    isBusy = isBusy,
                    showMenuButton = true,
                    showBottomBar = true,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNavigate = { currentRoute = it },
                    uiState = uiState,
                    viewModel = viewModel,
                    onSignOut = { signOut(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun SidebarContent(
    currentRoute: String,
    data: WorkspaceData?,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(DarkNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            SmsBrandLogo(size = 42.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Student Mgmt", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                Text("Manage • Organize • Succeed", style = MaterialTheme.typography.labelSmall, color = AccentGold)
            }
        }
        Spacer(Modifier.height(12.dp))
        allDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            Surface(
                color = if (selected) SecondaryPurple else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectRoute(dest.route) }
                    .testTag("nav_${dest.route}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        tint = if (selected) AccentGold else Color(0xFFCBD5E1),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) PureWhite else Color(0xFFE2E8F0)
                    )
                }
            }
        }
        if (data != null) {
            Spacer(Modifier.height(16.dp))
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(data.profile.fullName.ifBlank { "Administrator" }, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Text("Role: ${data.currentRole.label}", style = MaterialTheme.typography.labelSmall, color = AccentGold)
                }
            }
        }
    }
}

@Composable
private fun MainScaffoldPane(
    currentRoute: String,
    unreadCount: Int,
    isBusy: Boolean,
    showMenuButton: Boolean,
    showBottomBar: Boolean,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onNavigate: (String) -> Unit,
    uiState: UiState<WorkspaceData>,
    viewModel: SmsViewModel,
    onSignOut: () -> Unit
) {
    val activeTitle = allDestinations.firstOrNull { it.route == currentRoute }?.label ?: "Dashboard"

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(PrimaryPurple, SecondaryPurple)))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showMenuButton) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("open_drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open Menu", tint = PureWhite)
                            }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(activeTitle, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onNavigate("announcements") },
                            modifier = Modifier.testTag("notifications_bell_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge { Text("$unreadCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = PureWhite)
                            }
                        }
                        IconButton(
                            onClick = { onNavigate("settings") },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = PureWhite)
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                val quickTabs = listOf(
                    NavDest("dashboard", "Home", Icons.Filled.Dashboard),
                    NavDest("students", "Students", Icons.Filled.Groups),
                    NavDest("attendance", "Attend", Icons.Filled.FactCheck),
                    NavDest("marks", "Marks", Icons.AutoMirrored.Filled.Assignment),
                    NavDest("reports", "Reports", Icons.Filled.Assessment)
                )
                NavigationBar(
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    quickTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { onNavigate(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            when (uiState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text("Syncing academic workspace...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = "Workspace Sync Issue",
                            message = uiState.message
                        )
                    }
                }
                is UiState.Success -> {
                    val data = uiState.data
                    when (currentRoute) {
                        "dashboard" -> DashboardScreen(
                            data = data,
                            onNavigate = onNavigate,
                            onLoadSampleData = viewModel::loadSampleDemoData,
                            onClearData = viewModel::clearDemoData
                        )
                        "students" -> StudentsScreen(
                            data = data,
                            onSaveStudent = viewModel::saveStudent,
                            onDeleteStudent = viewModel::deleteStudent,
                            onMessage = viewModel::showMessage
                        )
                        "teachers" -> TeachersScreen(
                            data = data,
                            onSaveTeacher = viewModel::saveTeacher,
                            onDeleteTeacher = viewModel::deleteTeacher,
                            onMessage = viewModel::showMessage
                        )
                        "courses" -> CoursesScreen(
                            data = data,
                            onSaveCourse = viewModel::saveCourse,
                            onDeleteCourse = viewModel::deleteCourse
                        )
                        "classes" -> ClassesScreen(
                            data = data,
                            onSaveClass = viewModel::saveClassRoom,
                            onDeleteClass = viewModel::deleteClassRoom
                        )
                        "attendance" -> AttendanceScreen(
                            data = data,
                            onSaveAttendance = viewModel::saveAttendanceBatch,
                            onMessage = viewModel::showMessage
                        )
                        "marks" -> ExamsMarksScreen(
                            data = data,
                            onSaveExam = viewModel::saveExamination,
                            onDeleteExam = viewModel::deleteExamination,
                            onSaveMark = viewModel::saveMark,
                            onMessage = viewModel::showMessage
                        )
                        "fees" -> FeesScreen(
                            data = data,
                            onSaveFee = viewModel::saveFee,
                            onDeleteFee = viewModel::deleteFee,
                            onMessage = viewModel::showMessage
                        )
                        "timetable" -> TimetableScreen(
                            data = data,
                            onSaveSlot = viewModel::saveTimetableSlot,
                            onDeleteSlot = viewModel::deleteTimetableSlot
                        )
                        "announcements" -> AnnouncementsScreen(
                            data = data,
                            onSaveAnnouncement = viewModel::saveAnnouncement,
                            onDeleteAnnouncement = viewModel::deleteAnnouncement,
                            onMarkNotificationRead = viewModel::markNotificationRead
                        )
                        "reports" -> ReportsScreen(
                            data = data,
                            onMessage = viewModel::showMessage
                        )
                        "users" -> UserManagementScreen(
                            data = data,
                            onSwitchRole = viewModel::switchActiveRole,
                            onSaveUser = viewModel::saveManagedUser
                        )
                        "settings" -> SettingsScreen(
                            data = data,
                            onSaveSettings = viewModel::updateSettingsAndProfile,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
