package com.pulsotronic.attendance.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.pulsotronic.attendance.data.location.LocationResult
import com.pulsotronic.attendance.data.remote.NetworkObserver
import com.pulsotronic.attendance.data.repository.AttendanceRepository
import com.pulsotronic.attendance.data.worker.AttendanceSyncWorker
import com.pulsotronic.attendance.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

sealed class AuthState {
    object Unauthenticated : AuthState()
    object Authenticating : AuthState()
    data class Authenticated(val user: EmployeeUser) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AttendanceRepository(application.applicationContext)
    private val networkObserver = NetworkObserver(application.applicationContext)

    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isNetworkAvailable = MutableStateFlow(true)
    val isNetworkAvailable: StateFlow<Boolean> = _isNetworkAvailable.asStateFlow()

    private val _officeConfig = MutableStateFlow(OfficeConfig())
    val officeConfig: StateFlow<OfficeConfig> = _officeConfig.asStateFlow()

    private val _todayPunch = MutableStateFlow<AttendancePunch?>(null)
    val todayPunch: StateFlow<AttendancePunch?> = _todayPunch.asStateFlow()

    private val _attendanceHistory = MutableStateFlow<List<AttendancePunch>>(emptyList())
    val attendanceHistory: StateFlow<List<AttendancePunch>> = _attendanceHistory.asStateFlow()

    private val _leaveRequests = MutableStateFlow<List<LeaveRequestItem>>(emptyList())
    val leaveRequests: StateFlow<List<LeaveRequestItem>> = _leaveRequests.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _isPunchLoading = MutableStateFlow(false)
    val isPunchLoading: StateFlow<Boolean> = _isPunchLoading.asStateFlow()

    private val _punchMessage = MutableStateFlow<String?>(null)
    val punchMessage: StateFlow<String?> = _punchMessage.asStateFlow()

    init {
        // Observe network state
        viewModelScope.launch {
            networkObserver.isConnected.collect { connected ->
                _isNetworkAvailable.value = connected
                if (connected) {
                    triggerBackgroundSync()
                }
            }
        }

        // Load existing session if saved
        val savedUser = repository.getSavedUser()
        if (savedUser != null) {
            _authState.value = AuthState.Authenticated(savedUser)
            loadDashboardData(savedUser.employeeId)
        }
    }

    fun login(employeeIdInput: String, passwordInput: String, rememberMe: Boolean) {
        if (employeeIdInput.isBlank() || passwordInput.isBlank()) {
            _authState.value = AuthState.Error("Please enter Employee ID and Password.")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Authenticating
            val empId = employeeIdInput.trim().uppercase(Locale.getDefault())

            // Fetch remote updates from Web Admin Dashboard (http://localhost:3000 -> http://10.0.2.2:3000)
            repository.syncRemoteEmployeeProfile(empId)

            val existingProfile = repository.getEmployeeProfile(empId)

            if (existingProfile == null) {
                _authState.value = AuthState.Error("Unrecognized Employee ID: '$empId'. Access Denied. Contact Pulsotronic Admin.")
                return@launch
            }

            val (storedUser, storedPassword) = existingProfile
            val expectedDefaultPass = if (empId.startsWith("PULSO00")) empId.lowercase(Locale.getDefault()) else "password123"
            if (passwordInput.trim() != storedPassword && passwordInput.trim() != expectedDefaultPass) {
                _authState.value = AuthState.Error("Incorrect Password for $empId. Please try again.")
                return@launch
            }

            repository.saveUserSession(storedUser, "jwt_token_${System.currentTimeMillis()}")
            _authState.value = AuthState.Authenticated(storedUser)
            loadDashboardData(storedUser.employeeId)
        }
    }

    fun saveOrUpdateEmployee(user: EmployeeUser, password: String = "password123") {
        viewModelScope.launch {
            repository.saveOrUpdateEmployeeProfile(user, password)
            if ((_authState.value as? AuthState.Authenticated)?.user?.employeeId == user.employeeId) {
                _authState.value = AuthState.Authenticated(user)
                repository.saveUserSession(user, "jwt_token_${System.currentTimeMillis()}")
            }
        }
    }

