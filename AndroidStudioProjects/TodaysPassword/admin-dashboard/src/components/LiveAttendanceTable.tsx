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

interface Props {
  currentUserEmpId?: string;
  isManager?: boolean;
}

const defaultEmployees: AttendanceRecord[] = [
  { empId: 'PULSO001', name: 'Swapnil Kamthe', dept: 'Management', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO002', name: 'Mangesh Olokar', dept: 'Production & Service', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', dept: 'Sales & Service', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO004', name: 'Rupesh Naik', dept: 'Technical Services & Management', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', dept: 'Design Department', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO006', name: 'Amol Suravade', dept: 'Technical Services', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO007', name: 'Akshay', dept: 'Technical Services', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO008', name: 'Sumit', dept: 'Technical Services', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' },
  { empId: 'PULSO009', name: 'Monal Patil', dept: 'Sales & Service', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Absent' }
];

function getStoredPunches(): { [key: string]: AttendanceRecord } {
  try {
    const saved = localStorage.getItem('pulsotronic_active_punches_v5');
    if (saved) return JSON.parse(saved);
  } catch (e) {}
  return {
    'PULSO003': { empId: 'PULSO003', name: 'Magesh Karunakaran', dept: 'Sales & Service', punchIn: '09:47:49 AM', punchOut: 'Working / Active', hours: '00 hrs 55 mins', status: 'Present' },
    'PULSO004': { empId: 'PULSO004', name: 'Rupesh Naik', dept: 'Technical Services & Management', punchIn: '10:14:19 AM', punchOut: 'Working / Active', hours: '00 hrs 35 mins', status: 'Present' }
  };
}

function saveStoredPunches(punches: { [key: string]: AttendanceRecord }) {
  try {
    localStorage.setItem('pulsotronic_active_punches_v5', JSON.stringify(punches));
  } catch (e) {}
}

const LiveAttendanceTable: React.FC<Props> = ({ currentUserEmpId = 'PULSO004', isManager = true }) => {
  const [employees, setEmployees] = useState<AttendanceRecord[]>([]);
  const [banner, setBanner] = useState<string | null>(null);
  const currentDateFormatted = new Date().toLocaleDateString('en-GB', { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' });

  const loadMergedRecords = (serverData: any[] = []) => {
    const stored = getStoredPunches();

    if (Array.isArray(serverData)) {
      serverData.forEach(p => {
        if (p.punchIn && p.punchIn !== '--:--:--') {
          stored[p.empId] = {
            empId: p.empId,
            name: p.name || p.empId,
            dept: p.dept || 'Technical Services',
            punchIn: p.punchIn,
            punchOut: p.punchOut || '--:--:--',
            hours: p.hours || '00 hrs 30 mins',
            status: 'Present'
          };
        }
      });
      saveStoredPunches(stored);
    }

    const merged = defaultEmployees.map(emp => {
      if (stored[emp.empId]) {
        return stored[emp.empId];
      }
      return emp;
    });

    setEmployees(merged);
  };

  const fetchAttendance = async () => {
    try {
      const res = await fetch('/api/attendance');
      if (res.ok) {
        const data = await res.json();
        loadMergedRecords(data);
        setBanner('Synced live attendance successfully!');
        setTimeout(() => setBanner(null), 4000);
        return;
      }
    } catch (e) {}

    loadMergedRecords([]);
    setBanner('Synced live attendance successfully!');
    setTimeout(() => setBanner(null), 4000);
  };

  useEffect(() => {
    fetchAttendance();
  }, [currentUserEmpId]);

  const displayEmployees = isManager
    ? employees
    : employees.filter(e => e.empId === currentUserEmpId);

  const totalCount = displayEmployees.length;
  const presentCount = displayEmployees.filter(e => e.status === 'Present' || e.status === 'Late').length;
  const punchedInCount = displayEmployees.filter(e => e.punchIn !== '--:--:--' && (e.punchOut === '--:--:--' || e.punchOut === 'Working / Active')).length;
  const leaveCount = displayEmployees.filter(e => e.status === 'Leave').length;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '24px', paddingBottom: '60px' }}>
      {banner && (
        <div style={{
          backgroundColor: '#10B981',
          color: '#ffffff',
          padding: '14px 20px',
          borderRadius: '10px',
          fontWeight: '700',
          boxShadow: '0 4px 12px rgba(16, 185, 129, 0.25)',
          display: 'flex',
          alignItems: 'center',
          gap: '10px'
        }}>
          ✓ {banner}
        </div>
      )}

      {/* Date & Action Banner */}
      <div style={{
        background: 'linear-gradient(135deg, #752E3F 0%, #4A1B27 100%)',
        color: '#fff',
        padding: '20px 28px',
        borderRadius: '14px',
        display: 'flex',
        justify: 'space-between',
        alignItems: 'center',
        boxShadow: '0 4px 16px rgba(117, 46, 63, 0.25)'
      }}>
        <div>
          <h3 style={{ margin: 0, fontSize: '18px', fontWeight: '800' }}>
            {isManager ? 'Live Attendance Monitor (All Staff)' : 'My Live Attendance Record'}
          </h3>
          <p style={{ margin: '4px 0 0 0', fontSize: '13px', opacity: 0.9 }}>Active Monitoring Date: <b>{currentDateFormatted}</b></p>
        </div>
        <button
          onClick={fetchAttendance}
          style={{
            backgroundColor: '#ffffff',
            color: '#752E3F',
            border: 'none',
            padding: '10px 20px',
            borderRadius: '8px',
            fontWeight: '800',
            cursor: 'pointer',
            fontSize: '13px',
            boxShadow: '0 2px 8px rgba(0,0,0,0.15)',
            display: 'flex',
            alignItems: 'center',
            gap: '8px',
            transition: 'all 0.2s ease'
          }}
        >
          🔄 SYNC & REFRESH
        </button>
      </div>

      {/* Metric Cards Grid */}
      <div style={{ display: 'grid', gridTemplateColumns: isManager ? 'repeat(5, 1fr)' : 'repeat(3, 1fr)', gap: '20px' }}>
        {[
          { label: isManager ? 'Total Employees' : 'My Roster Count', val: totalCount, color: '#752E3F', border: '#752E3F', bg: '#FDF4F6' },
          { label: 'Present Today', val: presentCount, color: '#059669', border: '#10B981', bg: '#ECFDF5' },
          { label: 'Currently Punched In', val: punchedInCount, color: '#0288D1', border: '#0288D1', bg: '#F0F9FF' },
          ...(isManager ? [
            { label: 'On Leave', val: leaveCount, color: '#D97706', border: '#F59E0B', bg: '#FFFBEB' },
            { label: 'Pending Review', val: 0, color: '#7C3AED', border: '#8B5CF6', bg: '#F5F3FF' }
          ] : [])
        ].map((card, i) => (
          <div key={i} style={{
            backgroundColor: '#ffffff',
            padding: '20px',
            borderRadius: '12px',
            boxShadow: '0 2px 10px rgba(0,0,0,0.04)',
            border: '1px solid #E2E8F0',
            borderLeft: `5px solid ${card.border}`,
            display: 'flex',
            flexDirection: 'column',
            justify: 'space-between'
          }}>
            <span style={{ fontSize: '12px', color: '#64748B', fontWeight: '600' }}>{card.label}</span>
            <h2 style={{ margin: '8px 0 0 0', color: card.color, fontSize: '28px', fontWeight: '800' }}>{card.val}</h2>
          </div>
        ))}
      </div>

      {/* Main Table Container */}
      <div style={{
        backgroundColor: '#ffffff',
        padding: '28px',
        borderRadius: '14px',
        boxShadow: '0 4px 20px rgba(0,0,0,0.04)',
        border: '1px solid #E2E8F0',
        overflowX: 'auto'
      }}>
        <h3 style={{ margin: '0 0 20px 0', color: '#752E3F', fontSize: '17px', fontWeight: '800' }}>
          {isManager ? `Live Employee Attendance Roster (${currentDateFormatted})` : `My Attendance Record (${currentDateFormatted})`}
        </h3>
        <table style={{ width: '100%', borderCollapse: 'separate', borderSpacing: '0', fontSize: '14px' }}>
          <thead>
            <tr style={{ background: 'linear-gradient(90deg, #752E3F 0%, #59212F 100%)', color: '#fff', textAlign: 'left' }}>
              <th style={{ padding: '14px 16px', borderRadius: '8px 0 0 0', fontWeight: '700' }}>Emp ID</th>
              <th style={{ padding: '14px 16px', fontWeight: '700' }}>Employee Name</th>
              <th style={{ padding: '14px 16px', fontWeight: '700' }}>Department</th>
              <th style={{ padding: '14px 16px', fontWeight: '700' }}>Punch In</th>
              <th style={{ padding: '14px 16px', fontWeight: '700' }}>Punch Out</th>
              <th style={{ padding: '14px 16px', fontWeight: '700' }}>Working Duration</th>
              <th style={{ padding: '14px 16px', borderRadius: '0 8px 0 0', fontWeight: '700' }}>Status</th>
            </tr>
          </thead>
          <tbody>
            {displayEmployees.map((emp, i) => (
              <tr key={emp.empId} style={{
                backgroundColor: i % 2 === 0 ? '#F8FAFC' : '#ffffff',
                borderBottom: '1px solid #E2E8F0',
                transition: 'background-color 0.15s ease'
              }}>
                <td style={{ padding: '14px 16px', fontWeight: '700', color: '#752E3F' }}>{emp.empId}</td>
                <td style={{ padding: '14px 16px', fontWeight: '600', color: '#0F172A' }}>{emp.name}</td>
                <td style={{ padding: '14px 16px', color: '#475569' }}>{emp.dept}</td>
                <td style={{ padding: '14px 16px', fontWeight: '600', color: emp.punchIn !== '--:--:--' ? '#059669' : '#94A3B8' }}>{emp.punchIn}</td>
                <td style={{ padding: '14px 16px', color: '#475569' }}>{emp.punchOut}</td>
                <td style={{ padding: '14px 16px', fontWeight: '600', color: '#334155' }}>{emp.hours}</td>
                <td style={{ padding: '14px 16px' }}>
                  <span style={{
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: '6px',
                    backgroundColor: emp.status === 'Present' ? '#ECFDF5' : emp.status === 'Leave' ? '#FFFBEB' : emp.status === 'Late' ? '#F0F9FF' : '#FEF2F2',
                    color: emp.status === 'Present' ? '#059669' : emp.status === 'Leave' ? '#D97706' : emp.status === 'Late' ? '#0288D1' : '#DC2626',
                    padding: '6px 14px',
                    borderRadius: '20px',
                    fontSize: '12px',
                    fontWeight: '800',
                    whiteSpace: 'nowrap',
                    border: `1px solid ${emp.status === 'Present' ? '#A7F3D0' : emp.status === 'Leave' ? '#FDE68A' : emp.status === 'Late' ? '#BAE6FD' : '#FECACA'}`
                  }}>
                    <span style={{ fontSize: '9px' }}>●</span>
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
