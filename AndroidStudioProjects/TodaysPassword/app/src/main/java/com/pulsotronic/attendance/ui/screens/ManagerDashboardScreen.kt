package com.pulsotronic.attendance.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulsotronic.attendance.model.EmployeeUser
import com.pulsotronic.attendance.model.LeaveRequestItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class EmployeeLiveStatus(
    val empId: String,
    val name: String,
    val department: String,
    val punchIn: String,
    val punchOut: String,
    val workingHours: String,
    val status: String // Present, Late, Leave, Absent
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagerDashboardScreen(
    user: EmployeeUser,
    leaveRequests: List<LeaveRequestItem>,
    onUpdateEmployee: (EmployeeUser, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Live Attendance, 1: Leave Requests, 2: Monthly Reports, 3: Geofence & Devices

    val todayDate = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val allLogs = remember { com.example.todayspassword.loadAttendanceLogs(context) }
    
    val totalStaffCount = 9 // PULSO001 to PULSO009
    
    val presentTodayCount = remember(allLogs, todayDate) {
        allLogs.filter { it.date == todayDate && it.punchInTime.isNotEmpty() }
            .map { it.employeeId }
            .distinct()
            .size
    }

    val onLeaveCount = remember(leaveRequests) {
        leaveRequests.count { it.status == "Approved" }
    }

    val liveTeamList = remember { emptyList<EmployeeLiveStatus>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6F9))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Manager Header Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = PulsotronicMaroonColor),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("MANAGER & ADMIN PORTAL", color = Color.White.copy(0.8f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(user.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${user.designation} (${user.department})", color = Color.White.copy(0.9f), fontSize = 12.sp)
                    }
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("ADMIN ROLE", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = PulsotronicMaroonColor, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }
            }
        }

        // Live Team Summary Stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatBox("Total Staff", "$totalStaffCount", Color(0xFF752E3F), Modifier.weight(1f))
            StatBox("Present", "$presentTodayCount", Color(0xFF2E7D32), Modifier.weight(1f))
            StatBox("On Leave", "$onLeaveCount", Color(0xFFE65100), Modifier.weight(1f))
        }

        // Sub Navigation Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Live Team", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("Employees", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                label = { Text("Leaves", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                label = { Text("Reports", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                label = { Text("Geofence", fontSize = 10.sp) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
            )
        }

        // Tab Content
        when (selectedTab) {
            0 -> LiveTeamAttendanceSection(liveTeamList)
            1 -> EmployeeMasterSection(onUpdateEmployee = onUpdateEmployee)
            2 -> LeaveApprovalsSection(leaveRequests)
            3 -> ReportsGeneratorSection()
            4 -> GeofenceDeviceSection()
        }
    }
}

@Composable
fun StatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = color)
            Text(label, fontSize = 10.sp, color = Color.Gray)
        }
    }
}

