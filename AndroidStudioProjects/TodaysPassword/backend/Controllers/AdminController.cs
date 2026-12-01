using Microsoft.AspNetCore.Mvc;
using System.Collections.Generic;

namespace PulsotronicAttendance.API.Controllers
{
    [ApiController]
    [Route("api/v1/admin")]
    public class AdminController : ControllerBase
    {
        [HttpGet("dashboard")]
        public IActionResult GetDashboardSummary()
        {
            return Ok(new
            {
                totalEmployees = 20,
                presentToday = 18,
                currentlyPunchedIn = 16,
                notYetPunchedIn = 2,
                absentToday = 0,
                onLeaveToday = 2,
                pendingSyncCount = 0,
                reviewRequiredCount = 0
            });
        }

        [HttpGet("attendance/live")]
        public IActionResult GetLiveAttendance()
        {
            var liveData = new List<object>
            {
                new { employeeId = "PULSO101", name = "Rahul Sharma", punchIn = "09:28:15", punchOut = "--:--", workingHours = "04 hrs 30 mins", status = "Present" },
                new { employeeId = "PULSO102", name = "Priya Patel", punchIn = "09:31:02", punchOut = "--:--", workingHours = "04 hrs 27 mins", status = "Present" },
                new { employeeId = "PULSO103", name = "Amit Deshmukh", punchIn = "09:15:40", punchOut = "--:--", workingHours = "04 hrs 42 mins", status = "Present" },
                new { employeeId = "PULSO104", name = "Sneha Kulkarni", punchIn = "On Leave", punchOut = "--:--", workingHours = "00 hrs 00 mins", status = "Leave" }
            };
            return Ok(liveData);
        }
    }
}
