using System;
using System.Threading.Tasks;
using Microsoft.AspNetCore.SignalR;
using PulsotronicAttendance.API.Data;
using PulsotronicAttendance.API.Hubs;

namespace PulsotronicAttendance.API.Services
{
    public interface IAttendanceService
    {
        Task ProcessPunchEventAsync(AttendanceEvent punchEvent);
        Task<List<AttendanceEvent>> GetAllAttendanceEventsAsync();
    }

    public class AttendanceService : IAttendanceService
    {
        private readonly AppDbContext _context;
        private readonly IHubContext<AttendanceHub> _hubContext;

        public AttendanceService(AppDbContext context, IHubContext<AttendanceHub> hubContext)
        {
            _context = context;
            _hubContext = hubContext;
        }

        public async Task ProcessPunchEventAsync(AttendanceEvent punchEvent)
        {
            _context.AttendanceEvents.Add(punchEvent);
            await _context.SaveChangesAsync();

            // Broadcast real-time punch event to Admin Dashboard via SignalR Hub
            await _hubContext.Clients.Group("AdminDashboardGroup").SendAsync("OnLivePunchReceived", new
            {
                punchEvent.EventId,
                punchEvent.EmployeeId,
                punchEvent.EventType,
                punchEvent.DeviceTimestamp,
                punchEvent.SyncStatus,
                punchEvent.LocationVerified,
                punchEvent.Remarks
            });
        public async Task<List<AttendanceEvent>> GetAllAttendanceEventsAsync()
        {
            return await _context.AttendanceEvents.OrderByDescending(e => e.DeviceTimestamp).ToListAsync();
        }
    }
}