    fun logout() {
        repository.logout()
        _authState.value = AuthState.Unauthenticated
    }

    fun clearPunchMessage() {
        _punchMessage.value = null
    }

    private fun loadDashboardData(empId: String) {
        viewModelScope.launch {
            _officeConfig.value = repository.getOfficeConfig()
            _todayPunch.value = repository.getTodayLatestPunch(empId)
            _attendanceHistory.value = repository.getAttendanceHistory(empId)
            _leaveRequests.value = repository.getLeaveRequests(empId)
            updatePendingSyncCount()
        }
    }

    private suspend fun updatePendingSyncCount() {
        _pendingSyncCount.value = repository.getPendingSyncEvents().size
    }

    fun performPunch(user: EmployeeUser, clientSiteName: String = "") {
        viewModelScope.launch {
            _isPunchLoading.value = true
            _punchMessage.value = null

            val currentPunch = _todayPunch.value
            val nextType = if (currentPunch == null || currentPunch.eventType == PunchType.PUNCH_OUT) {
                PunchType.PUNCH_IN
            } else {
                PunchType.PUNCH_OUT
            }

            val config = _officeConfig.value
            val locationResult = repository.getFreshLocation(config)

            if (locationResult == null) {
                _punchMessage.value = "Unable to obtain fresh GPS location. Please ensure Location/GPS is ON."
                _isPunchLoading.value = false
                return@launch
            }

            // Perform punch logic
            val punch = repository.recordPunch(
                employeeId = user.employeeId,
                punchType = nextType,
                locationResult = locationResult,
                isOnline = _isNetworkAvailable.value,
                clientSiteName = clientSiteName
            )

            _todayPunch.value = punch
            _attendanceHistory.value = repository.getAttendanceHistory(user.employeeId)
            updatePendingSyncCount()

            _punchMessage.value = when (punch.syncStatus) {
                SyncStatus.VERIFIED -> "${nextType.name.replace('_', ' ')} SUCCESSFUL at Pulsotronic Pune Office!"
                SyncStatus.PENDING_SYNC -> "OFFLINE PUNCH RECORDED (${nextType.name.replace('_', ' ')}). Will sync automatically when online."
                SyncStatus.REVIEW_REQUIRED -> "PUNCH RECORDED FOR ADMIN REVIEW: ${punch.remarks}"
                SyncStatus.REJECTED -> "PUNCH REJECTED: ${punch.remarks}"
            }

            if (_isNetworkAvailable.value) {
                triggerBackgroundSync()
            }

            _isPunchLoading.value = false
        }
    }

    fun submitLeaveRequest(
        user: EmployeeUser,
        leaveType: String,
        startDate: String,
        endDate: String,
        totalDays: Int,
        reason: String
    ) {
        viewModelScope.launch {
            val req = LeaveRequestItem(
                employeeId = user.employeeId,
                employeeName = user.name,
                leaveType = leaveType,
                startDate = startDate,
                endDate = endDate,
                totalDays = totalDays,
                reason = reason,
                requestDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date()),
                status = "Pending"
            )
            repository.submitLeaveRequest(req)
            _leaveRequests.value = repository.getLeaveRequests(user.employeeId)
            _punchMessage.value = "Leave request submitted successfully for approval."
        }
    }

    fun recordManualPunch(
        user: EmployeeUser,
        date: String,
        punchInTime: String,
        punchOutTime: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isPunchLoading.value = true
            repository.recordManualPunch(user.employeeId, date, punchInTime, punchOutTime, notes)
            loadDashboardData(user.employeeId)
            _punchMessage.value = "Manual attendance entry successfully recorded for $date."
            _isPunchLoading.value = false
        }
    }

    private fun triggerBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncWorkRequest = OneTimeWorkRequestBuilder<AttendanceSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(getApplication())
            .enqueueUniqueWork(
                "PulsotronicAttendanceSync",
                ExistingWorkPolicy.KEEP,
                syncWorkRequest
            )
    }
}
