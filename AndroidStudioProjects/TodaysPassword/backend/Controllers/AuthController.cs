using Microsoft.AspNetCore.Mvc;
using PulsotronicAttendance.API.Data;
using PulsotronicAttendance.API.Services;
using System.Threading.Tasks;

namespace PulsotronicAttendance.API.Controllers
{
    [ApiController]
    [Route("api/v1/auth")]
    public class AuthController : ControllerBase
    {
        private readonly IJwtService _jwtService;

        public AuthController(IJwtService jwtService)
        {
            _jwtService = jwtService;
        }

        [HttpPost("login")]
        public IActionResult Login([FromBody] LoginDto dto)
        {
            if (string.IsNullOrWhiteSpace(dto.EmployeeId))
                return BadRequest(new { message = "Employee ID is required." });

            var empId = dto.EmployeeId.Trim().ToUpper();
            var token = _jwtService.GenerateAccessToken(empId, "Employee");
            var refreshToken = _jwtService.GenerateRefreshToken();

            return Ok(new
            {
                token,
                refreshToken,
                employee = new
                {
                    employeeId = empId,
                    name = $"Employee {empId}",
                    department = "Technical Services",
                    designation = "Field Service Engineer",
                    email = $"{empId.ToLower()}@pulsotronic.in"
                },
                isDeviceRegistered = true,
                message = "Login successful"
            });
        }
    }

    public class LoginDto
    {
        public string EmployeeId { get; set; } = null!;
        public string PasswordHash { get; set; } = null!;
        public string DeviceId { get; set; } = null!;
    }
}
