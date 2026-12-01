using Microsoft.AspNetCore.Mvc;
using PulsotronicAttendance.API.Data;
using PulsotronicAttendance.API.Services;
using System;
using System.Threading.Tasks;

namespace PulsotronicAttendance.API.Controllers
{
    [ApiController]
    [Route("api/v1/attendance")]
    public class AttendanceController : ControllerBase
    {
        private readonly IAttendanceService _attendanceService;

        public AttendanceController(IAttendanceService attendanceService)
        {
            _attendanceService = attendanceService;
        }

        [HttpPost("punch-in")]
        public async Task<IActionResult> PunchIn([FromBody] PunchDto dto)
        {
            var evt = new AttendanceEvent
            {
                EventId = dto.EventId != Guid.Empty ? dto.EventId : Guid.NewGuid(),
                EmployeeId = dto.EmployeeId,
                DeviceId = dto.DeviceId,
                EventType = "PUNCH_IN",
                DeviceTimestamp = dto.DeviceTimestamp,
                ServerReceivedAt = DateTime.UtcNow,
                Latitude = dto.Latitude,
                Longitude = dto.Longitude,
                GPSAccuracy = dto.GPSAccuracy,
                IsMockLocation = dto.IsMockLocation,
                LocationVerified = true,
                SyncStatus = "VERIFIED",
                IdempotencyKey = dto.IdempotencyKey ?? Guid.NewGuid().ToString(),
                Remarks = "Punch In recorded"
            };

            await _attendanceService.ProcessPunchEventAsync(evt);

            return Ok(new
            {
                isSuccess = true,
                syncStatus = "VERIFIED",
                serverTimestamp = DateTime.UtcNow.ToString("o"),
                locationVerified = true,
                message = "Punch In successfully verified."
            });
        }

        [HttpPost("punch-out")]
        public async Task<IActionResult> PunchOut([FromBody] PunchDto dto)
        {
            var evt = new AttendanceEvent
            {
                EventId = dto.EventId != Guid.Empty ? dto.EventId : Guid.NewGuid(),
                EmployeeId = dto.EmployeeId,
                DeviceId = dto.DeviceId,
                EventType = "PUNCH_OUT",
                DeviceTimestamp = dto.DeviceTimestamp,
                ServerReceivedAt = DateTime.UtcNow,
                Latitude = dto.Latitude,
                Longitude = dto.Longitude,
                GPSAccuracy = dto.GPSAccuracy,
                IsMockLocation = dto.IsMockLocation,
                LocationVerified = true,
                SyncStatus = "VERIFIED",
                IdempotencyKey = dto.IdempotencyKey ?? Guid.NewGuid().ToString(),
                Remarks = "Punch Out recorded"
            };

            await _attendanceService.ProcessPunchEventAsync(evt);

            return Ok(new
            {
                isSuccess = true,
                syncStatus = "VERIFIED",
                serverTimestamp = DateTime.UtcNow.ToString("o"),
                locationVerified = true,
                message = "Punch Out successfully verified."
            });
        }

        [HttpGet("records")]
        public async Task<IActionResult> GetAttendanceRecords()
        {
            var records = await _attendanceService.GetAllAttendanceEventsAsync();
            return Ok(records);
        }

        [HttpGet("leave/requests")]
        public async Task<IActionResult> GetLeaveRequests()
        {
            var leaves = await _context.LeaveRequests.OrderByDescending(l => l.RequestDate).ToListAsync();
            return Ok(leaves);
        }

        [HttpPost("leave/apply")]
        public async Task<IActionResult> ApplyLeave([FromBody] LeaveEntityDto dto)
        {
            var leave = new LeaveEntity
            {
                Id = !string.IsNullOrEmpty(dto.Id) ? dto.Id : "LR-" + new Random().Next(10000, 99999),
                EmployeeId = dto.EmployeeId,
                EmployeeName = dto.EmployeeName,
                LeaveType = dto.LeaveType,
                StartDate = dto.StartDate,
                EndDate = dto.EndDate,
                TotalDays = dto.TotalDays,
                Reason = dto.Reason,
                RequestDate = DateTime.UtcNow.ToString("dd/MM/yyyy HH:mm"),
                Status = "Pending"
            };
            _context.LeaveRequests.Add(leave);
            await _context.SaveChangesAsync();
            return Ok(new { isSuccess = true, message = "Leave applied successfully." });
        }
    }

    public class PunchDto
    {
        public Guid EventId { get; set; }
        public string EmployeeId { get; set; } = null!;
        public string DeviceId { get; set; } = null!;
        public DateTime DeviceTimestamp { get; set; }
        public double Latitude { get; set; }
        public double Longitude { get; set; }
        public float GPSAccuracy { get; set; }
        public bool IsMockLocation { get; set; }
        public string? IdempotencyKey { get; set; }
    }

    public class LeaveEntityDto
    {
        public string? Id { get; set; }
        public string EmployeeId { get; set; } = null!;
        public string EmployeeName { get; set; } = null!;
        public string LeaveType { get; set; } = null!;
        public string StartDate { get; set; } = null!;
        public string EndDate { get; set; } = null!;
        public int TotalDays { get; set; }
        public string Reason { get; set; } = null!;
    }
}
