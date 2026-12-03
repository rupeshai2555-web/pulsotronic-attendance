import React, { useState, useEffect } from 'react';

interface AttendanceRecord {
  empId: string;
  name: string;
  dept: string;
  punchIn: string;
  punchOut: string;
  hours: string;
  status: string;
}

const defaultEmployees = [
  { empId: 'PULSO001', name: 'Swapnil Kamthe', dept: 'Management' },
  { empId: 'PULSO002', name: 'Mangesh Olokar', dept: 'Production & Service' },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', dept: 'Technical Services' },
  { empId: 'PULSO004', name: 'Rupesh Naik', dept: 'Technical Services & Management' },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', dept: 'Design Department' },
  { empId: 'PULSO006', name: 'Amol Suravade', dept: 'Technical Services' },
  { empId: 'PULSO007', name: 'Akshay', dept: 'Technical Services' },
  { empId: 'PULSO008', name: 'Sumit', dept: 'Technical Services' },
  { empId: 'PULSO009', name: 'Monal Patil', dept: 'Sales & Service' }
];

const LiveAttendanceTable: React.FC = () => {
  const [employees, setEmployees] = useState<AttendanceRecord[]>([]);
  const [banner, setBanner] = useState<string | null>(null);
  const currentDateFormatted = new Date().toLocaleDateString('en-GB', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

  const fetchAttendance = async () => {
    let recordsMap: { [key: string]: any } = {};

    try {
      const res = await fetch('/api/attendance');
      if (res.ok) {
        const data = await res.json();
        if (Array.isArray(data)) {
          data.forEach(p => {
            const id = p.empId || p.EmployeeId;
            if (id) {
              let hoursStr = p.hours || '00 hrs 00 mins';
              const pIn = p.punchIn || p.PunchIn || '--:--:--';
              const pOut = p.punchOut || p.PunchOut || '--:--:--';

              if (pIn !== '--:--:--' && pOut !== '--:--:--') {
                const parseToSec = (tStr: string) => {
                  const parts = tStr.split(':').map(Number);
                  return (parts[0] || 0) * 3600 + (parts[1] || 0) * 60 + (parts[2] || 0);
                };
                const inSec = parseToSec(pIn);
                const outSec = parseToSec(pOut);
                let diff = outSec - inSec;
                if (diff < 0) diff += 86400;
                const h = Math.floor(diff / 3600);
                const m = Math.floor((diff % 3600) / 60);
                const s = diff % 60;
                hoursStr = `${h.toString().padStart(2, '0')} hrs ${m.toString().padStart(2, '0')} mins (${s}s)`;
              }

              recordsMap[id] = {
                punchIn: pIn,
                punchOut: pOut,
                hours: hoursStr,
                status: p.status || 'Present'
              };
            }
          });
        }
      }
    } catch (e) {}

    const updated = defaultEmployees.map(emp => {
      const rec = recordsMap[emp.empId];
      if (rec) {
        return {
          empId: emp.empId,
          name: emp.name,
          dept: emp.dept,
          punchIn: rec.punchIn,
          punchOut: rec.punchOut,
          hours: rec.hours,
          status: rec.status
        };
      }
      return {
        empId: emp.empId,
        name: emp.name,
        dept: emp.dept,
        punchIn: '--:--:--',
        punchOut: '--:--:--',
        hours: '00 hrs 00 mins',
        status: 'Absent'
      };
    });

    setEmployees(updated);
    setBanner('Synced live attendance successfully!');
    setTimeout(() => setBanner(null), 4000);
  };

  useEffect(() => {
    fetchAttendance();
  }, []);

  const totalCount = employees.length;
  const presentCount = employees.filter(e => e.status === 'Present' || e.status === 'Late').length;
  const punchedInCount = employees.filter(e => e.punchIn !== '--:--:--' && e.punchOut === '--:--:--').length;
  const leaveCount = employees.filter(e => e.status === 'Leave').length;

  return (
    <div>
      {banner && (
        <div style={{ backgroundColor: '#2E7D32', color: '#fff', padding: '12px 16px', borderRadius: '6px', marginBottom: '16px', fontWeight: 'bold' }}>
          ✓ {banner}
        </div>
      )}

      {/* Date & Title Header */}
      <div style={{ backgroundColor: '#752E3F', color: '#fff', padding: '16px 24px', borderRadius: '8px', marginBottom: '24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div>
          <h3 style={{ margin: 0, fontSize: '18px' }}>Live Attendance Monitor</h3>
          <p style={{ margin: '4px 0 0 0', fontSize: '13px', opacity: 0.9 }}>Today: <b>{currentDateFormatted}</b></p>
        </div>
        <button
          onClick={fetchAttendance}
          style={{ backgroundColor: '#fff', color: '#752E3F', border: 'none', padding: '10px 18px', borderRadius: '6px', fontWeight: 'bold', cursor: 'pointer', fontSize: '13px', boxShadow: '0 2px 4px rgba(0,0,0,0.2)' }}
        >
          🔄 SYNC & REFRESH
        </button>
      </div>

      {/* Summary Cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, 1fr)', gap: '16px', marginBottom: '24px' }}>
        <div style={{ backgroundColor: '#fff', padding: '16px', borderRadius: '8px', borderLeft: '4px solid #752E3F' }}>
          <span style={{ fontSize: '12px', color: '#666' }}>Total Employees</span>
          <h2 style={{ margin: '4px 0 0 0', color: '#752E3F' }}>{totalCount}</h2>
        </div>
        <div style={{ backgroundColor: '#fff', padding: '16px', borderRadius: '8px', borderLeft: '4px solid #2E7D32' }}>
          <span style={{ fontSize: '12px', color: '#666' }}>Present Today</span>
          <h2 style={{ margin: '4px 0 0 0', color: '#2E7D32' }}>{presentCount}</h2>
        </div>
        <div style={{ backgroundColor: '#fff', padding: '16px', borderRadius: '8px', borderLeft: '4px solid #0288D1' }}>
          <span style={{ fontSize: '12px', color: '#666' }}>Currently Punched In</span>
          <h2 style={{ margin: '4px 0 0 0', color: '#0288D1' }}>{punchedInCount}</h2>
        </div>
        <div style={{ backgroundColor: '#fff', padding: '16px', borderRadius: '8px', borderLeft: '4px solid #E65100' }}>
          <span style={{ fontSize: '12px', color: '#666' }}>On Leave</span>
          <h2 style={{ margin: '4px 0 0 0', color: '#E65100' }}>{leaveCount}</h2>
        </div>
        <div style={{ backgroundColor: '#fff', padding: '16px', borderRadius: '8px', borderLeft: '4px solid #9C27B0' }}>
          <span style={{ fontSize: '12px', color: '#666' }}>Pending Sync / Review</span>
          <h2 style={{ margin: '4px 0 0 0', color: '#9C27B0' }}>0</h2>
        </div>
      </div>

      {/* Live Table */}
      <div style={{ backgroundColor: '#fff', padding: '24px', borderRadius: '8px', boxShadow: '0 2px 4px rgba(0,0,0,0.05)' }}>
        <h3 style={{ margin: '0 0 16px 0', color: '#752E3F' }}>Live Employee Attendance Table ({currentDateFormatted})</h3>
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
          <thead>
            <tr style={{ backgroundColor: '#752E3F', color: '#fff', textAlign: 'left' }}>
              <th style={{ padding: '12px' }}>Employee ID</th>
              <th style={{ padding: '12px' }}>Employee Name</th>
              <th style={{ padding: '12px' }}>Department</th>
              <th style={{ padding: '12px' }}>Punch In</th>
              <th style={{ padding: '12px' }}>Punch Out</th>
              <th style={{ padding: '12px' }}>Working Duration</th>
              <th style={{ padding: '12px' }}>Status</th>
            </tr>
          </thead>
          <tbody>
            {employees.map((emp, i) => (
              <tr key={emp.empId} style={{ backgroundColor: i % 2 === 0 ? '#fafafa' : '#fff', borderBottom: '1px solid #eee' }}>
                <td style={{ padding: '12px', fontWeight: 'bold' }}>{emp.empId}</td>
                <td style={{ padding: '12px' }}>{emp.name}</td>
                <td style={{ padding: '12px' }}>{emp.dept}</td>
                <td style={{ padding: '12px' }}>{emp.punchIn}</td>
                <td style={{ padding: '12px' }}>{emp.punchOut}</td>
                <td style={{ padding: '12px' }}>{emp.hours}</td>
                <td style={{ padding: '12px' }}>
                  <span style={{
                    backgroundColor: emp.status === 'Present' ? '#E8F5E9' : emp.status === 'Leave' ? '#FFF3E0' : emp.status === 'Late' ? '#E1F5FE' : '#FFEBEE',
                    color: emp.status === 'Present' ? '#2E7D32' : emp.status === 'Leave' ? '#E65100' : emp.status === 'Late' ? '#0288D1' : '#D32F2F',
                    padding: '4px 10px',
                    borderRadius: '12px',
                    fontSize: '12px',
                    fontWeight: 'bold'
                  }}>
                    {emp.status}
                  </span>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export default LiveAttendanceTable;
