package com.pulsotronic.attendance.data.repository

import android.content.Context
import com.pulsotronic.attendance.data.local.AttendanceDatabase
import com.pulsotronic.attendance.data.local.AttendanceEntity
import com.pulsotronic.attendance.data.local.KeystoreManager
import com.pulsotronic.attendance.data.local.LeaveEntity
import com.pulsotronic.attendance.data.local.OfficeConfigEntity
import com.pulsotronic.attendance.data.location.LocationHelper
import com.pulsotronic.attendance.data.location.LocationResult
import com.pulsotronic.attendance.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class AttendanceRepository(private val context: Context) {

    private val db = AttendanceDatabase.getInstance(context)
    private val dao = db.attendanceDao()
    private val keystoreManager = KeystoreManager(context)
    private val locationHelper = LocationHelper(context)

    private val prefs = context.getSharedPreferences("pulsotronic_auth_prefs", Context.MODE_PRIVATE)

    // Master list of pre-seeded Pulsotronic Employees
    private val defaultEmployees = mapOf(
        "PULSO001" to EmployeeUser("PULSO001", "Swapnil Kamthe", "Management", "Managing Partner", "sk@pulsotronic.co.in", "Manager"),
        "PULSO002" to EmployeeUser("PULSO002", "Mangesh Olokar", "Production & Service", "Production & Service Manager", "mo@pulsotronic.co.in", "Employee"),
        "PULSO003" to EmployeeUser("PULSO003", "Magesh Karunakaran", "Technical Services", "Field Service Engineer", "magesh.k@pulsotronic.in", "Employee"),
        "PULSO004" to EmployeeUser("PULSO004", "Rupesh Naik", "Technical Services & Management", "Technical Lead & Manager", "rupesh.naik@pulsotronic.in", "Manager"),
        "PULSO005" to EmployeeUser("PULSO005", "Siddhhesh Jadhav", "Design Department", "Sr Design and Project Engineer", "Project1@pulsotronic.co.in", "Employee"),
        "PULSO006" to EmployeeUser("PULSO006", "Amol Suravade", "Technical Services", "Field Service Engineer", "amol.suravade@pulsotronic.co.in", "Employee"),
        "PULSO007" to EmployeeUser("PULSO007", "Akshay", "Technical Services", "Field Service Engineer", "akshay@pulsotronic.co.in", "Employee"),
        "PULSO008" to EmployeeUser("PULSO008", "Sumit", "Technical Services", "Field Service Engineer", "sumit@pulsotronic.co.in", "Employee"),
        "PULSO009" to EmployeeUser("PULSO009", "Monal Patil", "Sales & Service", "Sr Sales and Application Engineer", "West1@pulsotronic.co.in", "Employee"),
        "PULSO101" to EmployeeUser("PULSO101", "Rahul Sharma", "Technical Services & Engineering", "Senior Service Engineer", "rahul.sharma@pulsotronic.in", "Employee"),
        "PULSO102" to EmployeeUser("PULSO102", "Priya Patel", "Technical Services & Engineering", "Commissioning Specialist", "priya.patel@pulsotronic.in", "Employee"),
        "PULSO103" to EmployeeUser("PULSO103", "Amit Deshmukh", "Sales & Marketing", "Regional Sales Executive", "amit.deshmukh@pulsotronic.in", "Employee"),
        "PULSO104" to EmployeeUser("PULSO104", "Sneha Kulkarni", "Administration & HR", "HR Executive / Lead", "sneha.kulkarni@pulsotronic.in", "Manager"),
        "PULSO105" to EmployeeUser("PULSO105", "Vikram Singh", "Technical Services & Engineering", "Checkweigher Specialist", "vikram.singh@pulsotronic.in", "Employee"),
        "PULSO106" to EmployeeUser("PULSO106", "Ananya Joshi", "Sales & Marketing", "Sales Manager", "ananya.joshi@pulsotronic.in", "Manager"),
        "PULSO107" to EmployeeUser("PULSO107", "Sachin Pawar", "Technical Services & Engineering", "Metal Detector Tech", "sachin.pawar@pulsotronic.in", "Employee"),
        "PULSO108" to EmployeeUser("PULSO108", "Neha Gupta", "Administration & HR", "Admin Officer", "neha.gupta@pulsotronic.in", "Employee"),
        "PULSO109" to EmployeeUser("PULSO109", "Rohan Mehta", "Technical Services & Engineering", "Field Technician", "rohan.mehta@pulsotronic.in", "Employee"),
        "PULSO110" to EmployeeUser("PULSO110", "Pooja Verma", "Sales & Marketing", "Marketing Specialist", "pooja.verma@pulsotronic.in", "Employee"),
        "PULSO111" to EmployeeUser("PULSO111", "Aditya Kadam", "Technical Services & Engineering", "Service Engineer", "aditya.kadam@pulsotronic.in", "Employee"),
        "PULSO112" to EmployeeUser("PULSO112", "Kavita Shinde", "Administration & HR", "Accounts Officer", "kavita.shinde@pulsotronic.in", "Employee"),
        "PULSO113" to EmployeeUser("PULSO113", "Siddharth Rao", "Technical Services & Engineering", "Senior Support Engineer", "siddharth.rao@pulsotronic.in", "Employee"),
        "PULSO114" to EmployeeUser("PULSO114", "Meera Nair", "Sales & Marketing", "Sales Engineer", "meera.nair@pulsotronic.in", "Employee"),
        "PULSO115" to EmployeeUser("PULSO115", "Ganesh Jadhav", "Technical Services & Engineering", "Installation Trainee", "ganesh.jadhav@pulsotronic.in", "Employee"),
        "PULSO116" to EmployeeUser("PULSO116", "Ritu Roy", "Administration & HR", "Operations Coordinator", "ritu.roy@pulsotronic.in", "Employee"),
        "PULSO117" to EmployeeUser("PULSO117", "Deepak More", "Technical Services & Engineering", "Calibration Engineer", "deepak.more@pulsotronic.in", "Employee"),
        "PULSO118" to EmployeeUser("PULSO118", "Swati Bhosale", "Sales & Marketing", "Customer Success Rep", "swati.bhosale@pulsotronic.in", "Employee"),
        "PULSO119" to EmployeeUser("PULSO119", "Nitin Thorat", "Technical Services & Engineering", "Maintenance Lead", "nitin.thorat@pulsotronic.in", "Manager"),
        "PULSO120" to EmployeeUser("PULSO120", "Alok Pandey", "General Management & Administration", "General Manager", "alok.pandey@pulsotronic.in", "Manager")
    )

    // Sync remote profile from Web Admin Dashboard (checks http://10.0.2.2:3000 and http://10.0.2.2:3002)
    suspend fun syncRemoteEmployeeProfile(empId: String) {
        withContext(Dispatchers.IO) {
            val ports = listOf(3000, 3002, 3001)
            for (port in ports) {
                try {
                    val url = java.net.URL("http://10.0.2.2:$port/api/employees")
                    val conn = url.openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 1500
                    conn.readTimeout = 1500
                    conn.requestMethod = "GET"

                    if (conn.responseCode == 200) {
                        val jsonStr = conn.inputStream.bufferedReader().use { it.readText() }
                        val jsonArray = org.json.JSONArray(jsonStr)
                        val keyId = empId.trim().uppercase(Locale.getDefault())

                        for (i in 0 until jsonArray.length()) {
                            val obj = jsonArray.getJSONObject(i)
                            val id = obj.optString("empId", "").uppercase(Locale.getDefault())
                            if (id == keyId) {
                                val user = EmployeeUser(
                                    employeeId = id,
                                    name = obj.optString("name", "Employee $id"),
                                    department = obj.optString("dept", "Technical Services"),
                                    designation = obj.optString("designation", "Field Service Engineer"),
                                    email = obj.optString("email", "${id.lowercase()}@pulsotronic.in"),
                                    role = obj.optString("role", if (id in listOf("PULSO120", "PULSO104", "PULSO106", "PULSO119", "PULSO004")) "Manager" else "Employee"),
                                    registeredDeviceId = keystoreManager.getOrCreateHardwareDeviceId()
                                )
                                val defaultPass = if (id.startsWith("PULSO00")) id.lowercase(Locale.getDefault()) else "password123"
                                val pass = obj.optString("password", defaultPass)
                                saveOrUpdateEmployeeProfile(user, pass)
                                return@withContext
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Try next port
                }
            }
        }
    }

    // Dynamic Employee Master Store
    fun getEmployeeProfile(empId: String): Pair<EmployeeUser, String>? {
        val keyId = empId.trim().uppercase(Locale.getDefault())
        val name = prefs.getString("emp_name_$keyId", null)
        val defaultPass = if (keyId.startsWith("PULSO00")) keyId.lowercase(Locale.getDefault()) else "password123"
        val password = prefs.getString("emp_pass_$keyId", defaultPass) ?: defaultPass

        if (name != null) {
            val dept = prefs.getString("emp_dept_$keyId", "Technical Services & Engineering") ?: "Technical Services & Engineering"
            val desig = prefs.getString("emp_desig_$keyId", "Field Service Engineer") ?: "Field Service Engineer"
            val email = prefs.getString("emp_email_$keyId", "${keyId.lowercase(Locale.getDefault())}@pulsotronic.in") ?: "${keyId.lowercase(Locale.getDefault())}@pulsotronic.in"
            val role = prefs.getString("emp_role_$keyId", if (keyId in listOf("PULSO120", "PULSO104", "PULSO106", "PULSO119", "PULSO004")) "Manager" else "Employee") ?: "Employee"

            val user = EmployeeUser(
                employeeId = keyId,
                name = name,
                department = dept,
                designation = desig,
                email = email,
                role = role,
                registeredDeviceId = keystoreManager.getOrCreateHardwareDeviceId()
            )
            return Pair(user, password)
        } else if (defaultEmployees.containsKey(keyId)) {
            val defaultUser = defaultEmployees[keyId]!!
            saveOrUpdateEmployeeProfile(defaultUser, defaultPass)
            return Pair(defaultUser, defaultPass)
        }
        return null
    }

    fun saveOrUpdateEmployeeProfile(user: EmployeeUser, password: String = "password123") {
        val keyId = user.employeeId.trim().uppercase(Locale.getDefault())
        prefs.edit()
            .putString("emp_name_$keyId", user.name)
            .putString("emp_pass_$keyId", password)
            .putString("emp_dept_$keyId", user.department)
            .putString("emp_desig_$keyId", user.designation)
            .putString("emp_email_$keyId", user.email)
            .putString("emp_role_$keyId", user.role)
            .apply()
    }

    // Current logged in user session
    fun getSavedUser(): EmployeeUser? {
        val empId = prefs.getString("emp_id", null) ?: return null
        val profile = getEmployeeProfile(empId)
        if (profile != null) {
            return profile.first
        }
        val name = prefs.getString("emp_name", "Field Engineer") ?: "Field Engineer"
        val dept = prefs.getString("emp_dept", "Technical Services") ?: "Technical Services"
        val desig = prefs.getString("emp_desig", "Service Engineer") ?: "Service Engineer"
        val email = prefs.getString("emp_email", "employee@pulsotronic.in") ?: "employee@pulsotronic.in"
        val role = prefs.getString("emp_role", "Employee") ?: "Employee"
        return EmployeeUser(
            employeeId = empId,
            name = name,
            department = dept,
            designation = desig,
            email = email,
            role = role,
            registeredDeviceId = keystoreManager.getOrCreateHardwareDeviceId()
        )
    }

    fun saveUserSession(user: EmployeeUser, token: String) {
        prefs.edit()
            .putString("emp_id", user.employeeId)
            .putString("emp_name", user.name)
            .putString("emp_dept", user.department)
            .putString("emp_desig", user.designation)
            .putString("emp_email", user.email)
            .putString("emp_role", user.role)
            .putString("auth_token", token)
            .apply()

        keystoreManager.markDeviceRegistered(user.employeeId)
    }

    fun logout() {
        prefs.edit().clear().apply()
    }

    fun getDeviceId(): String {
        return keystoreManager.getOrCreateHardwareDeviceId()
    }

    suspend fun getOfficeConfig(): OfficeConfig {
        val cached = dao.getOfficeConfig()
        return if (cached != null) {
            OfficeConfig(
                officeName = cached.officeName,
                latitude = cached.latitude,
                longitude = cached.longitude,
                radiusMeters = cached.radiusMeters,
                targetAccuracyMeters = cached.targetAccuracyMeters,
                timezone = cached.timezone,
                gracePeriodMinutes = cached.gracePeriodMinutes
            )
        } else {
            OfficeConfig() // Default Pune office
        }
    }

    suspend fun saveOfficeConfigLocally(config: OfficeConfig) {
        dao.saveOfficeConfig(
            OfficeConfigEntity(
                id = 1,
                officeName = config.officeName,
                latitude = config.latitude,
                longitude = config.longitude,
                radiusMeters = config.radiusMeters,
                targetAccuracyMeters = config.targetAccuracyMeters,
                timezone = config.timezone,
                gracePeriodMinutes = config.gracePeriodMinutes
            )
        )
    }

    suspend fun getFreshLocation(officeConfig: OfficeConfig): LocationResult? {
        return locationHelper.getFreshLocation(officeConfig)
    }

    suspend fun recordPunch(
        employeeId: String,
        punchType: PunchType,
        locationResult: LocationResult,
        isOnline: Boolean,
        clientSiteName: String = ""
    ): AttendancePunch {
        val timestampStr = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        val eventId = UUID.randomUUID().toString()
        val idempotencyKey = UUID.randomUUID().toString()

        val syncStatus = if (isOnline && locationResult.isWithinGeofence && !locationResult.isMockLocation) {
            SyncStatus.VERIFIED
        } else if (!locationResult.isWithinGeofence || locationResult.isMockLocation || !locationResult.isAccuracyAcceptable) {
            SyncStatus.REVIEW_REQUIRED
        } else {
            SyncStatus.PENDING_SYNC
        }

        val mapsLink = "https://maps.google.com/?q=${locationResult.latitude},${locationResult.longitude}"
        val remarks = when {
            locationResult.isMockLocation -> "FLAGGED: Mock Location Detected"
            !locationResult.isAccuracyAcceptable -> "FLAGGED: Poor GPS Accuracy (${locationResult.accuracyMeters.toInt()}m)"
            !locationResult.isWithinGeofence -> {
                val site = if (clientSiteName.isNotBlank()) "Client Site: $clientSiteName" else "Onsite Field Visit"
                "$site (${locationResult.distanceToOfficeMeters.toInt()}m from office) | GPS Map: $mapsLink"
            }
            else -> "Verified Office Attendance | GPS Map: $mapsLink"
        }

        val entity = AttendanceEntity(
            eventId = eventId,
            employeeId = employeeId,
            deviceId = getDeviceId(),
            eventType = punchType.name,
            deviceTimestamp = timestampStr,
            serverReceivedAt = if (syncStatus == SyncStatus.VERIFIED) timestampStr else null,
            latitude = locationResult.latitude,
            longitude = locationResult.longitude,
            gpsAccuracy = locationResult.accuracyMeters,
            locationVerified = locationResult.isWithinGeofence && !locationResult.isMockLocation,
            syncStatus = syncStatus.name,
            idempotencyKey = idempotencyKey,
            remarks = remarks
        )

        dao.insertAttendanceEvent(entity)

        // Post to web admin portal server (Host 3000)
        withContext(Dispatchers.IO) {
            try {
                val url = java.net.URL("http://10.0.2.2:3000/api/v1/attendance/punch-in")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val jsonBody = org.json.JSONObject().apply {
                    put("eventId", eventId)
                    put("employeeId", employeeId)
                    put("deviceId", getDeviceId())
                    put("eventType", punchType.name)
                    put("deviceTimestamp", timestampStr)
                    put("latitude", locationResult.latitude)
                    put("longitude", locationResult.longitude)
                    put("gpsAccuracy", locationResult.accuracyMeters.toDouble())
                    put("isMockLocation", locationResult.isMockLocation)
                }
                conn.outputStream.write(jsonBody.toString().toByteArray())
                conn.inputStream.close()
            } catch (e: Exception) {
                // offline fallback
            }
        }

        return AttendancePunch(
            eventId = eventId,
            employeeId = employeeId,
            deviceId = getDeviceId(),
            eventType = punchType,
            deviceTimestamp = timestampStr,
            serverReceivedAt = entity.serverReceivedAt,
            latitude = locationResult.latitude,
            longitude = locationResult.longitude,
            gpsAccuracy = locationResult.accuracyMeters,
            locationVerified = entity.locationVerified,
            syncStatus = syncStatus,
            idempotencyKey = idempotencyKey,
            remarks = remarks
        )
    }

    suspend fun getTodayLatestPunch(employeeId: String): AttendancePunch? {
        val todayPattern = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) + "%"
        val entity = dao.getTodayLatestPunch(employeeId, todayPattern) ?: return null
        return AttendancePunch(
            eventId = entity.eventId,
            employeeId = entity.employeeId,
            deviceId = entity.deviceId,
            eventType = if (entity.eventType == "PUNCH_IN") PunchType.PUNCH_IN else PunchType.PUNCH_OUT,
            deviceTimestamp = entity.deviceTimestamp,
            serverReceivedAt = entity.serverReceivedAt,
            latitude = entity.latitude,
            longitude = entity.longitude,
            gpsAccuracy = entity.gpsAccuracy,
            locationVerified = entity.locationVerified,
            syncStatus = SyncStatus.valueOf(entity.syncStatus),
            idempotencyKey = entity.idempotencyKey,
            remarks = entity.remarks
        )
    }

    suspend fun getAttendanceHistory(employeeId: String): List<AttendancePunch> {
        return dao.getAttendanceHistory(employeeId).map { entity ->
            AttendancePunch(
                eventId = entity.eventId,
                employeeId = entity.employeeId,
                deviceId = entity.deviceId,
                eventType = if (entity.eventType == "PUNCH_IN") PunchType.PUNCH_IN else PunchType.PUNCH_OUT,
                deviceTimestamp = entity.deviceTimestamp,
                serverReceivedAt = entity.serverReceivedAt,
                latitude = entity.latitude,
                longitude = entity.longitude,
                gpsAccuracy = entity.gpsAccuracy,
                locationVerified = entity.locationVerified,
                syncStatus = SyncStatus.valueOf(entity.syncStatus),
                idempotencyKey = entity.idempotencyKey,
                remarks = entity.remarks
            )
        }
    }

    suspend fun getPendingSyncEvents(): List<AttendanceEntity> {
        return dao.getPendingSyncEvents()
    }

    suspend fun updateSyncedEvents(syncedEvents: List<AttendanceEntity>) {
        syncedEvents.forEach { event ->
            dao.updateAttendanceEvent(event.copy(syncStatus = SyncStatus.VERIFIED.name))
        }
    }

    suspend fun submitLeaveRequest(leave: LeaveRequestItem) {
        val entity = LeaveEntity(
            id = leave.id,
            employeeId = leave.employeeId,
            employeeName = leave.employeeName,
            leaveType = leave.leaveType,
            startDate = leave.startDate,
            endDate = leave.endDate,
            totalDays = leave.totalDays,
            reason = leave.reason,
            requestDate = leave.requestDate,
            status = leave.status
        )
        dao.insertLeaveRequest(entity)

        // Post to web admin portal server (Host 3000)
        withContext(Dispatchers.IO) {
            try {
                val url = java.net.URL("http://10.0.2.2:3000/api/v1/attendance/leave/apply")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                val jsonBody = org.json.JSONObject().apply {
                    put("id", leave.id)
                    put("employeeId", leave.employeeId)
                    put("employeeName", leave.employeeName)
                    put("leaveType", leave.leaveType)
                    put("startDate", leave.startDate)
                    put("endDate", leave.endDate)
                    put("totalDays", leave.totalDays)
                    put("reason", leave.reason)
                }
                conn.outputStream.write(jsonBody.toString().toByteArray())
                conn.inputStream.close()
            } catch (e: Exception) {
                // offline fallback
            }
        }
    }

    suspend fun recordManualPunch(
        employeeId: String,
        date: String, // yyyy-MM-dd
        punchInTime: String, // HH:mm:ss or HH:mm
        punchOutTime: String, // HH:mm:ss or HH:mm
        notes: String
    ) {
        val inTimestamp = if (punchInTime.length == 5) "$date $punchInTime:00" else "$date $punchInTime"
        val inEventId = UUID.randomUUID().toString()
        val inEntity = AttendanceEntity(
            eventId = inEventId,
            employeeId = employeeId,
            deviceId = getDeviceId(),
            eventType = PunchType.PUNCH_IN.name,
            deviceTimestamp = inTimestamp,
            serverReceivedAt = inTimestamp,
            latitude = 18.5204,
            longitude = 73.8567,
            gpsAccuracy = 10.0f,
            locationVerified = true,
            syncStatus = SyncStatus.VERIFIED.name,
            idempotencyKey = UUID.randomUUID().toString(),
            remarks = "MANUAL ENTRY: $notes"
        )
        dao.insertAttendanceEvent(inEntity)

        if (punchOutTime.isNotBlank()) {
            val outTimestamp = if (punchOutTime.length == 5) "$date $punchOutTime:00" else "$date $punchOutTime"
            val outEventId = UUID.randomUUID().toString()
            val outEntity = AttendanceEntity(
                eventId = outEventId,
                employeeId = employeeId,
                deviceId = getDeviceId(),
                eventType = PunchType.PUNCH_OUT.name,
                deviceTimestamp = outTimestamp,
                serverReceivedAt = outTimestamp,
                latitude = 18.5204,
                longitude = 73.8567,
                gpsAccuracy = 10.0f,
                locationVerified = true,
                syncStatus = SyncStatus.VERIFIED.name,
                idempotencyKey = UUID.randomUUID().toString(),
                remarks = "MANUAL ENTRY: $notes"
            )
            dao.insertAttendanceEvent(outEntity)
        }
    }

    suspend fun getLeaveRequests(employeeId: String): List<LeaveRequestItem> {
        return dao.getLeaveRequests(employeeId).map { entity ->
            LeaveRequestItem(
                id = entity.id,
                employeeId = entity.employeeId,
                employeeName = entity.employeeName,
                leaveType = entity.leaveType,
                startDate = entity.startDate,
                endDate = entity.endDate,
                totalDays = entity.totalDays,
                reason = entity.reason,
                requestDate = entity.requestDate,
                status = entity.status
            )
        }
    }
}
