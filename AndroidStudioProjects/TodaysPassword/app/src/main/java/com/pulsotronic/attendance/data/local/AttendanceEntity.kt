package com.pulsotronic.attendance.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_events")
data class AttendanceEntity(
    @PrimaryKey val eventId: String,
    val employeeId: String,
    val deviceId: String,
    val eventType: String, // PUNCH_IN, PUNCH_OUT
    val deviceTimestamp: String,
    val serverReceivedAt: String?,
    val latitude: Double,
    val longitude: Double,
    val gpsAccuracy: Float,
    val locationVerified: Boolean,
    val syncStatus: String, // VERIFIED, PENDING_SYNC, REVIEW_REQUIRED, REJECTED
    val idempotencyKey: String,
    val remarks: String
)

@Entity(tableName = "leave_requests")
data class LeaveEntity(
    @PrimaryKey val id: String,
    val employeeId: String,
    val employeeName: String,
    val leaveType: String,
    val startDate: String,
    val endDate: String,
    val totalDays: Int,
    val reason: String,
    val requestDate: String,
    val status: String
)

@Entity(tableName = "office_configs")
data class OfficeConfigEntity(
    @PrimaryKey val id: Int = 1,
    val officeName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val targetAccuracyMeters: Float,
    val timezone: String,
    val gracePeriodMinutes: Int
)
