package com.pulsotronic.attendance.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pulsotronic.attendance.ui.screens.DashboardScreen
import com.pulsotronic.attendance.ui.screens.HistoryScreen
import com.pulsotronic.attendance.ui.screens.LeaveScreen
import com.pulsotronic.attendance.ui.screens.LoginScreen
import com.pulsotronic.attendance.ui.screens.PulsotronicMaroonColor
import com.pulsotronic.attendance.ui.viewmodel.AuthState
import com.pulsotronic.attendance.ui.viewmodel.AttendanceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulsotronicAttendanceApp(
    onFinishActivity: () -> Unit,
    onAuthenticateForPunch: (() -> Unit) -> Unit = { it() },
    viewModel: AttendanceViewModel = viewModel()
) {
    val authState by viewModel.authState.collectAsState()
    val isNetworkAvailable by viewModel.isNetworkAvailable.collectAsState()
    val officeConfig by viewModel.officeConfig.collectAsState()
    val todayPunch by viewModel.todayPunch.collectAsState()
    val history by viewModel.attendanceHistory.collectAsState()
    val leaveRequests by viewModel.leaveRequests.collectAsState()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsState()
    val isPunchLoading by viewModel.isPunchLoading.collectAsState()
    val punchMessage by viewModel.punchMessage.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    when (val state = authState) {
        is AuthState.Unauthenticated, is AuthState.Error, AuthState.Authenticating -> {
            LoginScreen(
                errorMessage = (state as? AuthState.Error)?.message,
                isLoading = state is AuthState.Authenticating,
                onLoginClick = { empId, pass, remember ->
                    viewModel.login(empId, pass, remember)
                }
            )
        }
        is AuthState.Authenticated -> {
            val user = state.user
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Pulsotronic Attendance", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = onFinishActivity) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.logout() }) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = PulsotronicMaroonColor,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = PulsotronicMaroonColor) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                            label = { Text("Punch Desk") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsotronicMaroonColor,
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.History, contentDescription = null) },
                            label = { Text("History") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsotronicMaroonColor,
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.EventNote, contentDescription = null) },
                            label = { Text("Leave") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PulsotronicMaroonColor,
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                        if (user.role == "Manager") {
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = { Icon(Icons.Default.Badge, contentDescription = null) },
                                label = { Text("Manager Desk") },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PulsotronicMaroonColor,
                                    unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                    selectedTextColor = Color.White,
                                    unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                    indicatorColor = Color.White
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            user = user,
                            todayPunch = todayPunch,
                            officeConfig = officeConfig,
                            isNetworkAvailable = isNetworkAvailable,
                            pendingSyncCount = pendingSyncCount,
                            isLoading = isPunchLoading,
                            punchMessage = punchMessage,
                            attendanceHistory = history,
                            onPunchClick = {
                                onAuthenticateForPunch {
                                    viewModel.performPunch(user)
                                }
                            },
                            onClearMessage = { viewModel.clearPunchMessage() },
                            onManualPunch = { date, inT, outT, notes ->
                                onAuthenticateForPunch {
                                    viewModel.recordManualPunch(user, date, inT, outT, notes)
                                }
                            }
                        )
                        1 -> HistoryScreen(history = history)
                        2 -> LeaveScreen(
                            user = user,
                            leaveRequests = leaveRequests,
                            onSubmitLeave = { leaveType, start, end, total, reason ->
                                viewModel.submitLeaveRequest(user, leaveType, start, end, total, reason)
                            }
                        )
                        3 -> com.pulsotronic.attendance.ui.screens.ManagerDashboardScreen(
                            user = user,
                            leaveRequests = leaveRequests,
                            onUpdateEmployee = { updatedEmp, pass ->
                                viewModel.saveOrUpdateEmployee(updatedEmp, pass)
                            }
                        )
                    }
                }
            }
        }
    }
}
