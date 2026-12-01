import React, { useState } from 'react';
import LiveAttendanceTable from './components/LiveAttendanceTable';
import EmployeeManagement from './components/EmployeeManagement';
import GeofenceConfig from './components/GeofenceConfig';
import LeaveApprovals from './components/LeaveApprovals';
import ReportsModule from './components/ReportsModule';

const App: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'live' | 'employees' | 'geofence' | 'leaves' | 'reports'>('live');

  return (
    <div style={{ fontFamily: 'Segoe UI, sans-serif', backgroundColor: '#f4f6f9', minHeight: '100vh' }}>
      {/* Top Header */}
      <header style={{ backgroundColor: '#752E3F', color: '#fff', padding: '16px 32px', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <div>
          <h1 style={{ margin: 0, fontSize: '22px', fontWeight: 'bold' }}>Pulsotronic Attendance Admin Dashboard</h1>
          <p style={{ margin: 0, fontSize: '12px', opacity: 0.8 }}>Pulsotronic India Technology LLP - Live Monitor (8 Employees)</p>
        </div>
        <div style={{ display: 'flex', gap: '12px' }}>
          <span style={{ backgroundColor: '#2E7D32', color: '#fff', padding: '6px 12px', borderRadius: '20px', fontSize: '12px', fontWeight: 'bold' }}>
            ● SignalR Live Connected
          </span>
        </div>
      </header>

      {/* Navigation Bar */}
      <nav style={{ backgroundColor: '#fff', borderBottom: '1px solid #e0e0e0', padding: '0 32px', display: 'flex', gap: '24px' }}>
        {[
          { id: 'live', label: '📊 Live Attendance' },
          { id: 'employees', label: '👥 Employee Management (8)' },
          { id: 'geofence', label: '📍 Office GPS & Geofence (150m)' },
          { id: 'leaves', label: '📝 Leave Requests' },
          { id: 'reports', label: '📑 Attendance Reports' }
        ].map((tab) => (
          <button
            key={tab.id}
            onClick={() => setActiveTab(tab.id as any)}
            style={{
              padding: '16px 8px',
              border: 'none',
              backgroundColor: 'transparent',
              fontSize: '14px',
              fontWeight: activeTab === tab.id ? 'bold' : 'normal',
              color: activeTab === tab.id ? '#752E3F' : '#555',
              borderBottom: activeTab === tab.id ? '3px solid #752E3F' : 'none',
              cursor: 'pointer'
            }}
          >
            {tab.label}
          </button>
        ))}
      </nav>

      {/* Content Body */}
      <main style={{ padding: '32px' }}>
        {activeTab === 'live' && <LiveAttendanceTable />}
        {activeTab === 'employees' && <EmployeeManagement />}
        {activeTab === 'geofence' && <GeofenceConfig />}
        {activeTab === 'leaves' && <LeaveApprovals />}
        {activeTab === 'reports' && <ReportsModule />}
      </main>
    </div>
  );
};

export default App;
