using System;
using System.Collections.Generic;
using Microsoft.EntityFrameworkCore;

namespace PulsotronicAttendance.API.Data
{
    public class AppDbContext : DbContext
    {
        public AppDbContext(DbContextOptions<AppDbContext> options) : base(options) { }

        public DbSet<Employee> Employees { get; set; } = null!;
        public DbSet<User> Users { get; set; } = null!;
        public DbSet<RegisteredDevice> RegisteredDevices { get; set; } = null!;
        public DbSet<OfficeLocation> OfficeLocations { get; set; } = null!;
        public DbSet<AttendanceEvent> AttendanceEvents { get; set; } = null!;
        public DbSet<AttendanceDaily> AttendanceDailySummaries { get; set; } = null!;
        public DbSet<LeaveRequest> LeaveRequests { get; set; } = null!;
        public DbSet<AuditLog> AuditLogs { get; set; } = null!;
    }

    public class Employee
    {
        public string EmployeeId { get; set; } = null!;
        public string Name { get; set; } = null!;
        public string Email { get; set; } = null!;
        public string? PhoneNumber { get; set; }
        public string Designation { get; set; } = null!;
        public bool IsActive { get; set; } = true;
        public int LeaveBalance { get; set; } = 18;
        public int UsedLeaves { get; set; } = 0;
    }

    public class User
    {
        public Guid UserId { get; set; }
        public string EmployeeId { get; set; } = null!;
        public string PasswordHash { get; set; } = null!;
        public string Role { get; set; } = "Employee";
        public string? RefreshToken { get; set; }
        public DateTime? RefreshTokenExpiry { get; set; }
    }

    public class RegisteredDevice
    {
        public string DeviceId { get; set; } = null!;
        public string EmployeeId { get; set; } = null!;
        public string DeviceModel { get; set; } = null!;
        public string OsVersion { get; set; } = null!;
        public string KeystorePublicKey { get; set; } = null!;
        public bool IsActive { get; set; } = true;
        public DateTime RegisteredAt { get; set; } = DateTime.UtcNow;
    }

    public class OfficeLocation
    {
        public Guid LocationId { get; set; }
        public string OfficeName { get; set; } = null!;
        public double Latitude { get; set; }
        public double Longitude { get; set; }
        public float RadiusMeters { get; set; } = 150.0f;
        public float TargetAccuracyMeters { get; set; } = 50.0f;
        public string Timezone { get; set; } = "Asia/Kolkata";
    }

    public class AttendanceEvent
    {
        public Guid EventId { get; set; }
        public string EmployeeId { get; set; } = null!;
        public string DeviceId { get; set; } = null!;
        public string EventType { get; set; } = null!; // PUNCH_IN, PUNCH_OUT
        public DateTime DeviceTimestamp { get; set; }
        public DateTime ServerReceivedAt { get; set; } = DateTime.UtcNow;
        public double Latitude { get; set; }
        public double Longitude { get; set; }
        public float GPSAccuracy { get; set; }
        public bool IsMockLocation { get; set; }
        public bool LocationVerified { get; set; }
        public string SyncStatus { get; set; } = "VERIFIED";
        public string IdempotencyKey { get; set; } = null!;
        public string? Remarks { get; set; }
    }

    public class AttendanceDaily
    {
        public Guid SummaryId { get; set; }
        public DateTime Date { get; set; }
        public string EmployeeId { get; set; } = null!;
        public DateTime? FirstPunchIn { get; set; }
        public DateTime? LastPunchOut { get; set; }
        public double WorkingHours { get; set; }
        public string Status { get; set; } = "Present";
    }

    public class LeaveRequest
    {
        public string RequestId { get; set; } = null!;
        public string EmployeeId { get; set; } = null!;
        public string LeaveType { get; set; } = null!;
        public DateTime StartDate { get; set; }
        public DateTime EndDate { get; set; }
        public int TotalDays { get; set; }
        public string Reason { get; set; } = null!;
        public DateTime RequestDate { get; set; } = DateTime.UtcNow;
        public string Status { get; set; } = "Pending";
    }

    public class AuditLog
    {
        public Guid LogId { get; set; }
        public string Action { get; set; } = null!;
        public string PerformedBy { get; set; } = null!;
        public string Details { get; set; } = null!;
        public DateTime Timestamp { get; set; } = DateTime.UtcNow;
    }
}
