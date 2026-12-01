package com.pulsotronic.attendance.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsotronic.attendance.model.AttendancePunch
import com.pulsotronic.attendance.model.EmployeeUser
import com.pulsotronic.attendance.model.OfficeConfig
import com.pulsotronic.attendance.model.PunchType
import java.text.SimpleDateFormat
import java.util.*

fun calculateTodayWorkingHours(history: List<AttendancePunch>): String {
    val todayDatePattern = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val todayPunches = history
        .filter { it.deviceTimestamp.startsWith(todayDatePattern) }
        .sortedBy { it.deviceTimestamp }

    if (todayPunches.isEmpty()) return "0 hrs 0 mins"

    var totalMillis = 0L
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())

    var lastInTime: Date? = null

    for (punch in todayPunches) {
        try {
            val punchDate = sdf.parse(punch.deviceTimestamp) ?: continue
            if (punch.eventType == PunchType.PUNCH_IN) {
                lastInTime = punchDate
            } else if (punch.eventType == PunchType.PUNCH_OUT && lastInTime != null) {
                totalMillis += (punchDate.time - lastInTime.time)
                lastInTime = null
            }
        } catch (_: Exception) {}
    }

    if (lastInTime != null) {
        val now = Date()
        if (now.time > lastInTime.time) {
            totalMillis += (now.time - lastInTime.time)
        }
    }

    val hours = totalMillis / (1000 * 60 * 60)
    val minutes = (totalMillis / (1000 * 60)) % 60
    return "$hours hrs $minutes mins"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    user: EmployeeUser,
    todayPunch: AttendancePunch?,
    officeConfig: OfficeConfig,
    isNetworkAvailable: Boolean,
    pendingSyncCount: Int,
    isLoading: Boolean,
    punchMessage: String?,
    attendanceHistory: List<AttendancePunch> = emptyList(),
    onPunchClick: () -> Unit,
    onClearMessage: () -> Unit,
    onManualPunch: (String, String, String, String) -> Unit = { _, _, _, _ -> }
) {
    val currentTime = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) }
    val currentDateFormatted = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date()) }

    val hasPunchedIn = todayPunch?.eventType == PunchType.PUNCH_IN
    val todayPresentHours = remember(attendanceHistory, todayPunch) {
        calculateTodayWorkingHours(attendanceHistory)
    }

    var selectedDayDetail by remember { mutableStateOf<DayDetail?>(null) }
    val context = LocalContext.current
    var showManualPunchDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6F9))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Internet Connection Banner
        if (!isNetworkAvailable || pendingSyncCount > 0) {
            Surface(
                color = if (!isNetworkAvailable) Color(0xFFE65100) else Color(0xFF0288D1),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (!isNetworkAvailable) Icons.Default.WifiOff else Icons.Default.Sync,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            if (!isNetworkAvailable) "Offline Mode Active" else "Pending Offline Sync",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 13.sp
                        )
                        Text(
                            if (!isNetworkAvailable) "Attendance will save locally & sync automatically when online." else "$pendingSyncCount pending punch event(s) queued for sync.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Punch Feedback Message Banner
        if (!punchMessage.isNullOrEmpty()) {
            Surface(
                color = PulsotronicMaroonColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(punchMessage, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = onClearMessage) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
            }
        }

        // Employee Header Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PulsotronicMaroonColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        user.name.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    Text("ID: ${user.employeeId}  |  ${user.designation}", fontSize = 12.sp, color = Color.Gray)
                    Text("Dept: ${user.department}", fontSize = 11.sp, color = PulsotronicMaroonColor, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Live Date, Time & Office Geofence Badge
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = PulsotronicMaroonColor.copy(alpha = 0.06f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(currentDateFormatted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.DarkGray)
                Text(currentTime, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = PulsotronicMaroonColor)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pulsotronic Pune Geofence Active (${officeConfig.radiusMeters.toInt()}m)", fontSize = 11.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Attendance Action Button Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = PulsotronicMaroonColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    when {
                        hasPunchedIn -> "STATUS: PUNCHED IN"
                        todayPunch != null -> "STATUS: PUNCHED OUT"
                        else -> "STATUS: NOT PUNCHED IN"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("LAST PUNCH TIME", fontSize = 10.sp, color = Color.White.copy(0.7f))
                        Text(todayPunch?.deviceTimestamp?.takeLast(8) ?: "--:--:--", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    HorizontalDivider(modifier = Modifier.height(30.dp).width(1.dp), color = Color.White.copy(0.3f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PRESENT HOURS TODAY", fontSize = 10.sp, color = Color.White.copy(0.7f))
                        Text(todayPresentHours, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onPunchClick,
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasPunchedIn) Color(0xFFD32F2F) else Color.White,
                        disabledContainerColor = Color.White.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = PulsotronicMaroonColor, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(
                            if (hasPunchedIn) Icons.Default.Logout else Icons.Default.Login,
                            contentDescription = null,
                            tint = if (hasPunchedIn) Color.White else PulsotronicMaroonColor
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                hasPunchedIn -> "PUNCH OUT NOW"
                                todayPunch != null -> "PUNCH IN AGAIN"
                                else -> "PUNCH IN NOW"
                            },
                            color = if (hasPunchedIn) Color.White else PulsotronicMaroonColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        // Action Buttons Row: Forgot Login & Report PDF
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showManualPunchDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("FORGOTTEN LOGIN", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }

            Button(
                onClick = {
                    val intent = Intent(context, com.example.todayspassword.AttendanceLeaveActivity::class.java).apply {
                        putExtra("action", "generate_pdf_report")
                        putExtra("empId", user.employeeId)
                        putExtra("empName", user.name)
                        putExtra("monthYear", SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date()))
                    }
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("REPORT PDF", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }

        // Present Month Calendar View Directly on Dashboard
        AttendanceCalendarCard(
            history = attendanceHistory,
            onDayClick = { day -> selectedDayDetail = day }
        )

        val presentDaysCount = remember(attendanceHistory) {
            val monthPattern = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
            attendanceHistory
                .filter { it.deviceTimestamp.startsWith(monthPattern) }
                .map { it.deviceTimestamp.take(10) }
                .distinct()
                .size
        }

        // Monthly Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard("Present Days", "$presentDaysCount Days", Icons.Default.CheckCircle, Color(0xFF2E7D32), Modifier.weight(1f))
            StatCard("Absent Days", "0 Days", Icons.Default.Cancel, Color.Red, Modifier.weight(1f))
            StatCard("Leave Balance", "${user.totalLeaveBalance - user.usedLeaves} Days", Icons.Default.Event, PulsotronicMaroonColor, Modifier.weight(1f))
        }
    }

    if (showManualPunchDialog) {
        ManualPunchDialog(
            onDismiss = { showManualPunchDialog = false },
            onSubmit = { date, inT, outT, notes ->
                onManualPunch(date, inT, outT, notes)
                showManualPunchDialog = false
            }
        )
    }

    // Day Detail Dialog
    if (selectedDayDetail != null) {
        val day = selectedDayDetail!!
        AlertDialog(
            onDismissRequest = { selectedDayDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Date: ${day.dateStr}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = PulsotronicMaroonColor)
                    if (day.isManual) {
                        Surface(color = Color(0xFF0288D1).copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                            Text("⚡ MANUAL ENTRY", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF01579B), modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider()
                    Text("Status: ${day.status}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Login Time (Punch In): ${day.punchIn}", fontSize = 13.sp)
                    Text("Logout Time (Punch Out): ${day.punchOut}", fontSize = 13.sp)
                    Text("Total Working Hours: ${day.totalHours}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PulsotronicMaroonColor)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Remarks / Notes:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(day.remarks, fontSize = 11.sp, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedDayDetail = null },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor)
                ) {
                    Text("CLOSE", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun AttendanceCalendarCard(
    history: List<AttendancePunch>,
    onDayClick: (DayDetail) -> Unit
) {
    val calendar = Calendar.getInstance()
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)

    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1

    val punchesByDate = history.groupBy { it.deviceTimestamp.take(10) }

    val daysList = remember(history) {
        val list = mutableListOf<DayDetail?>()
        repeat(firstDayOfWeek) { list.add(null) }
        for (d in 1..maxDays) {
            val dateStr = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month + 1, d)
            val dayPunches = punchesByDate[dateStr]?.sortedBy { it.deviceTimestamp } ?: emptyList()

            val calDay = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, d)
            }
            val isSunday = calDay.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            val holidayName = getPublicHolidayName(month, d)
            val isHoliday = isSunday || holidayName != null

            var punchIn = "--:--"
            var punchOut = "--:--"
            var isManual = false
            var remarks = when {
                holidayName != null -> "Public Holiday: $holidayName"
                isSunday -> "Weekly Off (Sunday)"
                else -> "Absent"
            }
            var status = when {
                holidayName != null -> "Holiday"
                isSunday -> "Off"
                else -> "Absent"
            }

            if (dayPunches.isNotEmpty()) {
                val inP = dayPunches.firstOrNull { it.eventType == PunchType.PUNCH_IN }
                val outP = dayPunches.lastOrNull { it.eventType == PunchType.PUNCH_OUT }
                if (inP != null) punchIn = inP.deviceTimestamp.takeLast(8)
                if (outP != null) punchOut = outP.deviceTimestamp.takeLast(8)
                else if (inP != null) punchOut = "Working / Active"

                isManual = dayPunches.any { it.remarks.contains("MANUAL", ignoreCase = true) }
                remarks = dayPunches.joinToString("; ") { it.remarks }
                status = if (isManual) "Manual Entry" else "Present"
            }

            var hrsStr = "--"
            if (dayPunches.size >= 2) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                    val inD = sdf.parse(dayPunches.first().deviceTimestamp)
                    val outD = sdf.parse(dayPunches.last().deviceTimestamp)
                    if (inD != null && outD != null && outD.time > inD.time) {
                        val diff = outD.time - inD.time
                        val h = diff / (1000 * 60 * 60)
                        val m = (diff / (1000 * 60)) % 60
                        hrsStr = "$h hrs $m mins"
                    }
                } catch (_: Exception) {}
            }

            list.add(
                DayDetail(
                    dateStr = dateStr,
                    dayNum = d,
                    punchIn = punchIn,
                    punchOut = punchOut,
                    totalHours = hrsStr,
                    status = status,
                    isManual = isManual,
                    isHoliday = isHoliday,
                    remarks = remarks
                )
            )
        }
        list
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Monthly Attendance Calendar", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)
                Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()), fontSize = 12.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(12.dp))

            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { day ->
                    Text(day, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = PulsotronicMaroonColor, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.height(280.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(daysList) { day ->
                    if (day == null) {
                        Box(modifier = Modifier.size(36.dp))
                    } else {
                        val isPresent = day.status == "Present"
                        val isManual = day.isManual
                        val isHoliday = day.isHoliday

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isManual -> Color(0xFFB3E5FC) // Light Blue
                                        isPresent -> Color(0xFFC8E6C9) // Light Green
                                        isHoliday -> Color(0xFFFFF9C4) // Light Yellow (Sundays & Public Holidays)
                                        else -> Color(0xFFFFCDD2) // Light Red (Absent working day)
                                    }
                                )
                                .clickable { onDayClick(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${day.dayNum}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = when {
                                        isManual -> Color(0xFF01579B)
                                        isPresent -> Color(0xFF1B5E20)
                                        isHoliday -> Color(0xFFF57F17)
                                        else -> Color(0xFFB71C1C)
                                    }
                                )
                                if (isManual) {
                                    Text("⚡", fontSize = 7.sp)
                                } else if (isPresent) {
                                    Text("✓", fontSize = 7.sp, color = Color(0xFF1B5E20))
                                } else if (isHoliday) {
                                    Text("★", fontSize = 7.sp, color = Color(0xFFF57F17))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                LegendItem(Color(0xFFC8E6C9), "Present")
                LegendItem(Color(0xFFB3E5FC), "⚡ Manual")
                LegendItem(Color(0xFFFFF9C4), "★ Holiday")
                LegendItem(Color(0xFFFFCDD2), "Absent")
            }
        }
    }
}

fun getPublicHolidayName(month: Int, day: Int): String? {
    val dateStr = String.format(Locale.getDefault(), "%02d-%02d", month + 1, day)
    return when (dateStr) {
        "01-01" -> "New Year's Day"
        "01-14" -> "Pongal / Makar Sankranti"
        "01-26" -> "Republic Day"
        "05-01" -> "Labour / Maharashtra Day"
        "08-15" -> "Independence Day"
        "08-29" -> "Ganesh Chaturthi"
        "10-02" -> "Mahatma Gandhi Jayanti"
        "11-12" -> "Diwali (Lakshmi Puja)"
        "11-13" -> "Diwali (Govardhan Puja)"
        "12-25" -> "Christmas Day"
        else -> null
    }
}

@Composable
fun ManualPunchDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())) }
    var inTime by remember { mutableStateOf("09:30") }
    var outTime by remember { mutableStateOf("18:00") }
    var notes by remember { mutableStateOf("Forgot to log in / Field visit") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Attendance / Forgot Login", fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("If you forgot to log in or punched in late, enter your login details below:", fontSize = 12.sp, color = Color.Gray)

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = inTime,
                    onValueChange = { inTime = it },
                    label = { Text("Login / Punch In Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outTime,
                    onValueChange = { outTime = it },
                    label = { Text("Logout / Punch Out Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Reason / Remarks") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (date.isNotBlank() && inTime.isNotBlank()) {
                        onSubmit(date.trim(), inTime.trim(), outTime.trim(), notes.trim())
                    } else {
                        Toast.makeText(context, "Please enter Date and Login Time", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor)
            ) {
                Text("SAVE MANUAL ENTRY", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.Gray)
            }
        }
    )
}

@Composable
fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
            Text(label, fontSize = 10.sp, color = Color.Gray)
        }
    }
}
