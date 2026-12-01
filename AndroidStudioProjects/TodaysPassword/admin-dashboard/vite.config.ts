import { defineConfig, Plugin } from 'vite';
import react from '@vitejs/plugin-react';

let employeesData = [
  { empId: 'PULSO001', name: 'Swapnil Kamthe', email: 'sk@pulsotronic.co.in', dept: 'Management', designation: 'Managing Partner', device: 'Bound (Pixel 7)', password: 'pulso001', role: 'Manager', active: true },
  { empId: 'PULSO002', name: 'Mangesh Olokar', email: 'mo@pulsotronic.co.in', dept: 'Production & Service', designation: 'Production & Service Manager', device: 'Bound (Samsung A54)', password: 'pulso002', role: 'Employee', active: true },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', email: 'magesh.k@pulsotronic.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Bound (OnePlus 11)', password: 'pulso003', role: 'Employee', active: true },
  { empId: 'PULSO004', name: 'Rupesh Naik', email: 'rupesh.naik@pulsotronic.in', dept: 'Technical Services & Management', designation: 'Technical Lead & Manager', device: 'Bound (Galaxy S23)', password: 'pulso004', role: 'Manager', active: true },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', email: 'Project1@pulsotronic.co.in', dept: 'Design Department', designation: 'Sr Design and Project Engineer', device: 'Bound (Redmi Note 12)', password: 'pulso005', role: 'Employee', active: true },
  { empId: 'PULSO006', name: 'Amol Suravade', email: 'amol.suravade@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso006', role: 'Employee', active: true },
  { empId: 'PULSO007', name: 'Akshay', email: 'akshay@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso007', role: 'Employee', active: true },
  { empId: 'PULSO008', name: 'Sumit', email: 'sumit@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso008', role: 'Employee', active: true },
  { empId: 'PULSO009', name: 'Monal Patil', email: 'West1@pulsotronic.co.in', dept: 'Sales & Service', designation: 'Sr Sales and Application Engineer', device: 'Unbound', password: 'pulso009', role: 'Employee', active: true }
];

let leaveRequestsData = [
  { id: 'LR-49102', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Earned Leave', startDate: '07/12/2026', endDate: '09/12/2026', totalDays: 2, reason: 'family function', requestDate: '27/11/2026 13:44', status: 'Pending' }
];

let attendanceEventsData: any[] = [];

const mockApiPlugin = (): Plugin => ({
  name: 'mock-api-plugin',
  configureServer(server) {
    server.middlewares.use((req, res, next) => {
      const urlPath = req.url ? req.url.split('?')[0].replace(/\/$/, '') : '';

      if (urlPath === '/api/employees' && req.method === 'GET') {
        res.setHeader('Content-Type', 'application/json');
        res.setHeader('Access-Control-Allow-Origin', '*');
        res.end(JSON.stringify(employeesData));
        return;
      }

      if (urlPath === '/api/v1/attendance/leave/requests' && req.method === 'GET') {
        res.setHeader('Content-Type', 'application/json');
        res.setHeader('Access-Control-Allow-Origin', '*');
        res.end(JSON.stringify(leaveRequestsData));
        return;
      }

      if (urlPath === '/api/v1/attendance/leave/apply' && req.method === 'POST') {
        let body = '';
        req.on('data', chunk => { body += chunk.toString(); });
        req.on('end', () => {
          try {
            const newLeave = JSON.parse(body);
            // Check if status update or new leave
            if (newLeave.status) {
              const idx = leaveRequestsData.findIndex(l => l.id === newLeave.id);
              if (idx !== -1) {
                leaveRequestsData[idx].status = newLeave.status;
              }
            } else {
              leaveRequestsData.unshift({
                id: newLeave.id || `LR-${Math.floor(10000 + Math.random() * 90000)}`,
                employeeId: newLeave.employeeId,
                employeeName: newLeave.employeeName,
                leaveType: newLeave.leaveType,
                startDate: newLeave.startDate,
                endDate: newLeave.endDate,
                totalDays: newLeave.totalDays,
                reason: newLeave.reason,
                requestDate: new Date().toLocaleString(),
                status: 'Pending'
              });
            }
            res.setHeader('Content-Type', 'application/json');
            res.setHeader('Access-Control-Allow-Origin', '*');
            res.end(JSON.stringify({ isSuccess: true, message: 'Processed successfully' }));
          } catch (e) {
            res.statusCode = 400;
            res.end(JSON.stringify({ isSuccess: false }));
          }
        });
        return;
      }

      if (urlPath === '/api/v1/attendance/records' && req.method === 'GET') {
        res.setHeader('Content-Type', 'application/json');
        res.setHeader('Access-Control-Allow-Origin', '*');
        res.end(JSON.stringify(attendanceEventsData));
        return;
      }

      if (urlPath === '/api/v1/attendance/punch-in' && req.method === 'POST') {
        let body = '';
        req.on('data', chunk => { body += chunk.toString(); });
        req.on('end', () => {
          try {
            const punch = JSON.parse(body);
            attendanceEventsData.unshift({ ...punch, eventType: 'PUNCH_IN' });
            res.setHeader('Content-Type', 'application/json');
            res.setHeader('Access-Control-Allow-Origin', '*');
            res.end(JSON.stringify({ isSuccess: true, message: 'Punch In recorded successfully' }));
          } catch (e) {
            res.statusCode = 400;
            res.end(JSON.stringify({ isSuccess: false }));
          }
        });
        return;
      }

      if (urlPath === '/api/employees/update' && (req.method === 'POST' || req.method === 'PUT')) {
        let body = '';
        req.on('data', chunk => { body += chunk.toString(); });
        req.on('end', () => {
          try {
            const updatedUser = JSON.parse(body);
            const idx = employeesData.findIndex(e => e.empId.toUpperCase() === updatedUser.empId.toUpperCase());
            if (idx !== -1) {
              employeesData[idx] = { ...employeesData[idx], ...updatedUser };
            } else {
              employeesData.unshift(updatedUser);
            }
            res.setHeader('Content-Type', 'application/json');
            res.setHeader('Access-Control-Allow-Origin', '*');
            res.end(JSON.stringify({ isSuccess: true, employee: employeesData[idx !== -1 ? idx : 0] }));
          } catch (e) {
            res.statusCode = 400;
            res.end(JSON.stringify({ isSuccess: false, message: 'Invalid JSON' }));
          }
        });
        return;
      }

      next();
    });
  }
});

export default defineConfig({
  plugins: [react(), mockApiPlugin()],
  server: {
    port: 3000,
    host: true
  }
});
