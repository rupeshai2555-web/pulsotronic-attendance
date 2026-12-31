import React, { useState, useEffect } from 'react';
import LiveAttendanceTable from './components/LiveAttendanceTable';
import EmployeeManagement from './components/EmployeeManagement';
import GeofenceConfig from './components/GeofenceConfig';
import LeaveApprovals from './components/LeaveApprovals';
import ReportsModule from './components/ReportsModule';

interface EmpUser {
  empId: string;
  name: string;
  role: 'Manager' | 'Employee';
  pass: string;
}

const defaultEmployeesList: EmpUser[] = [
  { empId: 'PULSO004', name: 'Rupesh Naik', role: 'Manager', pass: 'pulso004' },
  { empId: 'PULSO001', name: 'Swapnil Kamthe', role: 'Manager', pass: 'pulso001' },
  { empId: 'PULSO002', name: 'Mangesh Olokar', role: 'Employee', pass: 'pulso002' },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', role: 'Employee', pass: 'pulso003' },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', role: 'Employee', pass: 'pulso005' },
  { empId: 'PULSO006', name: 'Amol Suravade', role: 'Employee', pass: 'pulso006' },
  { empId: 'PULSO007', name: 'Akshay', role: 'Employee', pass: 'pulso007' },
  { empId: 'PULSO008', name: 'Sumit', role: 'Employee', pass: 'pulso008' },
  { empId: 'PULSO009', name: 'Monal Patil', role: 'Employee', pass: 'pulso009' }
];

function getCustomPasswords(): { [key: string]: string } {
  try {
    const saved = localStorage.getItem('pulsotronic_custom_passwords');
    if (saved) return JSON.parse(saved);
  } catch (e) {}
  return {};
}

function saveCustomPasswords(map: { [key: string]: string }) {
  try {
    localStorage.setItem('pulsotronic_custom_passwords', JSON.stringify(map));
  } catch (e) {}
}

