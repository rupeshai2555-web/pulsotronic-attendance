import React, { useState } from 'react';
import LiveAttendanceTable from './components/LiveAttendanceTable';
import EmployeeManagement from './components/EmployeeManagement';
import GeofenceConfig from './components/GeofenceConfig';
import LeaveApprovals from './components/LeaveApprovals';
import ReportsModule from './components/ReportsModule';

const App: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'live' | 'employees' | 'geofence' | 'leaves' | 'reports'>('live');

  return (
    <div style={{ fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif", backgroundColor: '#f4f6f9', minHeight: '100vh', color: '#1E293B' }}>
      {/* Top Header */}
      <header style={{
        background: 'linear-gradient(135deg, #752E3F 0%, #521E2A 100%)',
        color: '#fff',
        padding: '18px 36px',
        display: 'flex',
        justify: 'space-between',
        alignItems: 'center',
        boxShadow: '0 4px 12px rgba(0,0,0,0.15)'
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '16px' }}>
          <div style={{
            backgroundColor: '#ffffff',
            padding: '6px 12px',
            borderRadius: '8px',
            display: 'flex',
            alignItems: 'center',
            boxShadow: '0 2px 8px rgba(0,0,0,0.2)'
          }}>
            <img src="/logo.png" alt="Pulsotronic Technology Logo" style={{ height: '36px', objectFit: 'contain' }} />
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '20px', fontWeight: '800', letterSpacing: '-0.3px' }}>Pulsotronic Enterprise Admin Portal</h1>
            <p style={{ margin: '2px 0 0 0', fontSize: '12px', opacity: 0.85, fontWeight: '500' }}>Pulsotronic India Technology LLP • Pune HQ • Cloud Sync Active</p>
          </div>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
          <span style={{
            backgroundColor: 'rgba(46, 125, 50, 0.25)',
            border: '1px solid #4CAF50',
            color: '#E8F5E9',
            padding: '6px 14px',
            borderRadius: '20px',
            fontSize: '12px',
            fontWeight: '700',
            display: 'flex',
            alignItems: 'center',
            gap: '8px'
          }}>
            <span style={{ width: '8px', height: '8px', backgroundColor: '#66BB6A', borderRadius: '50%', boxShadow: '0 0 8px #66BB6A' }}></span>
            Cloud Real-Time Connected
          </span>
        </div>
      </header>

      {/* Navigation Bar */}
      <nav style={{
        backgroundColor: '#ffffff',
        borderBottom: '1px solid #E2E8F0',
        padding: '0 36px',
        display: 'flex',
        gap: '8px',
        boxShadow: '0 1px 3px rgba(0,0,0,0.03)'
      }}>
        {[
          { id: 'live', icon: '📊', label: 'Live Attendance' },
          { id: 'employees', icon: '👥', label: 'Employee Master (9)' },
          { id: 'geofence', icon: '📍', label: 'Office GPS & Geofence' },
          { id: 'leaves', icon: '📝', label: 'Leave Requests' },
          { id: 'reports', icon: '📑', label: 'Attendance Reports' }
        ].map((tab) => {
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              onClick={() => setActiveTab(tab.id as any)}
              style={{
                padding: '16px 20px',
                border: 'none',
                backgroundColor: 'transparent',
                fontSize: '14px',
                fontWeight: isActive ? '700' : '600',
                color: isActive ? '#752E3F' : '#64748B',
                borderBottom: isActive ? '3px solid #752E3F' : '3px solid transparent',
                cursor: 'pointer',
                transition: 'all 0.2s ease',
                display: 'flex',
                alignItems: 'center',
                gap: '8px'
              }}
            >
              <span>{tab.icon}</span>
              {tab.label}
            </button>
          );
        })}
      </nav>

      {/* Content Body */}
      <main style={{ padding: '32px 36px', maxWidth: '1400px', margin: '0 auto' }}>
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
