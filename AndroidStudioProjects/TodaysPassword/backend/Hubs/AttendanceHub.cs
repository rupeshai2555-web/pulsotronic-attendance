using Microsoft.AspNetCore.SignalR;
using System.Threading.Tasks;

namespace PulsotronicAttendance.API.Hubs
{
    public class AttendanceHub : Hub
    {
        public async Task JoinAdminGroup()
        {
            await Groups.AddToGroupAsync(Context.ConnectionId, "AdminDashboardGroup");
        }

        public async Task LeaveAdminGroup()
        {
            await Groups.RemoveFromGroupAsync(Context.ConnectionId, "AdminDashboardGroup");
        }
    }
}
