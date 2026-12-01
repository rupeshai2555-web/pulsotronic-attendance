package com.pulsotronic.attendance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface AttendanceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendanceEvent(event: AttendanceEntity)

    @Update
    suspend fun updateAttendanceEvent(event: AttendanceEntity)

    @Query("SELECT * FROM attendance_events WHERE employeeId = :empId ORDER BY deviceTimestamp DESC")
    suspend fun getAttendanceHistory(empId: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance_events ORDER BY deviceTimestamp DESC")
    suspend fun getAllAttendanceHistory(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance_events WHERE syncStatus = 'PENDING_SYNC' ORDER BY deviceTimestamp ASC")
    suspend fun getPendingSyncEvents(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance_events WHERE employeeId = :empId AND deviceTimestamp LIKE :datePattern ORDER BY deviceTimestamp DESC LIMIT 1")
    suspend fun getTodayLatestPunch(empId: String, datePattern: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaveRequest(leave: LeaveEntity)

    @Query("SELECT * FROM leave_requests WHERE employeeId = :empId ORDER BY requestDate DESC")
    suspend fun getLeaveRequests(empId: String): List<LeaveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveOfficeConfig(config: OfficeConfigEntity)

    @Query("SELECT * FROM office_configs WHERE id = 1 LIMIT 1")
    suspend fun getOfficeConfig(): OfficeConfigEntity?
}