@Composable
fun EmployeeMasterSection(
    onUpdateEmployee: (EmployeeUser, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEmployee by remember { mutableStateOf<EmployeeUser?>(null) }
    val coroutineScope = rememberCoroutineScope()
    var isSyncingEmps by remember { mutableStateOf(false) }

    var empList by remember {
        mutableStateOf(
            listOf(
                EmployeeUser("PULSO001", "Swapnil Kamthe", "Management", "Managing Partner", "sk@pulsotronic.co.in", role = "Manager"),
                EmployeeUser("PULSO002", "Mangesh Olokar", "Production & Service", "Production & Service Manager", "mo@pulsotronic.co.in", role = "Employee"),
                EmployeeUser("PULSO003", "Magesh Karunakaran", "Sales & Service", "Sales and Service Manager South Region", "magesh.k@pulsotronic.in", role = "Manager"),
                EmployeeUser("PULSO004", "Rupesh Naik", "Technical Services & Management", "Technical Lead & Manager", "rupesh.naik@pulsotronic.in", role = "Manager"),
                EmployeeUser("PULSO005", "Siddhhesh Jadhav", "Design Department", "Sr Design and Project Engineer", "Project1@pulsotronic.co.in", role = "Employee"),
                EmployeeUser("PULSO006", "Amol Suravade", "Technical Services", "Field Service Engineer", "amol.suravade@pulsotronic.co.in", role = "Employee"),
                EmployeeUser("PULSO007", "Akshay", "Technical Services", "Field Service Engineer", "akshay@pulsotronic.co.in", role = "Employee"),
                EmployeeUser("PULSO008", "Sumit", "Technical Services", "Field Service Engineer", "sumit@pulsotronic.co.in", role = "Employee"),
                EmployeeUser("PULSO009", "Monal Patil", "Sales & Service", "Sr Sales and Application Engineer", "West1@pulsotronic.co.in", role = "Employee")
            )
        )
    }

    fun fetchEmployeesFromServer() {
        isSyncingEmps = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val url = java.net.URL("https://pulsotronic-attendance.vercel.app/api/employees")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 3000
                conn.readTimeout = 3000
                if (conn.responseCode == 200) {
                    val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                    val array = org.json.JSONArray(jsonStr)
                    val list = mutableListOf<EmployeeUser>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        list.add(
                            EmployeeUser(
                                employeeId = obj.optString("empId").ifEmpty { obj.optString("employeeId") },
                                name = obj.optString("name"),
                                department = obj.optString("dept").ifEmpty { obj.optString("department") },
                                designation = obj.optString("designation"),
                                email = obj.optString("email"),
                                role = obj.optString("role", "Employee")
                            )
                        )
                    }
                    withContext(Dispatchers.Main) {
                        if (list.isNotEmpty()) empList = list
                        isSyncingEmps = false
                        Toast.makeText(context, "Employees synced from web portal!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) { isSyncingEmps = false }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { isSyncingEmps = false }
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchEmployeesFromServer()
    }

    if (showAddDialog) {
        AddEmployeeDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { newEmp, pass ->
                empList = listOf(newEmp) + empList
                onUpdateEmployee(newEmp, pass)
                showAddDialog = false
                Toast.makeText(context, "NEW EMPLOYEE ${newEmp.name} (${newEmp.employeeId}) CREATED!", Toast.LENGTH_LONG).show()

                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val url = java.net.URL("http://10.0.2.2:3000/api/employees/update")
                        val conn = url.openConnection() as java.net.HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.doOutput = true
                        val jsonBody = org.json.JSONObject().apply {
                            put("empId", newEmp.employeeId)
                            put("name", newEmp.name)
                            put("email", newEmp.email)
                            put("dept", newEmp.department)
                            put("designation", newEmp.designation)
                            put("role", newEmp.role)
                            put("password", pass)
                        }
                        conn.outputStream.write(jsonBody.toString().toByteArray())
                        conn.inputStream.close()
                    } catch (_: Exception) {}
                }
            }
        )
    }

    if (editingEmployee != null) {
        EditEmployeeDialog(
            employee = editingEmployee!!,
            onDismiss = { editingEmployee = null },
            onSave = { updatedEmp, pass ->
                empList = empList.map { if (it.employeeId == updatedEmp.employeeId) updatedEmp else it }
                onUpdateEmployee(updatedEmp, pass)
                editingEmployee = null
                Toast.makeText(context, "EMPLOYEE ${updatedEmp.name} UPDATED!", Toast.LENGTH_LONG).show()

                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val url = java.net.URL("http://10.0.2.2:3000/api/employees/update")
                        val conn = url.openConnection() as java.net.HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.doOutput = true
                        val jsonBody = org.json.JSONObject().apply {
                            put("empId", updatedEmp.employeeId)
                            put("name", updatedEmp.name)
                            put("email", updatedEmp.email)
                            put("dept", updatedEmp.department)
                            put("designation", updatedEmp.designation)
                            put("role", updatedEmp.role)
                            put("password", pass)
                        }
                        conn.outputStream.write(jsonBody.toString().toByteArray())
                        conn.inputStream.close()
                    } catch (_: Exception) {}
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Employee Master Management", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)
                    Text("Default Passwords: password123", fontSize = 11.sp, color = Color.Gray)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { fetchEmployeesFromServer() }, enabled = !isSyncingEmps) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(if (isSyncingEmps) "Syncing..." else "SYNC", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showAddDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ADD", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (empList.isEmpty()) {
                Text("No employees registered yet. Tap '+ ADD EMPLOYEE' to add staff.", color = Color.Gray, fontSize = 13.sp)
            } else {
                empList.forEach { emp ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${emp.name} (${emp.employeeId})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Surface(
                                color = if (emp.role == "Manager") PulsotronicMaroonColor.copy(0.12f) else Color.LightGray.copy(0.3f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    emp.role.uppercase(Locale.getDefault()),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (emp.role == "Manager") PulsotronicMaroonColor else Color.DarkGray
                                )
                            }
                        }
                        Text("${emp.designation}  |  ${emp.department}", fontSize = 12.sp, color = Color.DarkGray)
                        Text("Email: ${emp.email}  |  Password: password123", fontSize = 11.sp, color = Color.Gray)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = { editingEmployee = emp },
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = PulsotronicMaroonColor)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("EDIT DETAILS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun EditEmployeeDialog(
    employee: EmployeeUser,
    onDismiss: () -> Unit,
    onSave: (EmployeeUser, String) -> Unit
) {
    var name by remember { mutableStateOf(employee.name) }
    var dept by remember { mutableStateOf(employee.department) }
    var desig by remember { mutableStateOf(employee.designation) }
    var email by remember { mutableStateOf(employee.email) }
    var password by remember { mutableStateOf("password123") }
    var isManagerRole by remember { mutableStateOf(employee.role == "Manager") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Employee: ${employee.employeeId}", fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = employee.employeeId,
                    onValueChange = {},
                    label = { Text("Employee ID") },
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = dept,
                    onValueChange = { dept = it },
                    label = { Text("Department") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = desig,
                    onValueChange = { desig = it },
                    label = { Text("Designation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Update Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isManagerRole,
                        onCheckedChange = { isManagerRole = it }
                    )
                    Text("Grant Manager / Admin Access", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            employee.copy(
                                name = name.trim(),
                                department = dept.trim(),
                                designation = desig.trim(),
                                email = email.trim(),
                                role = if (isManagerRole) "Manager" else "Employee"
                            ),
                            password.trim().ifEmpty { "password123" }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor)
            ) {
                Text("UPDATE DETAILS", fontWeight = FontWeight.Bold)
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
fun AddEmployeeDialog(
    onDismiss: () -> Unit,
    onAdd: (EmployeeUser, String) -> Unit
) {
    var empId by remember { mutableStateOf("PULSO121") }
    var name by remember { mutableStateOf("") }
    var dept by remember { mutableStateOf("Technical Services") }
    var desig by remember { mutableStateOf("Service Engineer") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("password123") }
    var isManagerRole by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Employee", fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = empId,
                    onValueChange = { empId = it },
                    label = { Text("Employee ID (e.g. PULSO121)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (email.isEmpty()) email = "${it.lowercase().replace(" ", ".")}@pulsotronic.in"
                    },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = dept,
                    onValueChange = { dept = it },
                    label = { Text("Department") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = desig,
                    onValueChange = { desig = it },
                    label = { Text("Designation") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Assigned Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isManagerRole,
                        onCheckedChange = { isManagerRole = it }
                    )
                    Text("Grant Manager / Admin Access", fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (empId.isNotBlank() && name.isNotBlank()) {
                        onAdd(
                            EmployeeUser(
                                employeeId = empId.trim().uppercase(Locale.getDefault()),
                                name = name.trim(),
                                department = dept.trim(),
                                designation = desig.trim(),
                                email = email.trim(),
                                role = if (isManagerRole) "Manager" else "Employee"
                            ),
                            password.trim().ifEmpty { "password123" }
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor)
            ) {
                Text("CREATE EMPLOYEE", fontWeight = FontWeight.Bold)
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
fun LiveTeamAttendanceSection(list: List<EmployeeLiveStatus>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Live Employee Attendance Table", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)

            if (list.isEmpty()) {
                Text("No live employee attendance records for today.", color = Color.Gray, fontSize = 13.sp)
            } else {
                list.forEach { emp ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FAFB)),
                        border = CardDefaults.outlinedCardBorder()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${emp.name} (${emp.empId})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("In: ${emp.punchIn}  |  Out: ${emp.punchOut}", fontSize = 12.sp, color = Color.DarkGray)
                                Text("Duration: ${emp.workingHours}", fontSize = 11.sp, color = Color.Gray)
                            }
                            Surface(
                                color = when (emp.status) {
                                    "Present" -> Color(0xFF2E7D32).copy(alpha = 0.12f)
                                    "Late" -> Color(0xFFE65100).copy(alpha = 0.12f)
                                    else -> Color.Red.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    emp.status,
                                    color = when (emp.status) {
                                        "Present" -> Color(0xFF2E7D32)
                                        "Late" -> Color(0xFFE65100)
                                        else -> Color.Red
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LeaveApprovalsSection(leaveRequests: List<LeaveRequestItem>) {
    val context = LocalContext.current
    var requests by remember(leaveRequests) {
        mutableStateOf(leaveRequests)
    }

    fun persistLeaveStatus(reqList: List<LeaveRequestItem>) {
        val prefs = context.getSharedPreferences("attendance_prefs", android.content.Context.MODE_PRIVATE)
        val jsonArray = org.json.JSONArray()
        reqList.forEach { item ->
            val obj = org.json.JSONObject().apply {
                put("id", item.id)
                put("employeeId", item.employeeId)
                put("employeeName", item.employeeName)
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
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pending Leave Approval Desk", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)

            if (requests.isEmpty()) {
                Text("No pending leave applications.", color = Color.Gray, fontSize = 13.sp)
            } else {
                requests.forEach { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${item.employeeName} (${item.employeeId})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(item.status, fontWeight = FontWeight.Bold, color = if (item.status == "Approved") Color(0xFF2E7D32) else if (item.status == "Rejected") Color.Red else Color(0xFFE65100), fontSize = 12.sp)
                            }
                            Text("Type: ${item.leaveType} (${item.totalDays} Days)", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("Dates: ${item.startDate} to ${item.endDate}", fontSize = 12.sp, color = Color.DarkGray)
                            Text("Reason: ${item.reason}", fontSize = 11.sp, color = Color.Gray)

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        requests = requests.map { if (it.id == item.id) it.copy(status = "Approved") else it }
                                        persistLeaveStatus(requests)
                                        Toast.makeText(context, "Leave Request ${item.id} APPROVED", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Text("APPROVE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        requests = requests.map { if (it.id == item.id) it.copy(status = "Rejected") else it }
                                        persistLeaveStatus(requests)
                                        Toast.makeText(context, "Leave Request ${item.id} REJECTED", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                                    modifier = Modifier.weight(1f).height(38.dp)
                                ) {
                                    Text("REJECT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsGeneratorSection() {
    var targetEmpId by rememberSaveable { mutableStateOf("") }
    var targetMonth by rememberSaveable { mutableStateOf(SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())) }
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Monthly Attendance Report Generator", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)

            OutlinedTextField(
                value = targetEmpId,
                onValueChange = { targetEmpId = it },
                label = { Text("Employee ID (or leave blank for ALL)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = targetMonth,
                onValueChange = { targetMonth = it },
                label = { Text("Month & Year (MM/YYYY)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val intent = Intent(context, com.example.todayspassword.AttendanceLeaveActivity::class.java).apply {
                            putExtra("action", "generate_pdf_report")
                            putExtra("empId", targetEmpId)
                            putExtra("monthYear", targetMonth)
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF REPORT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Button(
                    onClick = {
                        val intent = Intent(context, com.example.todayspassword.AttendanceLeaveActivity::class.java).apply {
                            putExtra("action", "generate_csv_report")
                            putExtra("empId", targetEmpId)
                            putExtra("monthYear", targetMonth)
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV EMAIL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun GeofenceDeviceSection() {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Pulsotronic Pune Office GPS Geofence", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PulsotronicMaroonColor)

            Text("Office Location: Pulsotronic India Technology LLP, Pune", fontSize = 13.sp, color = Color.DarkGray)
            Text("Latitude: 18.5204  |  Longitude: 73.8567", fontSize = 12.sp, color = Color.Gray)
            Text("Geofence Radius: 150 Metres", fontSize = 12.sp, color = Color.Gray)
            Text("Target GPS Accuracy: 50 Metres", fontSize = 12.sp, color = Color.Gray)

            Divider()

            Text("Single Device Unbind Control", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PulsotronicMaroonColor)
            Text("If an employee changes their smartphone, Admin can reset their device registration.", fontSize = 12.sp, color = Color.Gray)

            Button(
                onClick = {
                    Toast.makeText(context, "Single Device Unbind panel open.", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0288D1)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PhonelinkErase, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("RESET REGISTERED EMPLOYEE DEVICE")
            }

            Divider()

            Text("Factory Reset Control", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.Red)
            Text("Clear all attendance punches, leave requests, and local cache.", fontSize = 12.sp, color = Color.Gray)

            Button(
                onClick = {
                    val prefs = context.getSharedPreferences("attendance_prefs", android.content.Context.MODE_PRIVATE)
                    prefs.edit().clear().apply()
                    Toast.makeText(context, "All app data, punches & leaves reset successfully!", Toast.LENGTH_LONG).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("RESET ALL APP DATA & PUNCHES")
            }
        }
    }
}
