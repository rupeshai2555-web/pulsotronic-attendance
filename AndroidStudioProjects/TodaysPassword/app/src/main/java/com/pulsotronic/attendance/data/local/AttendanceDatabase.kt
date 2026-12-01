package com.pulsotronic.attendance.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AttendanceDatabaseHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "pulsotronic_attendance_db",
    null,
    1
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS attendance_events (
                eventId TEXT PRIMARY KEY,
                employeeId TEXT,
                deviceId TEXT,
                eventType TEXT,
                deviceTimestamp TEXT,
                serverReceivedAt TEXT,
                latitude REAL,
                longitude REAL,
                gpsAccuracy REAL,
                locationVerified INTEGER,
                syncStatus TEXT,
                idempotencyKey TEXT,
                remarks TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS leave_requests (
                id TEXT PRIMARY KEY,
                employeeId TEXT,
                employeeName TEXT,
                leaveType TEXT,
                startDate TEXT,
                endDate TEXT,
                totalDays INTEGER,
                reason TEXT,
                requestDate TEXT,
                status TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS office_configs (
                id INTEGER PRIMARY KEY,
                officeName TEXT,
                latitude REAL,
                longitude REAL,
                radiusMeters REAL,
                targetAccuracyMeters REAL,
                timezone TEXT,
                gracePeriodMinutes INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS attendance_events")
        db.execSQL("DROP TABLE IF EXISTS leave_requests")
        db.execSQL("DROP TABLE IF EXISTS office_configs")
        onCreate(db)
    }
}

class LocalAttendanceDao(private val dbHelper: AttendanceDatabaseHelper) : AttendanceDao {

    override suspend fun insertAttendanceEvent(event: AttendanceEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("eventId", event.eventId)
            put("employeeId", event.employeeId)
            put("deviceId", event.deviceId)
            put("eventType", event.eventType)
            put("deviceTimestamp", event.deviceTimestamp)
            put("serverReceivedAt", event.serverReceivedAt)
            put("latitude", event.latitude)
            put("longitude", event.longitude)
            put("gpsAccuracy", event.gpsAccuracy)
            put("locationVerified", if (event.locationVerified) 1 else 0)
            put("syncStatus", event.syncStatus)
            put("idempotencyKey", event.idempotencyKey)
            put("remarks", event.remarks)
        }
        db.insertWithOnConflict("attendance_events", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override suspend fun updateAttendanceEvent(event: AttendanceEntity) {
        insertAttendanceEvent(event)
    }

    override suspend fun getAttendanceHistory(empId: String): List<AttendanceEntity> {
        val list = mutableListOf<AttendanceEntity>()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM attendance_events WHERE employeeId = ? ORDER BY deviceTimestamp DESC",
            arrayOf(empId)
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    AttendanceEntity(
                        eventId = c.getString(c.getColumnIndexOrThrow("eventId")),
                        employeeId = c.getString(c.getColumnIndexOrThrow("employeeId")),
                        deviceId = c.getString(c.getColumnIndexOrThrow("deviceId")),
                        eventType = c.getString(c.getColumnIndexOrThrow("eventType")),
                        deviceTimestamp = c.getString(c.getColumnIndexOrThrow("deviceTimestamp")),
                        serverReceivedAt = c.getString(c.getColumnIndexOrThrow("serverReceivedAt")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
                        gpsAccuracy = c.getFloat(c.getColumnIndexOrThrow("gpsAccuracy")),
                        locationVerified = c.getInt(c.getColumnIndexOrThrow("locationVerified")) == 1,
                        syncStatus = c.getString(c.getColumnIndexOrThrow("syncStatus")),
                        idempotencyKey = c.getString(c.getColumnIndexOrThrow("idempotencyKey")),
                        remarks = c.getString(c.getColumnIndexOrThrow("remarks"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun getAllAttendanceHistory(): List<AttendanceEntity> {
        val list = mutableListOf<AttendanceEntity>()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM attendance_events ORDER BY deviceTimestamp DESC",
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    AttendanceEntity(
                        eventId = c.getString(c.getColumnIndexOrThrow("eventId")),
                        employeeId = c.getString(c.getColumnIndexOrThrow("employeeId")),
                        deviceId = c.getString(c.getColumnIndexOrThrow("deviceId")),
                        eventType = c.getString(c.getColumnIndexOrThrow("eventType")),
                        deviceTimestamp = c.getString(c.getColumnIndexOrThrow("deviceTimestamp")),
                        serverReceivedAt = c.getString(c.getColumnIndexOrThrow("serverReceivedAt")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
                        gpsAccuracy = c.getFloat(c.getColumnIndexOrThrow("gpsAccuracy")),
                        locationVerified = c.getInt(c.getColumnIndexOrThrow("locationVerified")) == 1,
                        syncStatus = c.getString(c.getColumnIndexOrThrow("syncStatus")),
                        idempotencyKey = c.getString(c.getColumnIndexOrThrow("idempotencyKey")),
                        remarks = c.getString(c.getColumnIndexOrThrow("remarks"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun getPendingSyncEvents(): List<AttendanceEntity> {
        val list = mutableListOf<AttendanceEntity>()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM attendance_events WHERE syncStatus = 'PENDING_SYNC' ORDER BY deviceTimestamp ASC",
            null
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    AttendanceEntity(
                        eventId = c.getString(c.getColumnIndexOrThrow("eventId")),
                        employeeId = c.getString(c.getColumnIndexOrThrow("employeeId")),
                        deviceId = c.getString(c.getColumnIndexOrThrow("deviceId")),
                        eventType = c.getString(c.getColumnIndexOrThrow("eventType")),
                        deviceTimestamp = c.getString(c.getColumnIndexOrThrow("deviceTimestamp")),
                        serverReceivedAt = c.getString(c.getColumnIndexOrThrow("serverReceivedAt")),
                        latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
                        longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
                        gpsAccuracy = c.getFloat(c.getColumnIndexOrThrow("gpsAccuracy")),
                        locationVerified = c.getInt(c.getColumnIndexOrThrow("locationVerified")) == 1,
                        syncStatus = c.getString(c.getColumnIndexOrThrow("syncStatus")),
                        idempotencyKey = c.getString(c.getColumnIndexOrThrow("idempotencyKey")),
                        remarks = c.getString(c.getColumnIndexOrThrow("remarks"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun getTodayLatestPunch(empId: String, datePattern: String): AttendanceEntity? {
        val history = getAttendanceHistory(empId)
        val dateOnly = datePattern.replace("%", "")
        return history.find { it.deviceTimestamp.startsWith(dateOnly) }
    }

    override suspend fun insertLeaveRequest(leave: LeaveEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", leave.id)
            put("employeeId", leave.employeeId)
            put("employeeName", leave.employeeName)
            put("leaveType", leave.leaveType)
            put("startDate", leave.startDate)
            put("endDate", leave.endDate)
            put("totalDays", leave.totalDays)
            put("reason", leave.reason)
            put("requestDate", leave.requestDate)
            put("status", leave.status)
        }
        db.insertWithOnConflict("leave_requests", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override suspend fun getLeaveRequests(empId: String): List<LeaveEntity> {
        val list = mutableListOf<LeaveEntity>()
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM leave_requests WHERE employeeId = ? ORDER BY requestDate DESC",
            arrayOf(empId)
        )
        cursor.use { c ->
            while (c.moveToNext()) {
                list.add(
                    LeaveEntity(
                        id = c.getString(c.getColumnIndexOrThrow("id")),
                        employeeId = c.getString(c.getColumnIndexOrThrow("employeeId")),
                        employeeName = c.getString(c.getColumnIndexOrThrow("employeeName")),
                        leaveType = c.getString(c.getColumnIndexOrThrow("leaveType")),
                        startDate = c.getString(c.getColumnIndexOrThrow("startDate")),
                        endDate = c.getString(c.getColumnIndexOrThrow("endDate")),
                        totalDays = c.getInt(c.getColumnIndexOrThrow("totalDays")),
                        reason = c.getString(c.getColumnIndexOrThrow("reason")),
                        requestDate = c.getString(c.getColumnIndexOrThrow("requestDate")),
                        status = c.getString(c.getColumnIndexOrThrow("status"))
                    )
                )
            }
        }
        return list
    }

    override suspend fun saveOfficeConfig(config: OfficeConfigEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", 1)
            put("officeName", config.officeName)
            put("latitude", config.latitude)
            put("longitude", config.longitude)
            put("radiusMeters", config.radiusMeters)
            put("targetAccuracyMeters", config.targetAccuracyMeters)
            put("timezone", config.timezone)
            put("gracePeriodMinutes", config.gracePeriodMinutes)
        }
        db.insertWithOnConflict("office_configs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    override suspend fun getOfficeConfig(): OfficeConfigEntity? {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM office_configs WHERE id = 1 LIMIT 1", null)
        cursor.use { c ->
            if (c.moveToFirst()) {
                return OfficeConfigEntity(
                    id = c.getInt(c.getColumnIndexOrThrow("id")),
                    officeName = c.getString(c.getColumnIndexOrThrow("officeName")),
                    latitude = c.getDouble(c.getColumnIndexOrThrow("latitude")),
                    longitude = c.getDouble(c.getColumnIndexOrThrow("longitude")),
                    radiusMeters = c.getFloat(c.getColumnIndexOrThrow("radiusMeters")),
                    targetAccuracyMeters = c.getFloat(c.getColumnIndexOrThrow("targetAccuracyMeters")),
                    timezone = c.getString(c.getColumnIndexOrThrow("timezone")),
                    gracePeriodMinutes = c.getInt(c.getColumnIndexOrThrow("gracePeriodMinutes"))
                )
            }
        }
        return null
    }
}

class AttendanceDatabase private constructor(context: Context) {
    private val dbHelper = AttendanceDatabaseHelper(context)
    val dao: AttendanceDao = LocalAttendanceDao(dbHelper)

    fun attendanceDao(): AttendanceDao = dao

    companion object {
        @Volatile
        private var INSTANCE: AttendanceDatabase? = null

        fun getInstance(context: Context): AttendanceDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = AttendanceDatabase(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
