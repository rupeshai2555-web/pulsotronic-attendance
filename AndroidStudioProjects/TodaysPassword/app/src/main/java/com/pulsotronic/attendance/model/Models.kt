package com.pulsotronic.attendance.model

import java.util.UUID

enum class PunchType {
    PUNCH_IN,
    PUNCH_OUT
}

enum class SyncStatus {
    VERIFIED,
    PENDING_SYNC,
    REVIEW_REQUIRED,
    REJECTED
}

data class EmployeeUser(
    val employeeId: String,
    val name: String,
    val department: String,
    val designation: String,
    val email: String,
    val role: String = "Employee", // "Manager" or "Employee"
    val registeredDeviceId: String? = null,
    val totalLeaveBalance: Int = 18,
    val usedLeaves: Int = 0
)

data class OfficeConfig(
    val officeName: String = "Pulsotronic India Technology LLP, Pune",
    val latitude: Double = 18.5204, // Pune default coordinates
    val longitude: Double = 73.8567,
    val radiusMeters: Float = 150.0f,
    val targetAccuracyMeters: Float = 50.0f,
    val timezone: String = "Asia/Kolkata",
    val gracePeriodMinutes: Int = 15
)

data class AttendancePunch(
    val eventId: String = UUID.randomUUID().toString(),
    val employeeId: String,
    val deviceId: String,
    val eventType: PunchType,
    val deviceTimestamp: String,
    val serverReceivedAt: String? = null,
    val latitude: Double,
    val longitude: Double,
    val gpsAccuracy: Float,
    val locationVerified: Boolean,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC,
    val idempotencyKey: String = UUID.randomUUID().toString(),
    val remarks: String = ""
)

data class LeaveRequestItem(
    val id: String = "LR-" + (System.currentTimeMillis() % 1000000),
    val employeeId: String,
    val employeeName: String,
    val leaveType: String, // Casual Leave, Sick Leave, Earned Leave, Duty / Field Work
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val reason: String,
    val requestDate: String,
    val status: String = "Pending" // Pending, Approved, Rejected
)

// API Request/Response DTOs
data class LoginRequest(
    val employeeId: String,
    val passwordHash: String,
    val deviceId: String,
    val rememberMe: Boolean = false
)

data class LoginResponse(
    val token: String,
    val refreshToken: String,
    val employee: EmployeeUser,
    val isDeviceRegistered: Boolean,
    val message: String
)

data class DeviceRegisterRequest(
    val employeeId: String,
    val deviceId: String,
    val deviceModel: String,
    val osVersion: String,
    val keystorePublicKey: String
)

data class DeviceRegisterResponse(
    val isSuccess: Boolean,
    val registeredDeviceId: String,
    val message: String
)

data class PunchApiRequest(
    val eventId: String,
    val employeeId: String,
    val deviceId: String,
    val eventType: String,
    val deviceTimestamp: String,
    val latitude: Double,
    val longitude: Double,
    val gpsAccuracy: Float,
    val isMockLocation: Boolean,
    val idempotencyKey: String
)

data class PunchApiResponse(
    val isSuccess: Boolean,
    val syncStatus: String,
    val serverTimestamp: String,
    val locationVerified: Boolean,
    val message: String
)

data class SyncApiRequest(
    val pendingPunches: List<PunchApiRequest>
)

data class SyncApiResponse(
    val processedCount: Int,
    val results: List<PunchApiResponse>
)
