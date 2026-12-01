package com.pulsotronic.attendance.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsotronic.attendance.model.AttendancePunch
import com.pulsotronic.attendance.model.PunchType
import com.pulsotronic.attendance.model.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class DayDetail(
    val dateStr: String, // yyyy-MM-dd
    val dayNum: Int,
    val punchIn: String,
    val punchOut: String,
    val totalHours: String,
    val status: String,
    val isManual: Boolean,
    val isHoliday: Boolean,
    val remarks: String
)

fun getAttendanceHolidayName(month: Int, day: Int): String? {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(history: List<AttendancePunch>) {
    var selectedDayDetail by remember { mutableStateOf<DayDetail?>(null) }
    var viewMode by remember { mutableStateOf("Calendar") } // "Calendar" or "List"

    val context = LocalContext.current
    var isSyncing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    fun syncPunchesToServer() {
        isSyncing = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                history.forEach { punch ->
                    val url = java.net.URL("http://10.0.2.2:3000/api/v1/attendance/punch-in")
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.doOutput = true
                    val jsonBody = org.json.JSONObject().apply {
                        put("eventId", punch.eventId)
                        put("employeeId", punch.employeeId)
                        put("deviceId", punch.deviceId)
                        put("eventType", punch.eventType.name)
                        put("deviceTimestamp", punch.deviceTimestamp)
                        put("latitude", punch.latitude)
                        put("longitude", punch.longitude)
                        put("gpsAccuracy", punch.gpsAccuracy.toDouble())
                        put("isMockLocation", false)
                    }
                    conn.outputStream.write(jsonBody.toString().toByteArray())
                    try { conn.inputStream.close() } catch (_: Exception) {}
                }
                withContext(Dispatchers.Main) {
                    isSyncing = false
                    Toast.makeText(context, "All punches synced to web portal successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isSyncing = false
                    Toast.makeText(context, "Sync failed: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Build calendar days for current month
    val calendar = Calendar.getInstance()
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)

    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // 0: Sun, 1: Mon...

    // Group punches by date (yyyy-MM-dd)
    val punchesByDate = history.groupBy { it.deviceTimestamp.take(10) }

    val daysList = remember(history) {
        val list = mutableListOf<DayDetail?>()
        repeat(firstDayOfWeek) {
            list.add(null)
        }
        for (d in 1..maxDays) {
            val dateStr = String.format(Locale.getDefault(), "%d-%02d-%02d", year, month + 1, d)
            val dayPunches = punchesByDate[dateStr]?.sortedBy { it.deviceTimestamp } ?: emptyList()

            val calDay = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, d)
            }
            val isSunday = calDay.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
            val holidayName = getAttendanceHolidayName(month, d)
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

            // Calculate hours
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6F9))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & View Toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text("Attendance Dashboard", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor)
                Text(SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()), fontSize = 13.sp, color = Color.Gray)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    selected = viewMode == "Calendar",
                    onClick = { viewMode = "Calendar" },
                    label = { Text("Calendar", fontSize = 11.sp) }
                )
                FilterChip(
                    selected = viewMode == "List",
                    onClick = { viewMode = "List" },
                    label = { Text("List Logs", fontSize = 11.sp) }
                )
            }
        }

        // Sync Punches Button
        Button(
            onClick = { syncPunchesToServer() },
            enabled = !isSyncing,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) {
            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isSyncing) "Syncing Punches..." else "SYNC PUNCHES TO WEB PORTAL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        if (viewMode == "Calendar") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { day ->
                            Text(day, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PulsotronicMaroonColor, modifier = Modifier.width(36.dp), textAlign = TextAlign.Center)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        modifier = Modifier.height(320.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(daysList) { day ->
                            if (day == null) {
                                Box(modifier = Modifier.size(40.dp))
                            } else {
                                val isPresent = day.status == "Present"
                                val isManual = day.isManual
                                val isHoliday = day.isHoliday

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isManual -> Color(0xFFB3E5FC) // Light Blue
                                                isPresent -> Color(0xFFC8E6C9) // Light Green
                                                isHoliday -> Color(0xFFFFF9C4) // Light Yellow (Sundays & Public Holidays)
                                                else -> Color(0xFFFFCDD2) // Light Red (Absent working day)
                                            }
                                        )
                                        .clickable { selectedDayDetail = day },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "${day.dayNum}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = when {
                                                isManual -> Color(0xFF01579B)
                                                isPresent -> Color(0xFF1B5E20)
                                                isHoliday -> Color(0xFFF57F17)
                                                else -> Color(0xFFB71C1C)
                                            }
                                        )
                                        if (isManual) {
                                            Text("⚡", fontSize = 8.sp)
                                        } else if (isPresent) {
                                            Text("✓", fontSize = 8.sp, color = Color(0xFF1B5E20))
                                        } else if (isHoliday) {
                                            Text("★", fontSize = 8.sp, color = Color(0xFFF57F17))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        LegendItem(Color(0xFFC8E6C9), "Present")
                        LegendItem(Color(0xFFB3E5FC), "⚡ Manual")
                        LegendItem(Color(0xFFFFF9C4), "★ Holiday")
                        LegendItem(Color(0xFFFFCDD2), "Absent")
                    }
                }
            }

            Text("Tap any date above to inspect punch details.", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            // List View
            if (history.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No attendance logs found yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(history) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.deviceTimestamp.take(10), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        if (item.remarks.contains("MANUAL", ignoreCase = true)) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(color = Color(0xFF0288D1).copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                                                Text("⚡ MANUAL", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0288D1), modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                    Text("${item.eventType.name.replace('_', ' ')} at ${item.deviceTimestamp.takeLast(8)}", fontSize = 12.sp, color = Color.DarkGray)
                                    Text(item.remarks, fontSize = 11.sp, color = Color.Gray)
                                }
                                Surface(
                                    color = when (item.syncStatus) {
                                        SyncStatus.VERIFIED -> Color(0xFF2E7D32).copy(alpha = 0.12f)
                                        else -> Color(0xFFE65100).copy(alpha = 0.12f)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        item.syncStatus.name.replace('_', ' '),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        color = when (item.syncStatus) {
                                            SyncStatus.VERIFIED -> Color(0xFF2E7D32)
                                            else -> Color(0xFFE65100)
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
                    } else if (day.isHoliday) {
                        Surface(color = Color(0xFFFFF9C4), shape = RoundedCornerShape(6.dp)) {
                            Text("★ HOLIDAY / OFF", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF57F17), modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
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
fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text, fontSize = 11.sp, color = Color.DarkGray)
    }
}