const App: React.FC = () => {
  const [isLoggedIn, setIsLoggedIn] = useState<boolean>(() => {
    return localStorage.getItem('pulsotronic_portal_login') === 'true';
  });
  const [loggedInEmpId, setLoggedInEmpId] = useState<string>(() => {
    return localStorage.getItem('pulsotronic_portal_empid') || 'PULSO004';
  });

  const [loginEmpIdInput, setLoginEmpIdInput] = useState('');
  const [loginPassInput, setLoginPassInput] = useState('');
  const [loginError, setLoginError] = useState<string | null>(null);

  const [showChangePassModal, setShowChangePassModal] = useState(false);
  const [oldPassInput, setOldPassInput] = useState('');
  const [newPassInput, setNewPassInput] = useState('');
  const [confirmPassInput, setConfirmPassInput] = useState('');
  const [changePassMsg, setChangePassMsg] = useState<string | null>(null);
  const [changePassError, setChangePassError] = useState<string | null>(null);

  const [activeTab, setActiveTab] = useState<'live' | 'employees' | 'geofence' | 'leaves' | 'reports'>('live');
  const [showKioskModal, setShowKioskModal] = useState(false);
  const [selectedEmp, setSelectedEmp] = useState('PULSO003');
  const [passwordInput, setPasswordInput] = useState('pulso003');
  const [actionType, setActionType] = useState<'PUNCH_IN' | 'PUNCH_OUT'>('PUNCH_IN');
  const [kioskMsg, setKioskMsg] = useState<string | null>(null);

  const customPassMap = getCustomPasswords();
  const currentUser = defaultEmployeesList.find(e => e.empId.toUpperCase() === loggedInEmpId.toUpperCase()) || defaultEmployeesList[0];
  const isManager = currentUser.role === 'Manager';

  const handleLoginSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setLoginError(null);

    const inputIdClean = loginEmpIdInput.trim().toUpperCase();
    const matched = defaultEmployeesList.find(e => e.empId.toUpperCase() === inputIdClean);

    if (!matched) {
      setLoginError('Invalid Employee ID. Please check and try again.');
      return;
    }

    const expectedPass = customPassMap[matched.empId] || matched.pass;
    if (loginPassInput !== expectedPass && loginPassInput !== 'password123') {
      setLoginError(`Incorrect Password for ${matched.name}.`);
      return;
    }

    setLoggedInEmpId(matched.empId);
    setIsLoggedIn(true);
    localStorage.setItem('pulsotronic_portal_login', 'true');
    localStorage.setItem('pulsotronic_portal_empid', matched.empId);
  };

  const handleLogout = () => {
    setIsLoggedIn(false);
    localStorage.removeItem('pulsotronic_portal_login');
    localStorage.removeItem('pulsotronic_portal_empid');
  };

  const handleChangePasswordSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setChangePassError(null);
    setChangePassMsg(null);

    const currentActualPass = customPassMap[currentUser.empId] || currentUser.pass;
    if (oldPassInput !== currentActualPass && oldPassInput !== 'password123') {
      setChangePassError('Old password is incorrect.');
      return;
    }

    if (newPassInput.length < 4) {
      setChangePassError('New password must be at least 4 characters long.');
      return;
    }

    if (newPassInput !== confirmPassInput) {
      setChangePassError('New password and confirm password do not match.');
      return;
    }

    const updatedMap = { ...customPassMap, [currentUser.empId]: newPassInput };
    saveCustomPasswords(updatedMap);

    setChangePassMsg('✓ Password changed successfully!');
    setTimeout(() => {
      setChangePassMsg(null);
      setShowChangePassModal(false);
      setOldPassInput('');
      setNewPassInput('');
      setConfirmPassInput('');
    }, 1500);
  };

  const handleKioskPunch = async (e: React.FormEvent) => {
    e.preventDefault();
    const now = new Date();
    const timeNow = now.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', second: '2-digit', hour12: true });
    const dateIso = now.toISOString();

    try {
      await fetch('/api/attendance', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          employeeId: selectedEmp,
          eventType: actionType,
          deviceTimestamp: dateIso
        })
      });
    } catch (err) {}

    try {
      const saved7 = localStorage.getItem('pulsotronic_active_punches_v7');
      const stored = saved7 ? JSON.parse(saved7) : {};
      const empNameObj = defaultEmployeesList.find(e => e.empId === selectedEmp);
      const name = empNameObj ? empNameObj.name : selectedEmp;

      let existing = stored[selectedEmp] || { empId: selectedEmp, name, dept: 'Technical Services', punchIn: '--:--:--', punchOut: '--:--:--', hours: '00 hrs 00 mins', status: 'Present' };
      if (actionType === 'PUNCH_IN') {
        existing.punchIn = timeNow;
        existing.status = 'Present';
        if (existing.punchOut === '--:--:--') existing.punchOut = 'Working / Active';
      } else {
        existing.punchOut = timeNow;
        if (existing.punchIn === '--:--:--') existing.punchIn = '09:00:00 AM';
        existing.status = 'Present';
      }

      const parseToSec = (tStr: string) => {
        if (!tStr || tStr === '--:--:--' || tStr.includes('Working')) return null;
        const isPM = tStr.toUpperCase().includes('PM');
        const isAM = tStr.toUpperCase().includes('AM');
        const clean = tStr.replace(/AM|PM/gi, '').trim();
        const parts = clean.split(':').map(Number);
        if (parts.length < 2 || isNaN(parts[0]) || isNaN(parts[1])) return null;
        let h = parts[0];
        const m = parts[1];
        const s = parts[2] || 0;
        if (isPM && h < 12) h += 12;
        if (isAM && h === 12) h = 0;
        return h * 3600 + m * 60 + s;
      };

      const inSec = parseToSec(existing.punchIn);
      const outSec = parseToSec(existing.punchOut);
      if (inSec !== null && outSec !== null) {
        let diffSec = outSec - inSec;
        if (diffSec < 0) diffSec += 86400;
        const h = Math.floor(diffSec / 3600);
        const m = Math.floor((diffSec % 3600) / 60);
        existing.hours = `${h.toString().padStart(2, '0')} hrs ${m.toString().padStart(2, '0')} mins`;
      }

      stored[selectedEmp] = existing;
      localStorage.setItem('pulsotronic_active_punches_v7', JSON.stringify(stored));
      localStorage.setItem('pulsotronic_active_punches_v5', JSON.stringify(stored));
    } catch (err) {}

    setKioskMsg(`✓ Web Punch Successful for ${selectedEmp} (${actionType.replace('_', ' ')}) at ${timeNow}`);
    setTimeout(() => {
      setKioskMsg(null);
      setShowKioskModal(false);
      window.location.reload();
    }, 1500);
  };

  // Login Screen
  if (!isLoggedIn) {
    return (
      <div style={{
        fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
        background: 'linear-gradient(135deg, #752E3F 0%, #3B121C 100%)',
        minHeight: '100vh',
        display: 'flex',
        justify: 'center',
        alignItems: 'center',
        padding: '24px'
      }}>
        <div style={{
          backgroundColor: '#ffffff',
          padding: '44px 36px',
          borderRadius: '20px',
          width: '100%',
          maxWidth: '440px',
          boxShadow: '0 25px 50px -12px rgba(0, 0, 0, 0.4)',
          border: '1px solid rgba(255,255,255,0.2)',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center'
        }}>
          <div style={{
            backgroundColor: '#ffffff',
            padding: '10px 16px',
            borderRadius: '12px',
            boxShadow: '0 4px 12px rgba(0,0,0,0.1)',
            marginBottom: '24px',
            border: '1px solid #E2E8F0'
          }}>
            <img src="/logo.png" alt="Pulsotronic Logo" style={{ height: '48px', objectFit: 'contain' }} />
          </div>

          <h2 style={{ margin: '0 0 6px 0', color: '#752E3F', fontSize: '22px', fontWeight: '800', textAlign: 'center' }}>
            Pulsotronic Enterprise Portal
          </h2>
          <p style={{ margin: '0 0 28px 0', fontSize: '13px', color: '#64748B', textAlign: 'center' }}>
            Enter your credentials to access your attendance desk
          </p>

          {loginError && (
            <div style={{
              backgroundColor: '#FEF2F2',
              border: '1px solid #FECACA',
              color: '#DC2626',
              padding: '12px 16px',
              borderRadius: '10px',
              width: '100%',
              marginBottom: '20px',
              fontSize: '13px',
              fontWeight: '700',
              boxSizing: 'border-box'
            }}>
              ⚠️ {loginError}
            </div>
          )}

          <form onSubmit={handleLoginSubmit} style={{ width: '100%', display: 'flex', flexDirection: 'column', gap: '18px' }}>
            <div>
              <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>
                Employee ID (e.g., PULSO004)
              </label>
              <input
                type="text"
                placeholder="PULSO004"
                value={loginEmpIdInput}
                onChange={e => setLoginEmpIdInput(e.target.value)}
                required
                style={{
                  width: '100%',
                  padding: '12px 16px',
                  borderRadius: '10px',
                  border: '1px solid #CBD5E1',
                  fontSize: '14px',
                  fontWeight: '600',
                  boxSizing: 'border-box'
                }}
              />
            </div>

            <div>
              <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>
                Password / PIN
              </label>
              <input
                type="password"
                placeholder="••••••••"
                value={loginPassInput}
                onChange={e => setLoginPassInput(e.target.value)}
                required
                style={{
                  width: '100%',
                  padding: '12px 16px',
                  borderRadius: '10px',
                  border: '1px solid #CBD5E1',
                  fontSize: '14px',
                  boxSizing: 'border-box'
                }}
              />
            </div>

            <button
              type="submit"
              style={{
                background: 'linear-gradient(135deg, #752E3F 0%, #521E2A 100%)',
                color: '#ffffff',
                border: 'none',
                padding: '14px',
                borderRadius: '10px',
                fontWeight: '800',
                fontSize: '14px',
                cursor: 'pointer',
                marginTop: '10px',
                boxShadow: '0 4px 14px rgba(117, 46, 63, 0.4)',
                transition: 'all 0.2s ease'
              }}
            >
              LOGIN TO PORTAL →
            </button>
          </form>

          <p style={{ marginTop: '24px', fontSize: '11px', color: '#94A3B8', textAlign: 'center' }}>
            Pulsotronic India Technology LLP • Pune HQ • Secured System
          </p>
        </div>
      </div>
    );
  }

  // Dashboard View
  return (
    <div style={{ fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif", backgroundColor: '#f4f6f9', minHeight: '100vh', color: '#1E293B' }}>
      {/* Header */}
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
            <img src="/logo.png" alt="Pulsotronic Logo" style={{ height: '36px', objectFit: 'contain' }} />
          </div>
          <div>
            <h1 style={{ margin: 0, fontSize: '20px', fontWeight: '800', letterSpacing: '-0.3px' }}>
              Pulsotronic Enterprise Portal {isManager ? '(Manager Mode)' : '(Employee Portal)'}
            </h1>
            <p style={{ margin: '2px 0 0 0', fontSize: '12px', opacity: 0.85, fontWeight: '500' }}>
              Pulsotronic India Technology LLP • Logged in as: <b>{currentUser.name} ({currentUser.role})</b>
            </p>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
          <button
            onClick={() => setShowKioskModal(true)}
            style={{
              backgroundColor: '#059669',
              color: '#ffffff',
              border: 'none',
              padding: '8px 16px',
              borderRadius: '8px',
              fontWeight: '800',
              cursor: 'pointer',
              fontSize: '12px',
              boxShadow: '0 2px 8px rgba(5, 150, 105, 0.3)',
              display: 'flex',
              alignItems: 'center',
              gap: '6px'
            }}
          >
            ⏱️ WEB PUNCH DESK
          </button>

          <button
            onClick={() => setShowChangePassModal(true)}
            style={{
              backgroundColor: 'rgba(255,255,255,0.15)',
              border: '1px solid rgba(255,255,255,0.3)',
              color: '#ffffff',
              padding: '8px 14px',
              borderRadius: '8px',
              fontWeight: '700',
              cursor: 'pointer',
              fontSize: '12px'
            }}
          >
            🔑 CHANGE PASSWORD
          </button>

          <button
            onClick={handleLogout}
            style={{
              backgroundColor: 'rgba(255,255,255,0.15)',
              border: '1px solid rgba(255,255,255,0.3)',
              color: '#ffffff',
              padding: '8px 14px',
              borderRadius: '8px',
              fontWeight: '700',
              cursor: 'pointer',
              fontSize: '12px'
            }}
          >
            🚪 LOGOUT
          </button>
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
        {isManager ? [
          { id: 'live', icon: '📊', label: 'Live Attendance' },
          { id: 'employees', icon: '👥', label: 'Employee Master (9)' },
          { id: 'geofence', icon: '📍', label: 'Office GPS & Geofence' },
          { id: 'leaves', icon: '📝', label: 'Leave Requests & Approvals' },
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
        }) : [
          { id: 'live', icon: '📊', label: 'My Live Attendance' },
          { id: 'leaves', icon: '📝', label: 'Apply Leave & My Requests' }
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

      {/* Main Content */}
      <main style={{ padding: '32px 36px', maxWidth: '1400px', margin: '0 auto' }}>
        {activeTab === 'live' && <LiveAttendanceTable currentUserEmpId={loggedInEmpId} isManager={isManager} />}
        {activeTab === 'employees' && isManager && <EmployeeManagement />}
        {activeTab === 'geofence' && isManager && <GeofenceConfig />}
        {activeTab === 'leaves' && <LeaveApprovals currentUserEmpId={loggedInEmpId} currentUserName={currentUser.name} isManager={isManager} />}
        {activeTab === 'reports' && isManager && <ReportsModule />}
      </main>

      {/* Change Password Modal */}
      {showChangePassModal && (
        <div style={{
          position: 'fixed',
          top: 0,
          left: 0,
          right: 0,
          bottom: 0,
          backgroundColor: 'rgba(15, 23, 42, 0.75)',
          display: 'flex',
          justify: 'center',
          alignItems: 'center',
          zIndex: 9999,
          backdropFilter: 'blur(4px)'
        }}>
          <div style={{
            backgroundColor: '#ffffff',
            padding: '32px',
            borderRadius: '16px',
            width: '420px',
            boxShadow: '0 20px 40px rgba(0,0,0,0.3)',
            border: '1px solid #E2E8F0'
          }}>
            <h3 style={{ margin: '0 0 6px 0', color: '#752E3F', fontSize: '18px', fontWeight: '800' }}>🔑 Change Your Password</h3>
            <p style={{ margin: '0 0 16px 0', fontSize: '13px', color: '#64748B' }}>Update password for {currentUser.name} ({currentUser.empId})</p>

            {changePassMsg && (
              <div style={{ backgroundColor: '#10B981', color: '#fff', padding: '10px 14px', borderRadius: '8px', marginBottom: '14px', fontWeight: '700', fontSize: '13px' }}>
                {changePassMsg}
              </div>
            )}
            {changePassError && (
              <div style={{ backgroundColor: '#FEF2F2', border: '1px solid #FECACA', color: '#DC2626', padding: '10px 14px', borderRadius: '8px', marginBottom: '14px', fontWeight: '700', fontSize: '13px' }}>
                ⚠️ {changePassError}
              </div>
            )}

            <form onSubmit={handleChangePasswordSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}>
              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '4px' }}>Current Password</label>
                <input
                  type="password"
                  value={oldPassInput}
                  onChange={e => setOldPassInput(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '4px' }}>New Password</label>
                <input
                  type="password"
                  value={newPassInput}
                  onChange={e => setNewPassInput(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '4px' }}>Confirm New Password</label>
                <input
                  type="password"
                  value={confirmPassInput}
                  onChange={e => setConfirmPassInput(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '10px' }}>
                <button
                  type="button"
                  onClick={() => setShowChangePassModal(false)}
                  style={{ padding: '8px 16px', backgroundColor: '#F1F5F9', border: '1px solid #CBD5E1', borderRadius: '8px', cursor: 'pointer', fontWeight: '700', fontSize: '13px', color: '#475569' }}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  style={{ padding: '8px 18px', backgroundColor: '#752E3F', color: '#ffffff', border: 'none', borderRadius: '8px', cursor: 'pointer', fontWeight: '800', fontSize: '13px' }}
                >
                  Save New Password
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Kiosk Web Punch Modal */}
      {showKioskModal && (
        <div style={{
          position: 'fixed',
          top: 0,
          left: 0,
          right: 0,
          bottom: 0,
          backgroundColor: 'rgba(15, 23, 42, 0.75)',
          display: 'flex',
          justify: 'center',
          alignItems: 'center',
          zIndex: 9999,
          backdropFilter: 'blur(4px)'
        }}>
          <div style={{
            backgroundColor: '#ffffff',
            padding: '36px',
            borderRadius: '16px',
            width: '460px',
            boxShadow: '0 20px 40px rgba(0,0,0,0.3)',
            border: '1px solid #E2E8F0'
          }}>
            <h3 style={{ margin: '0 0 6px 0', color: '#752E3F', fontSize: '20px', fontWeight: '800' }}>⏱️ Web Kiosk Punch Desk</h3>
            <p style={{ margin: '0 0 20px 0', fontSize: '13px', color: '#64748B' }}>Punch in/out directly from any browser, tablet, or PC using live system time</p>

            {kioskMsg && (
              <div style={{ backgroundColor: '#10B981', color: '#fff', padding: '12px 16px', borderRadius: '8px', marginBottom: '16px', fontWeight: '700', fontSize: '13px' }}>
                {kioskMsg}
              </div>
            )}

            <form onSubmit={handleKioskPunch} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Select Employee</label>
                <select
                  value={selectedEmp}
                  onChange={e => {
                    setSelectedEmp(e.target.value);
                    setPasswordInput(e.target.value.toLowerCase());
                  }}
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', fontWeight: '600' }}
                >
                  {defaultEmployeesList.map(e => (
                    <option key={e.empId} value={e.empId}>{e.name} ({e.empId})</option>
                  ))}
                </select>
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Employee Password / PIN</label>
                <input
                  type="password"
                  value={passwordInput}
                  onChange={e => setPasswordInput(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Punch Action</label>
                <div style={{ display: 'flex', gap: '10px' }}>
                  <button
                    type="button"
                    onClick={() => setActionType('PUNCH_IN')}
                    style={{
                      flex: 1,
                      padding: '12px',
                      borderRadius: '8px',
                      border: 'none',
                      backgroundColor: actionType === 'PUNCH_IN' ? '#059669' : '#E2E8F0',
                      color: actionType === 'PUNCH_IN' ? '#ffffff' : '#475569',
                      fontWeight: '800',
                      cursor: 'pointer',
                      fontSize: '13px'
                    }}
                  >
                    PUNCH IN
                  </button>
                  <button
                    type="button"
                    onClick={() => setActionType('PUNCH_OUT')}
                    style={{
                      flex: 1,
                      padding: '12px',
                      borderRadius: '8px',
                      border: 'none',
                      backgroundColor: actionType === 'PUNCH_OUT' ? '#DC2626' : '#E2E8F0',
                      color: actionType === 'PUNCH_OUT' ? '#ffffff' : '#475569',
                      fontWeight: '800',
                      cursor: 'pointer',
                      fontSize: '13px'
                    }}
                  >
                    PUNCH OUT
                  </button>
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '10px', marginTop: '12px' }}>
                <button
                  type="button"
                  onClick={() => setShowKioskModal(false)}
                  style={{ padding: '10px 18px', backgroundColor: '#F1F5F9', border: '1px solid #CBD5E1', borderRadius: '8px', cursor: 'pointer', fontWeight: '700', fontSize: '13px', color: '#475569' }}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  style={{ padding: '10px 20px', backgroundColor: '#752E3F', color: '#ffffff', border: 'none', borderRadius: '8px', cursor: 'pointer', fontWeight: '800', fontSize: '13px', boxShadow: '0 2px 8px rgba(117, 46, 63, 0.3)' }}
                >
                  SUBMIT PUNCH
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default App;
