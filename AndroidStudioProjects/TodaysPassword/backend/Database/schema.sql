-- =============================================================================
-- Pulsotronic Attendance System - PostgreSQL Database Schema & Initial Data
-- Company: Pulsotronic India Technology LLP
-- Database: PostgreSQL 15+
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. Office Locations
CREATE TABLE OfficeLocations (
    LocationId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    OfficeName VARCHAR(150) NOT NULL,
    Address TEXT NOT NULL,
    Latitude DOUBLE PRECISION NOT NULL,
    Longitude DOUBLE PRECISION NOT NULL,
    RadiusMeters FLOAT NOT NULL DEFAULT 150.0,
    TargetAccuracyMeters FLOAT NOT NULL DEFAULT 50.0,
    Timezone VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata',
    IsActive BOOLEAN NOT NULL DEFAULT TRUE,
    CreatedAt TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 2. Departments
CREATE TABLE Departments (
    DepartmentId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    DepartmentName VARCHAR(100) NOT NULL UNIQUE,
    Description TEXT
);

-- 3. Shifts
CREATE TABLE Shifts (
    ShiftId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    ShiftName VARCHAR(100) NOT NULL,
    StartTime TIME NOT NULL DEFAULT '09:30:00',
    EndTime TIME NOT NULL DEFAULT '18:30:00',
    GracePeriodMinutes INT NOT NULL DEFAULT 15,
    WorkingDays VARCHAR(50) NOT NULL DEFAULT 'Monday,Tuesday,Wednesday,Thursday,Friday,Saturday'
);

-- 4. Employees & Users
CREATE TABLE Employees (
    EmployeeId VARCHAR(50) PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Email VARCHAR(150) NOT NULL UNIQUE,
    PhoneNumber VARCHAR(20),
    DepartmentId UUID REFERENCES Departments(DepartmentId),
    Designation VARCHAR(100) NOT NULL,
    ShiftId UUID REFERENCES Shifts(ShiftId),
    IsActive BOOLEAN NOT NULL DEFAULT TRUE,
    LeaveBalance INT NOT NULL DEFAULT 18,
    UsedLeaves INT NOT NULL DEFAULT 0,
    CreatedAt TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE Users (
    UserId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    EmployeeId VARCHAR(50) UNIQUE REFERENCES Employees(EmployeeId) ON DELETE CASCADE,
    PasswordHash VARCHAR(255) NOT NULL,
    Role VARCHAR(20) NOT NULL DEFAULT 'Employee', -- 'Admin', 'Employee'
    RefreshToken VARCHAR(255),
    RefreshTokenExpiry TIMESTAMP WITH TIME ZONE,
    LastLoginAt TIMESTAMP WITH TIME ZONE
);

-- 5. Registered Devices (Single Device Enforced)
CREATE TABLE RegisteredDevices (
    DeviceId VARCHAR(100) PRIMARY KEY,
    EmployeeId VARCHAR(50) NOT NULL REFERENCES Employees(EmployeeId) ON DELETE CASCADE,
    DeviceModel VARCHAR(100) NOT NULL,
    OsVersion VARCHAR(50) NOT NULL,
    KeystorePublicKey TEXT NOT NULL,
    IsActive BOOLEAN NOT NULL DEFAULT TRUE,
    RegisteredAt TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 6. Attendance Events (Every Individual Punch Transaction)
CREATE TABLE AttendanceEvents (
    EventId UUID PRIMARY KEY,
    EmployeeId VARCHAR(50) NOT NULL REFERENCES Employees(EmployeeId),
    DeviceId VARCHAR(100) NOT NULL,
    EventType VARCHAR(20) NOT NULL, -- 'PUNCH_IN', 'PUNCH_OUT'
    DeviceTimestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    ServerReceivedAt TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    Latitude DOUBLE PRECISION NOT NULL,
    Longitude DOUBLE PRECISION NOT NULL,
    GPSAccuracy FLOAT NOT NULL,
    IsMockLocation BOOLEAN NOT NULL DEFAULT FALSE,
    LocationVerified BOOLEAN NOT NULL,
    SyncStatus VARCHAR(30) NOT NULL DEFAULT 'VERIFIED', -- 'VERIFIED', 'PENDING_SYNC', 'REVIEW_REQUIRED', 'REJECTED'
    IdempotencyKey VARCHAR(100) NOT NULL UNIQUE,
    Remarks TEXT
);

-- 7. Attendance Daily Calculated Summary
CREATE TABLE AttendanceDaily (
    SummaryId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    Date DATE NOT NULL,
    EmployeeId VARCHAR(50) NOT NULL REFERENCES Employees(EmployeeId),
    FirstPunchIn TIMESTAMP WITH TIME ZONE,
    LastPunchOut TIMESTAMP WITH TIME ZONE,
    WorkingHours FLOAT DEFAULT 0.0,
    Status VARCHAR(30) NOT NULL DEFAULT 'Present', -- 'Present', 'Absent', 'Leave', 'Late', 'Incomplete'
    CONSTRAINT unique_emp_daily_date UNIQUE (Date, EmployeeId)
);

-- 8. Leave Requests
CREATE TABLE LeaveRequests (
    RequestId VARCHAR(50) PRIMARY KEY,
    EmployeeId VARCHAR(50) NOT NULL REFERENCES Employees(EmployeeId),
    LeaveType VARCHAR(50) NOT NULL,
    StartDate DATE NOT NULL,
    EndDate DATE NOT NULL,
    TotalDays INT NOT NULL,
    Reason TEXT NOT NULL,
    RequestDate TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    Status VARCHAR(20) NOT NULL DEFAULT 'Pending', -- 'Pending', 'Approved', 'Rejected'
    ReviewedBy VARCHAR(50),
    ReviewRemarks TEXT
);

-- 9. Audit Logs
CREATE TABLE AuditLogs (
    LogId UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    Action VARCHAR(100) NOT NULL,
    PerformedBy VARCHAR(50) NOT NULL,
    Details TEXT NOT NULL,
    Timestamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- =============================================================================
-- SEED INITIAL DATA FOR PULSOTRONIC (20 EMPLOYEES & PUNE OFFICE)
-- =============================================================================

INSERT INTO OfficeLocations (LocationId, OfficeName, Address, Latitude, Longitude, RadiusMeters, TargetAccuracyMeters, Timezone)
VALUES (
    'a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11',
    'Pulsotronic India Technology LLP',
    'Pune Office, Maharashtra, India',
    18.5204,
    73.8567,
    150.0,
    50.0,
    'Asia/Kolkata'
);

INSERT INTO Departments (DepartmentId, DepartmentName, Description) VALUES
('b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Technical Services', 'Field Engineering and Customer Support'),
('c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Sales & Marketing', 'Business Development & Account Management'),
('d0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'Administration & HR', 'Office Management and HR Operations');

INSERT INTO Shifts (ShiftId, ShiftName, StartTime, EndTime, GracePeriodMinutes) VALUES
('e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55', 'General Shift', '09:30:00', '18:30:00', 15);

-- Seed 20 Pulsotronic Employees
INSERT INTO Employees (EmployeeId, Name, Email, PhoneNumber, DepartmentId, Designation, ShiftId) VALUES
('PULSO101', 'Rahul Sharma', 'rahul.sharma@pulsotronic.in', '9876543210', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Senior Service Engineer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO102', 'Priya Patel', 'priya.patel@pulsotronic.in', '9876543211', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Commissioning Specialist', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO103', 'Amit Deshmukh', 'amit.deshmukh@pulsotronic.in', '9876543212', 'c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Regional Sales Executive', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO104', 'Sneha Kulkarni', 'sneha.kulkarni@pulsotronic.in', '9876543213', 'd0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'HR Executive', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO105', 'Vikram Singh', 'vikram.singh@pulsotronic.in', '9876543214', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Checkweigher Specialist', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO106', 'Ananya Joshi', 'ananya.joshi@pulsotronic.in', '9876543215', 'c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Sales Manager', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO107', 'Sachin Pawar', 'sachin.pawar@pulsotronic.in', '9876543216', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Metal Detector Technician', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO108', 'Neha Gupta', 'neha.gupta@pulsotronic.in', '9876543217', 'd0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'Admin Officer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO109', 'Rohan Mehta', 'rohan.mehta@pulsotronic.in', '9876543218', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Field Technician', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO110', 'Pooja Verma', 'pooja.verma@pulsotronic.in', '9876543219', 'c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Marketing Specialist', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO111', 'Aditya Kadam', 'aditya.kadam@pulsotronic.in', '9876543220', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Service Engineer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO112', 'Kavita Shinde', 'kavita.shinde@pulsotronic.in', '9876543221', 'd0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'Accounts Officer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO113', 'Siddharth Rao', 'siddharth.rao@pulsotronic.in', '9876543222', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Senior Support Engineer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO114', 'Meera Nair', 'meera.nair@pulsotronic.in', '9876543223', 'c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Sales Engineer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO115', 'Ganesh Jadhav', 'ganesh.jadhav@pulsotronic.in', '9876543224', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Installation Trainee', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO116', 'Ritu Roy', 'ritu.roy@pulsotronic.in', '9876543225', 'd0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'Operations Coordinator', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO117', 'Deepak More', 'deepak.more@pulsotronic.in', '9876543226', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Calibration Engineer', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO118', 'Swati Bhosale', 'swati.bhosale@pulsotronic.in', '9876543227', 'c0eebc99-9c0b-4ef8-bb6d-6bb9bd380a33', 'Customer Success Rep', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO119', 'Nitin Thorat', 'nitin.thorat@pulsotronic.in', '9876543228', 'b0eebc99-9c0b-4ef8-bb6d-6bb9bd380a22', 'Maintenance Lead', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55'),
('PULSO120', 'Alok Pandey', 'alok.pandey@pulsotronic.in', '9876543229', 'd0eebc99-9c0b-4ef8-bb6d-6bb9bd380a44', 'General Manager', 'e0eebc99-9c0b-4ef8-bb6d-6bb9bd380a55');
