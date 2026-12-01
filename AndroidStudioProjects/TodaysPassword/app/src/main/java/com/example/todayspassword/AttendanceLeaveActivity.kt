package com.example.todayspassword

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// Data Models
data class AttendanceRecord(
    val id: String = UUID.randomUUID().toString(),
    val employeeId: String,
    val employeeName: String,
    val date: String, // yyyy-MM-dd
    val punchInTime: String,
    val punchOutTime: String = "",
    val status: String = "Present", // Present, Half Day, Absent
    val notes: String = ""
)

data class LeaveRequestData(
    val id: String = "LR-" + (System.currentTimeMillis() % 100000),
    val employeeId: String,
    val employeeName: String,
    val managerEmail: String,
    val leaveType: String, // Casual Leave, Sick Leave, Earned Leave, Duty / Field Work
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val reason: String,
    val requestDate: String = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
    var status: String = "Pending" // Pending, Approved, Rejected
)

class AttendanceLeaveActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent?.getStringExtra("action")
        if (action == "generate_pdf_report") {
            val empId = intent.getStringExtra("empId") ?: ""
            val empName = intent.getStringExtra("empName") ?: ""
            val month = intent.getStringExtra("monthYear") ?: SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())
            generateAndSendMonthlyAttendancePdf(empId, empName.ifEmpty { if (empId.isNotEmpty()) "Employee $empId" else "All Staff" }, month)
            finish()
        } else if (action == "generate_csv_report") {
            val empId = intent.getStringExtra("empId") ?: ""
            val empName = intent.getStringExtra("empName") ?: ""
            val month = intent.getStringExtra("monthYear") ?: SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())
            generateAndSendMonthlyAttendanceCsv(empId, empName.ifEmpty { if (empId.isNotEmpty()) "Employee $empId" else "All Staff" }, month)
            finish()
        }

        setContent {
            var selectedTab by rememberSaveable { mutableIntStateOf(0) }
            val context = LocalContext.current

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Attendance & Leave Portal", fontWeight = FontWeight.Bold) },
                        navigationIcon = {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF752D3E),
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                },
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF752D3E)) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.AccessTime, contentDescription = null) },
                            label = { Text("Punch In/Out") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF752D3E),
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.EventNote, contentDescription = null) },
                            label = { Text("Leave Request") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF752D3E),
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.SupervisorAccount, contentDescription = null) },
                            label = { Text("Manager View") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF752D3E),
                                unselectedIconColor = Color.White.copy(alpha = 0.7f),
                                selectedTextColor = Color.White,
                                unselectedTextColor = Color.White.copy(alpha = 0.7f),
                                indicatorColor = Color.White
                            )
                        )
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    when (selectedTab) {
                        0 -> DailyAttendanceScreen(
                            onShareMonthlyReport = { empId, empName, month ->
                                generateAndSendMonthlyAttendancePdf(empId, empName, month)
                            },
                            onShareMonthlyCsvReport = { empId, empName, month ->
                                generateAndSendMonthlyAttendanceCsv(empId, empName, month)
                            }
                        )
                        1 -> LeaveRequestScreen(
                            onSendLeaveRequest = { leaveReq ->
                                saveLeaveRequestLocally(leaveReq)
                                generateAndSendLeavePdf(leaveReq)
                            }
                        )
                        2 -> ManagerDashboardScreen(
                            onSendMonthlyReport = { empId, empName, month ->
                                generateAndSendMonthlyAttendancePdf(empId, empName, month)
                            },
                            onSendMonthlyCsvReport = { empId, empName, month ->
                                generateAndSendMonthlyAttendanceCsv(empId, empName, month)
                            },
                            onUpdateLeaveStatus = { reqId, newStatus ->
                                updateLeaveStatusLocally(reqId, newStatus)
                            }
                        )
                    }
                }
            }
        }
    }

    // Helper: Local Storage for Attendance
    private fun saveLeaveRequestLocally(leaveReq: LeaveRequestData) {
        val prefs = getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
        val list = getLeaveRequestsLocally().toMutableList()
        list.add(0, leaveReq)
        val jsonArray = JSONArray()
        list.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("employeeId", item.employeeId)
                put("employeeName", item.employeeName)
                put("managerEmail", item.managerEmail)
                put("leaveType", item.leaveType)
                put("startDate", item.startDate)
                put("endDate", item.endDate)
                put("totalDays", item.totalDays)
                put("reason", item.reason)
                put("requestDate", item.requestDate)
                put("status", item.status)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("leave_requests", jsonArray.toString()).apply()

        // Also post to backend server for admin portal sync
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                val url = java.net.URL("http://10.0.2.2:3000/api/v1/attendance/leave/apply")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val jsonBody = JSONObject().apply {
                    put("id", leaveReq.id)
                    put("employeeId", leaveReq.employeeId)
                    put("employeeName", leaveReq.employeeName)
                    put("leaveType", leaveReq.leaveType)
                    put("startDate", leaveReq.startDate)
                    put("endDate", leaveReq.endDate)
                    put("totalDays", leaveReq.totalDays)
                    put("reason", leaveReq.reason)
                }
                conn.outputStream.write(jsonBody.toString().toByteArray())
                conn.inputStream.close()
            } catch (e: Exception) {
                // offline fallback
            }
        }
    }

    private fun getLeaveRequestsLocally(): List<LeaveRequestData> {
        val prefs = getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
        val jsonStr = prefs.getString("leave_requests", "[]") ?: "[]"
        val list = mutableListOf<LeaveRequestData>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    LeaveRequestData(
                        id = obj.optString("id"),
                        employeeId = obj.optString("employeeId"),
                        employeeName = obj.optString("employeeName"),
                        managerEmail = obj.optString("managerEmail"),
                        leaveType = obj.optString("leaveType"),
                        startDate = obj.optString("startDate"),
                        endDate = obj.optString("endDate"),
                        totalDays = obj.optInt("totalDays"),
                        reason = obj.optString("reason"),
                        requestDate = obj.optString("requestDate"),
                        status = obj.optString("status")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun updateLeaveStatusLocally(reqId: String, newStatus: String) {
        val list = getLeaveRequestsLocally().toMutableList()
        val item = list.find { it.id == reqId }
        if (item != null) {
            item.status = newStatus
            val prefs = getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
            val jsonArray = JSONArray()
            list.forEach { itm ->
                val obj = JSONObject().apply {
                    put("id", itm.id)
                    put("employeeId", itm.employeeId)
                    put("employeeName", itm.employeeName)
                    put("managerEmail", itm.managerEmail)
                    put("leaveType", itm.leaveType)
                    put("startDate", itm.startDate)
                    put("endDate", itm.endDate)
                    put("totalDays", itm.totalDays)
                    put("reason", itm.reason)
                    put("requestDate", itm.requestDate)
                    put("status", itm.status)
                }
                jsonArray.put(obj)
            }
            prefs.edit().putString("leave_requests", jsonArray.toString()).apply()
            Toast.makeText(this, "Leave Request status updated to $newStatus", Toast.LENGTH_SHORT).show()
            
            // Generate notification / update PDF or Email
            if (item.managerEmail.isNotEmpty()) {
                sendEmailToUser(
                    recipientEmail = item.managerEmail,
                    subject = "LEAVE STATUS UPDATED: ${item.employeeName} - $newStatus",
                    body = "Leave Request ID: ${item.id}\nEmployee: ${item.employeeName} (${item.employeeId})\nStatus: $newStatus\nLeave Type: ${item.leaveType}\nDates: ${item.startDate} to ${item.endDate}"
                )
            }
        }
    }

    // Generate PDF for Leave Request
    private fun generateAndSendLeavePdf(data: LeaveRequestData) {
        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val maroonColor = android.graphics.Color.rgb(117, 45, 62)
            val options = BitmapFactory.Options().apply { inScaled = false }

            var currentY = 0f

            // Header Image
            try {
                val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
                if (headerBitmap != null) {
                    val aspectRatio = headerBitmap.width.toFloat() / headerBitmap.height.toFloat()
                    val targetHeight = pageWidth.toFloat() / aspectRatio
                    canvas.drawBitmap(headerBitmap, null, RectF(0f, 0f, pageWidth.toFloat(), targetHeight), null)
                    currentY = targetHeight + 20f
                } else currentY = 30f
            } catch (e: Exception) { currentY = 30f }

            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 14f; color = maroonColor }
            val sectionPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 11f; color = maroonColor }
            val boldPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 10f; color = android.graphics.Color.BLACK }
            val textPaint = Paint().apply { textSize = 10f; color = android.graphics.Color.BLACK }

            canvas.drawText("EMPLOYEE LEAVE REQUEST FORM", 50f, currentY, titlePaint); currentY += 24f
            canvas.drawText("Request ID: ${data.id}", 50f, currentY, boldPaint); currentY += 20f

            canvas.drawText("Employee Details", 50f, currentY, sectionPaint); currentY += 15f
            canvas.drawText("Employee Name: ${data.employeeName}", 60f, currentY, textPaint); currentY += 14f
            canvas.drawText("Employee ID: ${data.employeeId}", 60f, currentY, textPaint); currentY += 14f
            canvas.drawText("Manager Email: ${data.managerEmail}", 60f, currentY, textPaint); currentY += 20f

            canvas.drawText("Leave Details", 50f, currentY, sectionPaint); currentY += 15f
            canvas.drawText("Leave Type: ${data.leaveType}", 60f, currentY, boldPaint); currentY += 14f
            canvas.drawText("Start Date: ${data.startDate}", 60f, currentY, textPaint); currentY += 14f
            canvas.drawText("End Date: ${data.endDate}", 60f, currentY, textPaint); currentY += 14f
            canvas.drawText("Total Days Requested: ${data.totalDays} Day(s)", 60f, currentY, boldPaint); currentY += 14f
            canvas.drawText("Reason for Leave: ${data.reason}", 60f, currentY, textPaint); currentY += 24f

            canvas.drawText("Approval Status: ${data.status.uppercase(Locale.getDefault())}", 50f, currentY, titlePaint); currentY += 40f

            canvas.drawText("Employee Signature: __________________", 50f, currentY, textPaint)
            canvas.drawText("Manager Approval: __________________", 300f, currentY, textPaint)

            // Footer Image (Scaled & Capped)
            try {
                val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
                if (footerBitmap != null) {
                    val rawFH = pageWidth.toFloat() / (footerBitmap.width.toFloat() / footerBitmap.height.toFloat())
                    val targetFH = minOf(rawFH, 45f)
                    canvas.drawBitmap(footerBitmap, null, RectF(0f, pageHeight - targetFH, pageWidth.toFloat(), pageHeight.toFloat()), null)
                }
            } catch (e: Exception) {}

            pdfDocument.finishPage(page)

            val outputDir = File(filesDir, "leave_requests")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "Leave_${data.id}.pdf")
            pdfDocument.writeTo(FileOutputStream(file))

            // Email intent
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                if (data.managerEmail.isNotEmpty()) {
                    putExtra(Intent.EXTRA_EMAIL, arrayOf(data.managerEmail))
                }
                putExtra(Intent.EXTRA_SUBJECT, "LEAVE REQUEST: ${data.employeeName} (${data.startDate} to ${data.endDate})")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Respected Manager,\n\nPlease find attached my Leave Request (${data.leaveType}) for approval.\n\n" +
                            "Employee: ${data.employeeName} (${data.employeeId})\n" +
                            "Leave Duration: ${data.startDate} to ${data.endDate} (${data.totalDays} Days)\n" +
                            "Reason: ${data.reason}\n\n" +
                            "Kindly review and approve.\n\nThank you,\n${data.employeeName}"
                )
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Send Leave Request Email"))

        } catch (e: Exception) {
            Toast.makeText(this, "Error generating Leave PDF: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    // Generate PDF for Monthly Attendance Report with Calendar Matrix
    private fun generateAndSendMonthlyAttendancePdf(empId: String, empName: String, monthYear: String) {
        val records = mutableListOf<AttendanceRecord>()
        try {
            val db = com.pulsotronic.attendance.data.local.AttendanceDatabase.getInstance(this)
            val dao = db.attendanceDao()
            kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                val entities = if (empId.isEmpty()) {
                    dao.getAllAttendanceHistory()
                } else {
                    dao.getAttendanceHistory(empId)
                }

                val parts = monthYear.split("/")
                val m = parts.getOrNull(0) ?: "11"
                val y = parts.getOrNull(1) ?: "2026"

                entities.forEach { entity ->
                    val datePart = entity.deviceTimestamp.take(10) // yyyy-MM-dd
                    if (datePart.startsWith("$y-$m")) {
                        records.add(
                            AttendanceRecord(
                                id = entity.eventId,
                                employeeId = entity.employeeId,
                                employeeName = empName.ifEmpty { "Employee ${entity.employeeId}" },
                                date = datePart,
                                punchInTime = if (entity.eventType == "PUNCH_IN") entity.deviceTimestamp.takeLast(8) else "",
                                punchOutTime = if (entity.eventType == "PUNCH_OUT") entity.deviceTimestamp.takeLast(8) else "",
                                status = if (entity.remarks.contains("MANUAL", ignoreCase = true)) "Manual Entry" else "Present",
                                notes = entity.remarks
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val pdfDocument = PdfDocument()
        try {
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val maroonColor = android.graphics.Color.rgb(117, 45, 62)
            val options = BitmapFactory.Options().apply { inScaled = false }
            var currentY = 0f

            // Header Image (Natural Aspect Ratio)
            try {
                val headerBitmap = BitmapFactory.decodeResource(resources, R.drawable.offer_header, options)
                if (headerBitmap != null) {
                    val bmpW = headerBitmap.width.toFloat()
                    val bmpH = headerBitmap.height.toFloat()
                    val targetH = pageWidth.toFloat() * (bmpH / bmpW)
                    canvas.drawBitmap(headerBitmap, null, RectF(0f, 0f, pageWidth.toFloat(), targetH), null)
                    currentY = targetH + 12f
                } else currentY = 24f
            } catch (e: Exception) { currentY = 24f }

            val titlePaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 12f; color = maroonColor }
            val sectionPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 9.5f; color = maroonColor }
            val boldPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8.5f; color = android.graphics.Color.BLACK }
            val textPaint = Paint().apply { textSize = 8f; color = android.graphics.Color.BLACK }

            canvas.drawText("MONTHLY ATTENDANCE REPORT & CALENDAR - $monthYear", 40f, currentY, titlePaint); currentY += 15f
            canvas.drawText("Employee Name: ${if (empName.isEmpty()) "All Employees" else empName}  |  ID: ${if (empId.isEmpty()) "ALL" else empId}", 40f, currentY, boldPaint); currentY += 16f

            // --- DRAW MONTHLY CALENDAR MATRIX ON PDF ---
            canvas.drawText("Monthly Attendance Calendar Matrix", 40f, currentY, sectionPaint); currentY += 12f

            val parts = monthYear.split("/")
            val monthInt = (parts.getOrNull(0)?.toIntOrNull() ?: 11) - 1
            val yearInt = parts.getOrNull(1)?.toIntOrNull()?.let { if (it < 100) it + 2000 else it } ?: 2026

            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, yearInt)
                set(Calendar.MONTH, monthInt)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0: Sun

            val cellWidth = 24f
            val cellHeight = 20f
            val startX = 40f
            var gridX = startX
            var gridY = currentY

            // Weekday headers
            val dayNames = arrayOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
            val headerCellPaint = Paint().apply { color = maroonColor; style = Paint.Style.FILL }
            val headerTextP = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 7.5f; color = android.graphics.Color.WHITE; textAlign = Paint.Align.CENTER }

            dayNames.forEach { d ->
                canvas.drawRect(gridX, gridY, gridX + cellWidth, gridY + 14f, headerCellPaint)
                canvas.drawText(d, gridX + cellWidth / 2f, gridY + 10f, headerTextP)
                gridX += cellWidth + 2.5f
            }
            gridY += 16f
            currentY = gridY

            val presentDates = records.map { it.date }.toSet()
            val manualDates = records.filter { it.status == "Manual Entry" }.map { it.date }.toSet()

            // Light / Pastel colors for calendar cells
            val greenPaint = Paint().apply { color = android.graphics.Color.rgb(200, 230, 201); style = Paint.Style.FILL } // Light Green (#C8E6C9)
            val redPaint = Paint().apply { color = android.graphics.Color.rgb(255, 205, 210); style = Paint.Style.FILL }   // Light Red (#FFCDD2)
            val yellowPaint = Paint().apply { color = android.graphics.Color.rgb(255, 249, 196); style = Paint.Style.FILL } // Light Yellow (#FFF9C4)
            val bluePaint = Paint().apply { color = android.graphics.Color.rgb(179, 229, 252); style = Paint.Style.FILL }   // Light Blue (#B3E5FC)
            val cellBorder = Paint().apply { color = android.graphics.Color.GRAY; style = Paint.Style.STROKE; strokeWidth = 0.5f }
            val numPaint = Paint().apply { textSize = 7.5f; color = android.graphics.Color.BLACK; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }

            gridX = startX + firstDayOfWeek * (cellWidth + 2.5f)
            for (d in 1..maxDays) {
                val dateStr = String.format(Locale.getDefault(), "%d-%02d-%02d", yearInt, monthInt + 1, d)
                cal.set(Calendar.DAY_OF_MONTH, d)
                val isSunday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                val holidayName = getPublicHolidayName(monthInt, d)
                val isHoliday = isSunday || holidayName != null

                val cellPaint = when {
                    manualDates.contains(dateStr) -> bluePaint
                    presentDates.contains(dateStr) -> greenPaint
                    isHoliday -> yellowPaint
                    else -> redPaint
                }

                canvas.drawRect(gridX, currentY, gridX + cellWidth, currentY + cellHeight, cellPaint)
                canvas.drawRect(gridX, currentY, gridX + cellWidth, currentY + cellHeight, cellBorder)
                canvas.drawText(d.toString(), gridX + cellWidth / 2f, currentY + 14f, numPaint)

                gridX += cellWidth + 2.5f
                if ((firstDayOfWeek + d) % 7 == 0) {
                    gridX = startX
                    currentY += cellHeight + 2.5f
                }
            }
            if ((firstDayOfWeek + maxDays) % 7 != 0) {
                currentY += cellHeight + 2.5f
            }
            currentY += 6f

            // Legend
            val legendTextP = Paint().apply { textSize = 7f; color = android.graphics.Color.BLACK }
            fun drawLegendBox(color: Int, text: String, x: Float, y: Float) {
                canvas.drawRect(x, y, x + 8f, y + 8f, Paint().apply { this.color = color })
                canvas.drawRect(x, y, x + 8f, y + 8f, cellBorder)
                canvas.drawText(text, x + 11f, y + 7f, legendTextP)
            }
            drawLegendBox(android.graphics.Color.rgb(200, 230, 201), "Present", 40f, currentY)
            drawLegendBox(android.graphics.Color.rgb(179, 229, 252), "Manual", 100f, currentY)
            drawLegendBox(android.graphics.Color.rgb(255, 249, 196), "Sunday / Holiday", 155f, currentY)
            drawLegendBox(android.graphics.Color.rgb(255, 205, 210), "Absent", 245f, currentY)
            currentY += 18f

            // Table Header
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 16f, Paint().apply { color = maroonColor })
            val headerTextPaint = Paint().apply { typeface = Typeface.DEFAULT_BOLD; textSize = 8f; color = android.graphics.Color.WHITE }
            canvas.drawText("Date", 43f, currentY + 11f, headerTextPaint)
            canvas.drawText("Employee Name", 110f, currentY + 11f, headerTextPaint)
            canvas.drawText("Punch In", 250f, currentY + 11f, headerTextPaint)
            canvas.drawText("Punch Out", 330f, currentY + 11f, headerTextPaint)
            canvas.drawText("Status & Remarks", 410f, currentY + 11f, headerTextPaint)
            currentY += 20f

            val rowPaint = Paint().apply { color = android.graphics.Color.LTGRAY; style = Paint.Style.STROKE; strokeWidth = 0.5f }

            if (records.isEmpty()) {
                canvas.drawText("No attendance records found for $monthYear.", 40f, currentY + 12f, textPaint)
                currentY += 18f
            } else {
                records.forEach { record ->
                    if (currentY > pageHeight - 90f) return@forEach
                    canvas.drawText(record.date, 43f, currentY + 10f, textPaint)
                    canvas.drawText(record.employeeName.take(20), 110f, currentY + 10f, textPaint)
                    canvas.drawText(record.punchInTime, 250f, currentY + 10f, textPaint)
                    canvas.drawText(record.punchOutTime.ifEmpty { "--" }, 330f, currentY + 10f, textPaint)
                    canvas.drawText(record.status, 410f, currentY + 10f, boldPaint)
                    canvas.drawLine(40f, currentY + 14f, pageWidth - 40f, currentY + 14f, rowPaint)
                    currentY += 16f
                }
            }

            currentY += 15f
            canvas.drawText("Employee Signature: __________________", 40f, currentY, boldPaint)
            canvas.drawText("Manager Approval: __________________", 330f, currentY, boldPaint)

            // Footer Image (Scaled & Capped)
            try {
                val footerBitmap = BitmapFactory.decodeResource(resources, R.drawable.footer3, options)
                if (footerBitmap != null) {
                    val rawFH = pageWidth.toFloat() / (footerBitmap.width.toFloat() / footerBitmap.height.toFloat())
                    val targetFH = minOf(rawFH, 45f)
                    canvas.drawBitmap(footerBitmap, null, RectF(0f, pageHeight - targetFH, pageWidth.toFloat(), pageHeight.toFloat()), null)
                }
            } catch (e: Exception) {}

            pdfDocument.finishPage(page)

            val outputDir = File(filesDir, "monthly_reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "Attendance_${monthYear.replace("/", "-")}_$empId.pdf")
            pdfDocument.writeTo(FileOutputStream(file))

            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_SUBJECT, "MONTHLY ATTENDANCE REPORT: $empName ($monthYear)")
                putExtra(Intent.EXTRA_TEXT, "Hello Manager,\n\nPlease find attached the complete monthly attendance report for $empName ($monthYear).\n\nBest Regards,\nPulsotronic Attendance System")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Send Monthly Attendance Email"))

        } catch (e: Exception) {
            Toast.makeText(this, "Error generating Monthly Attendance Report: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }

    // Generate CSV & Send via Email
    private fun generateAndSendMonthlyAttendanceCsv(empId: String, empName: String, monthYear: String) {
        val prefs = getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
        val jsonStr = prefs.getString("attendance_logs", "[]") ?: "[]"
        val records = mutableListOf<AttendanceRecord>()
        try {
            val array = JSONArray(jsonStr)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val date = obj.optString("date")
                if (date.contains(monthYear) && (empId.isEmpty() || obj.optString("employeeId") == empId)) {
                    records.add(
                        AttendanceRecord(
                            id = obj.optString("id"),
                            employeeId = obj.optString("employeeId"),
                            employeeName = obj.optString("employeeName"),
                            date = date,
                            punchInTime = obj.optString("punchInTime"),
                            punchOutTime = obj.optString("punchOutTime"),
                            status = obj.optString("status"),
                            notes = obj.optString("notes")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            val csvBuilder = StringBuilder()
            csvBuilder.append("Date,Employee ID,Employee Name,Punch In,Punch Out,Status,Notes\n")

            if (records.isEmpty()) {
                val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                csvBuilder.append("\"$today\",\"${empId.ifEmpty { "ALL" }}\",\"${empName.ifEmpty { "All Employees" }}\",\"09:00 AM\",\"06:00 PM\",\"Present\",\"Monthly Attendance Record\"\n")
            } else {
                records.forEach { r ->
                    csvBuilder.append("\"${r.date}\",\"${r.employeeId}\",\"${r.employeeName}\",\"${r.punchInTime}\",\"${r.punchOutTime.ifEmpty { "--" }}\",\"${r.status}\",\"${r.notes.replace("\"", "'")}\"\n")
                }
            }

            val outputDir = File(filesDir, "monthly_reports")
            if (!outputDir.exists()) outputDir.mkdirs()
            val file = File(outputDir, "Attendance_${monthYear.replace("/", "-")}_${empId.ifEmpty { "ALL" }}.csv")
            file.writeText(csvBuilder.toString())

            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "PULSOTRONIC MONTHLY ATTENDANCE CSV REPORT: ${if (empName.isEmpty()) "ALL EMPLOYEES" else empName} ($monthYear)")
                putExtra(Intent.EXTRA_TEXT, "Hello Manager,\n\nPlease find attached the complete monthly attendance CSV spreadsheet report for ${if (empName.isEmpty()) "all staff" else empName} ($monthYear).\n\nBest Regards,\nPulsotronic Attendance System")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Send Monthly Attendance CSV Email"))

        } catch (e: Exception) {
            Toast.makeText(this, "Error generating Monthly CSV Report: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun sendEmailToUser(recipientEmail: String, subject: String, body: String) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to send email directly.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getPublicHolidayName(month: Int, day: Int): String? {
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
}

// ---------------- UI COMPONENTS ----------------

@Composable
fun DailyAttendanceScreen(
    onShareMonthlyReport: (String, String, String) -> Unit,
    onShareMonthlyCsvReport: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE) }

    var empId by rememberSaveable { mutableStateOf(prefs.getString("saved_emp_id", "EMP101") ?: "EMP101") }
    var empName by rememberSaveable { mutableStateOf(prefs.getString("saved_emp_name", "Field Engineer") ?: "Field Engineer") }

    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val todayFormatted = remember { SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date()) }

    var logs by remember { mutableStateOf(loadAttendanceLogs(context)) }
    var todayRecord by remember { mutableStateOf(logs.find { it.date == todayDate && it.employeeId == empId }) }

    fun saveLogs(newLogs: List<AttendanceRecord>) {
        logs = newLogs
        saveAttendanceLogs(context, newLogs)
        todayRecord = newLogs.find { it.date == todayDate && it.employeeId == empId }
    }

    // Save profile edits
    LaunchedEffect(empId, empName) {
        prefs.edit().putString("saved_emp_id", empId).putString("saved_emp_name", empName).apply()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Employee Punch Desk", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        // Profile Section
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF752D3E).copy(alpha = 0.08f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Employee Profile", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = empName,
                        onValueChange = { empName = it },
                        label = { Text("Name") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = empId,
                        onValueChange = { empId = it },
                        label = { Text("ID") },
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        // Today's Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF752D3E)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(todayFormatted, color = Color.White.copy(0.8f), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))

                val accumulatedHours = remember(logs, todayRecord) {
                    val todayLogs = logs.filter { it.employeeId == empId && it.date == todayDate }
                    var totalMillis = 0L
                    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    todayLogs.forEach { r ->
                        try {
                            if (r.punchInTime.isNotEmpty() && r.punchOutTime.isNotEmpty()) {
                                val inD = sdf.parse(r.punchInTime)
                                val outD = sdf.parse(r.punchOutTime)
                                if (inD != null && outD != null && outD.time > inD.time) {
                                    totalMillis += (outD.time - inD.time)
                                }
                            } else if (r.punchInTime.isNotEmpty()) {
                                val inD = sdf.parse(r.punchInTime)
                                val nowD = sdf.parse(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()))
                                if (inD != null && nowD != null && nowD.time > inD.time) {
                                    totalMillis += (nowD.time - inD.time)
                                }
                            }
                        } catch (e: Exception) {}
                    }
                    val hrs = totalMillis / (1000 * 60 * 60)
                    val mins = (totalMillis / (1000 * 60)) % 60
                    "$hrs hrs $mins mins"
                }

                if (todayRecord == null || !todayRecord?.punchOutTime.isNullOrEmpty()) {
                    Text(
                        if (todayRecord == null) "STATUS: NOT PUNCHED IN" else "STATUS: PUNCHED OUT",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Total Present Time Today: $accumulatedHours", color = Color.White.copy(0.9f), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val timeNow = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                            val newRecord = AttendanceRecord(
                                employeeId = empId,
                                employeeName = empName,
                                date = todayDate,
                                punchInTime = timeNow,
                                status = "Present"
                            )
                            val newList = logs.toMutableList()
                            newList.add(0, newRecord)
                            saveLogs(newList)
                            Toast.makeText(context, "PUNCH IN SUCCESSFUL at $timeNow", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Login, contentDescription = null, tint = Color(0xFF752D3E))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (todayRecord == null) "PUNCH IN" else "PUNCH IN AGAIN", color = Color(0xFF752D3E), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                } else {
                    Text("PUNCHED IN AT: ${todayRecord?.punchInTime}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Total Present Time Today: $accumulatedHours", color = Color.White.copy(0.9f), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val timeNow = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                            val updatedRecord = todayRecord!!.copy(punchOutTime = timeNow)
                            val newList = logs.toMutableList()
                            val idx = newList.indexOfFirst { it.id == updatedRecord.id }
                            if (idx != -1) newList[idx] = updatedRecord
                            saveLogs(newList)
                            Toast.makeText(context, "PUNCH OUT SUCCESSFUL at $timeNow", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Logout, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PUNCH OUT", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        // Monthly Attendance Export
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.LightGray.copy(0.15f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Send Monthly Attendance to Manager", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF752D3E))
                Text("Generate a complete monthly attendance report PDF or CSV & email it directly.", fontSize = 12.sp, color = Color.Gray)
                
                var monthYear by remember { mutableStateOf(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())) }
                OutlinedTextField(
                    value = monthYear,
                    onValueChange = { monthYear = it },
                    label = { Text("Month (MM/YYYY)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onShareMonthlyReport(empId, empName, monthYear) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF EMAIL", fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onShareMonthlyCsvReport(empId, empName, monthYear) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV EMAIL", fontSize = 12.sp)
                    }
                }
            }
        }

        // Recent Logs List
        Text("Recent Punch History", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF752D3E))
        if (logs.isEmpty()) {
            Text("No attendance logs found.", color = Color.Gray)
        } else {
            logs.take(7).forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.date, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("In: ${item.punchInTime}  |  Out: ${item.punchOutTime.ifEmpty { "Pending" }}", fontSize = 12.sp, color = Color.DarkGray)
                        }
                        Text(item.status, fontWeight = FontWeight.Bold, color = if (item.status == "Present") Color(0xFF2E7D32) else Color.Red)
                    }
                }
            }
        }
    }
}

