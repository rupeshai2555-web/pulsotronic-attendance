package com.pulsotronic.attendance.ui.screens

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveScreen(
    user: EmployeeUser,
    leaveRequests: List<LeaveRequestItem>,
    onSubmitLeave: (String, String, String, Int, String) -> Unit
) {
    val context = LocalContext.current
    var localLeaves by remember(leaveRequests) { mutableStateOf(leaveRequests) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    var leaveType by rememberSaveable { mutableStateOf("Casual Leave") }
    var startDate by rememberSaveable { mutableStateOf("") }
    var endDate by rememberSaveable { mutableStateOf("") }
    var totalDays by rememberSaveable { mutableStateOf("1") }
    var reason by rememberSaveable { mutableStateOf("") }

    val leaveOptions = listOf("Casual Leave", "Sick Leave", "Earned Leave", "Duty / Field Work")

    fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(context, { _, year, month, day ->
            onDateSelected(String.format(Locale.getDefault(), "%02d/%02d/%d", day, month + 1, year))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    fun refreshFromServer() {
        isRefreshing = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val url = java.net.URL("http://10.0.2.2:3000/api/v1/attendance/leave/requests")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 3000
                conn.readTimeout = 3000
                if (conn.responseCode == 200) {
                    val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                    val array = org.json.JSONArray(jsonStr)
                    val list = mutableListOf<LeaveRequestItem>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val empId = obj.optString("employeeId").ifEmpty { obj.optString("EmployeeId") }
                        if (empId.equals(user.employeeId, ignoreCase = true)) {
                            list.add(
                                LeaveRequestItem(
                                    id = obj.optString("id").ifEmpty { obj.optString("Id") },
                                    employeeId = empId,
                                    employeeName = obj.optString("employeeName").ifEmpty { obj.optString("EmployeeName") },
                                    leaveType = obj.optString("leaveType").ifEmpty { obj.optString("LeaveType") },
                                    startDate = obj.optString("startDate").ifEmpty { obj.optString("StartDate") },
                                    endDate = obj.optString("endDate").ifEmpty { obj.optString("EndDate") },
                                    totalDays = obj.optInt("totalDays", obj.optInt("TotalDays", 1)),
                                    reason = obj.optString("reason").ifEmpty { obj.optString("Reason") },
                                    requestDate = obj.optString("requestDate").ifEmpty { obj.optString("RequestDate") ?: "" },
                                    status = obj.optString("status").ifEmpty { obj.optString("Status") ?: "Pending" }
                                )
                            )
                        }
                    }
                    withContext(Dispatchers.Main) {
                        if (list.isNotEmpty()) localLeaves = list
                        isRefreshing = false
                        Toast.makeText(context, "Leave statuses updated from portal!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) { isRefreshing = false }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { isRefreshing = false }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F6F9))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Apply For Leave", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor)

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Select Leave Type", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PulsotronicMaroonColor)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    leaveOptions.take(2).forEach { option ->
                        FilterChip(
                            selected = leaveType == option,
                            onClick = { leaveType = option },
                            label = { Text(option) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    leaveOptions.drop(2).forEach { option ->
                        FilterChip(
                            selected = leaveType == option,
                            onClick = { leaveType = option },
                            label = { Text(option) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PulsotronicMaroonColor, selectedLabelColor = Color.White)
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
                    modifier = Modifier.fillMaxWidth().height(90.dp),
                    maxLines = 3
                )

                Button(
                    onClick = {
                        if (startDate.isNotBlank() && endDate.isNotBlank() && reason.isNotBlank()) {
                            onSubmitLeave(leaveType, startDate, endDate, totalDays.toIntOrNull() ?: 1, reason)
                            startDate = ""
                            endDate = ""
                            reason = ""
                            Toast.makeText(context, "Leave request submitted & synced!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PulsotronicMaroonColor),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("SUBMIT LEAVE REQUEST", fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("My Leave Applications", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PulsotronicMaroonColor)
            TextButton(onClick = { refreshFromServer() }, enabled = !isRefreshing) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isRefreshing) "Syncing..." else "REFRESH STATUS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (localLeaves.isEmpty()) {
            Text("No leave applications submitted yet.", color = Color.Gray, fontSize = 13.sp)
        } else {
            localLeaves.forEach { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.leaveType, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                item.status.uppercase(Locale.getDefault()),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = when (item.status) {
                                    "Approved" -> Color(0xFF2E7D32)
                                    "Rejected" -> Color.Red
                                    else -> Color(0xFFE65100)
                                }
                            )
                        }
                        Text("Duration: ${item.startDate} to ${item.endDate} (${item.totalDays} Days)", fontSize = 12.sp, color = Color.DarkGray)
                        Text("Reason: ${item.reason}", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
