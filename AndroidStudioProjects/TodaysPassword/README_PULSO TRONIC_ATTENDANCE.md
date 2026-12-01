# Pulsotronic Attendance System
**Company:** Pulsotronic India Technology LLP  
**Primary Brand Colour:** `#752E3F` (Wine-Red Corporate Branding)  
**Capacity:** Designed for ~20 Employees with Central Admin Monitoring  

---

## 🏗️ System Architecture Overview

The **Pulsotronic Attendance System** is an enterprise-grade mobile & web solution designed for employees of Pulsotronic India to log daily attendance via personal Android smartphones while enforcing strict hardware-bound single-device authentication, office GPS geofencing (150m radius), offline storage with background sync, and live real-time monitoring for management.

### Modular Monolithic Components:

1. **Android Smartphone Application (Client):**
   - **Language/Framework:** Kotlin, Jetpack Compose, Material Design 3.
   - **Architecture:** MVVM (Model-View-ViewModel).
   - **Offline Engine:** Room Database (`AttendanceDatabase`) + WorkManager (`AttendanceSyncWorker`).
   - **Network:** Retrofit 2 + Gson Converter + NetworkObserver Flow.
   - **Hardware Security:** Android Keystore Hardware Key Binding for Single-Device Enforcement (no IMEI usage).
   - **Location Engine:** Google Play Services Fused Location Client with 150m Haversine Geofence, Accuracy check (<50m), and Mock Location Detection.

2. **Backend Web API (`backend/`):**
   - **Framework:** ASP.NET Core Web API (.NET 10 / .NET 9 LTS).
   - **Database:** PostgreSQL (`backend/Database/schema.sql`).
   - **Real-Time Engine:** SignalR `AttendanceHub` for immediate live updates to Admin Dashboard.
   - **Security:** JWT Authentication + Refresh Token rotation.

3. **Admin Web Dashboard (`admin-dashboard/`):**
   - **Framework:** React 18, TypeScript.
   - **Live Data:** SignalR Real-Time WebSocket integration.
   - **Features:** Live Attendance Monitor, Employee Master (20 employees), Single Device Reset, Office GPS Configurator, Leave Approval Desk, Reports Engine (Daily/Monthly/Late/Excel/PDF).

---

## 📱 Android Application Setup & Features

### Entry Points:
- Main Android Launcher / Dashboard integrated via `com.pulsotronic.attendance.PulsotronicAttendanceActivity`.
- Standalone activity registered in `AndroidManifest.xml`.

### Key Employee Workflows:
1. **Single-Device Registration & Login:**
   - Employees log in using Employee ID (`PULSO101`, `PULSO102`, etc.) and Password.
   - The app generates a hardware-backed RSA KeyPair in Android Keystore to bind the smartphone permanently to the employee ID.

2. **Punch In / Punch Out with GPS Geofencing:**
   - Obtains fresh GPS location.
   - Verifies user is within **150 metres** of Pulsotronic Pune Office (`18.5204, 73.8567`).
   - Verifies GPS accuracy is **<= 50 metres**.
   - Inspects location for mock location flags (`location.isMock`).
   - Executes Punch In / Punch Out using wine-red primary action buttons (`#752E3F`).

3. **Offline Attendance & Automatic WorkManager Sync:**
   - If internet is unavailable, the punch is saved into local Room DB marked `PENDING_SYNC`.
   - When network connectivity is restored, `AttendanceSyncWorker` automatically pushes pending punches in chronological order to `/api/v1/attendance/sync`.

4. **Attendance History & Leave Applications:**
   - Calendar / List view showing punch timestamps and sync status (`VERIFIED`, `PENDING_SYNC`, `REVIEW_REQUIRED`).
   - Apply for Leave (*Casual Leave, Sick Leave, Earned Leave, Duty / Field Work*) with date pickers and status tracking.

---

## ⚙️ Backend Web API Deployment (ASP.NET Core + PostgreSQL)

### Database Setup:
1. Install PostgreSQL 15+.
2. Execute the schema script located at:
   ```bash
   backend/Database/schema.sql
   ```
3. This creates all tables (`Employees`, `Users`, `RegisteredDevices`, `OfficeLocations`, `Shifts`, `AttendanceEvents`, `AttendanceDaily`, `LeaveRequests`, `AuditLogs`) and seeds the initial 20 Pulsotronic employees.

### Running the API:
```bash
cd backend
dotnet restore
dotnet run
```
API endpoints will run on `https://localhost:5001` or `http://localhost:5000`.

---

## 🌐 Admin Web Dashboard Deployment (React TypeScript)

```bash
cd admin-dashboard
npm install
npm start
```
The dashboard opens at `http://localhost:3000` with live SignalR monitoring, employee management, office geofence controls, and report downloads.