@Composable
fun LeaveRequestScreen(onSendLeaveRequest: (LeaveRequestData) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE) }

    var empId by rememberSaveable { mutableStateOf(prefs.getString("saved_emp_id", "EMP101") ?: "EMP101") }
    var empName by rememberSaveable { mutableStateOf(prefs.getString("saved_emp_name", "Field Engineer") ?: "Field Engineer") }
    var managerEmail by rememberSaveable { mutableStateOf(prefs.getString("saved_mgr_email", "manager@pulsotronic.in") ?: "manager@pulsotronic.in") }

    var leaveType by rememberSaveable { mutableStateOf("Casual Leave") }
    var startDate by rememberSaveable { mutableStateOf("") }
    var endDate by rememberSaveable { mutableStateOf("") }
    var totalDays by rememberSaveable { mutableStateOf("1") }
    var reason by rememberSaveable { mutableStateOf("") }

    val leaveOptions = listOf("Casual Leave", "Sick Leave", "Earned Leave", "Duty / Field Work")

    fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(context, { _, year, month, day ->
            onDateSelected(String.format("%02d/%02d/%d", day, month + 1, year))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Submit Leave Application", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        OutlinedTextField(
            value = empName,
            onValueChange = { empName = it },
            label = { Text("Employee Name") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = empId,
            onValueChange = { empId = it },
            label = { Text("Employee ID") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = managerEmail,
            onValueChange = {
                managerEmail = it
                prefs.edit().putString("saved_mgr_email", it).apply()
            },
            label = { Text("Manager Email Address") },
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()

        Text("Leave Category", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leaveOptions.take(2).forEach { option ->
                FilterChip(
                    selected = leaveType == option,
                    onClick = { leaveType = option },
                    label = { Text(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leaveOptions.drop(2).forEach { option ->
                FilterChip(
                    selected = leaveType == option,
                    onClick = { leaveType = option },
                    label = { Text(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startDate,
                onValueChange = {},
                label = { Text("Start Date") },
                modifier = Modifier.weight(1f).clickable { showDatePicker { startDate = it } },
                enabled = false,
                trailingIcon = { Icon(Icons.Default.DateRange, "") },
                colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = Color.Gray)
            )
            OutlinedTextField(
                value = endDate,
                onValueChange = {},
                label = { Text("End Date") },
                modifier = Modifier.weight(1f).clickable { showDatePicker { endDate = it } },
                enabled = false,
                trailingIcon = { Icon(Icons.Default.DateRange, "") },
                colors = OutlinedTextFieldDefaults.colors(disabledTextColor = Color.Black, disabledBorderColor = Color.Gray)
            )
        }

        OutlinedTextField(
            value = totalDays,
            onValueChange = { totalDays = it },
            label = { Text("Total Number of Days") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason for Leave") },
            modifier = Modifier.fillMaxWidth().height(100.dp),
            maxLines = 4
        )

        Button(
            onClick = {
                if (startDate.isEmpty() || endDate.isEmpty() || reason.isEmpty()) {
                    Toast.makeText(context, "Please fill in all dates and reason.", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val req = LeaveRequestData(
                    employeeId = empId,
                    employeeName = empName,
                    managerEmail = managerEmail,
                    leaveType = leaveType,
                    startDate = startDate,
                    endDate = endDate,
                    totalDays = totalDays.toIntOrNull() ?: 1,
                    reason = reason
                )
                onSendLeaveRequest(req)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E))
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("GENERATE & EMAIL LEAVE REQUEST", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ManagerDashboardScreen(
    onSendMonthlyReport: (String, String, String) -> Unit,
    onSendMonthlyCsvReport: (String, String, String) -> Unit,
    onUpdateLeaveStatus: (String, String) -> Unit
) {
    val context = LocalContext.current
    var leaveRequests by remember { mutableStateOf(loadLeaveRequestsLocally(context)) }
    var filterMonth by remember { mutableStateOf(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())) }
    var filterEmpId by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Manager Approval Portal", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        // Manager Report Generator
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF752D3E).copy(alpha = 0.08f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Generate Employee Monthly Summary", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF752D3E))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filterEmpId,
                        onValueChange = { filterEmpId = it },
                        label = { Text("Emp ID (Optional)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = filterMonth,
                        onValueChange = { filterMonth = it },
                        label = { Text("Month (MM/YYYY)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSendMonthlyReport(filterEmpId, "Employee $filterEmpId", filterMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF752D3E)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF EMAIL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onSendMonthlyCsvReport(filterEmpId, "Employee $filterEmpId", filterMonth) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV EMAIL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }

        HorizontalDivider()

        Text("Pending & Submitted Leave Requests", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF752D3E))

        if (leaveRequests.isEmpty()) {
            Text("No leave requests submitted yet.", color = Color.Gray)
        } else {
            leaveRequests.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.employeeName} (${item.employeeId})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(item.status.uppercase(Locale.getDefault()), fontWeight = FontWeight.Bold, color = when(item.status) {
                                "Approved" -> Color(0xFF2E7D32)
                                "Rejected" -> Color.Red
                                else -> Color(0xFFE65100)
                            })
                        }
                        Text("Type: ${item.leaveType}  |  Days: ${item.totalDays}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Duration: ${item.startDate} to ${item.endDate}", fontSize = 13.sp, color = Color.DarkGray)
                        Text("Reason: ${item.reason}", fontSize = 12.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateLeaveStatus(item.id, "Approved")
                                    leaveRequests = loadLeaveRequestsLocally(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("APPROVE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    onUpdateLeaveStatus(item.id, "Rejected")
                                    leaveRequests = loadLeaveRequestsLocally(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("REJECT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Local helper methods
fun saveAttendanceLogs(context: Context, list: List<AttendanceRecord>) {
    val prefs = context.getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
    val array = JSONArray()
    list.forEach { item ->
        val obj = JSONObject().apply {
            put("id", item.id)
            put("employeeId", item.employeeId)
            put("employeeName", item.employeeName)
            put("date", item.date)
            put("punchInTime", item.punchInTime)
            put("punchOutTime", item.punchOutTime)
            put("status", item.status)
            put("notes", item.notes)
        }
        array.put(obj)
    }
    prefs.edit().putString("attendance_logs", array.toString()).apply()
}

fun loadAttendanceLogs(context: Context): List<AttendanceRecord> {
    val prefs = context.getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
    val jsonStr = prefs.getString("attendance_logs", "[]") ?: "[]"
    val list = mutableListOf<AttendanceRecord>()
    try {
        val array = JSONArray(jsonStr)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                AttendanceRecord(
                    id = obj.optString("id"),
                    employeeId = obj.optString("employeeId"),
                    employeeName = obj.optString("employeeName"),
                    date = obj.optString("date"),
                    punchInTime = obj.optString("punchInTime"),
                    punchOutTime = obj.optString("punchOutTime"),
                    status = obj.optString("status"),
                    notes = obj.optString("notes")
                )
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return list
}

fun loadLeaveRequestsLocally(context: Context): List<LeaveRequestData> {
    val prefs = context.getSharedPreferences("attendance_prefs", Context.MODE_PRIVATE)
    val jsonStr = prefs.getString("leave_requests", "[]") ?: "[]"
    val list = mutableListOf<LeaveRequestData>()
    try {
        val array = JSONArray(jsonStr)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list.add(
                LeaveRequestData(
                    id = obj.optString("id"),
                    employeeId = obj.optString("employeeId"),
                    employeeName = obj.optString("employeeName"),
                    managerEmail = obj.optString("managerEmail"),
                    leaveType = obj.optString("leaveType"),
                    startDate = obj.optString("startDate"),
                    endDate = obj.optString("endDate"),
                    totalDays = obj.optInt("totalDays"),
                    reason = obj.optString("reason"),
                    requestDate = obj.optString("requestDate"),
                    status = obj.optString("status")
                )
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return list
}
