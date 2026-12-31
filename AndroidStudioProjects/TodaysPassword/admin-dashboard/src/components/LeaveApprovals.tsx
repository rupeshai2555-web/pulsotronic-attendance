import React, { useState, useEffect } from 'react';

interface LeaveReq {
  id: string;
  empId: string;
  name: string;
  type: string;
  dates: string;
  days: number;
  reason: string;
  status: string;
}

interface Props {
  currentUserEmpId?: string;
  currentUserName?: string;
  isManager?: boolean;
}

const defaultSampleLeaves: LeaveReq[] = [
  { id: 'LR-2001', empId: 'PULSO002', name: 'Mangesh Olokar', type: 'Casual Leave', dates: '10/12/2026 to 12/12/2026', days: 2, reason: 'Personal work & travel', status: 'Pending' },
  { id: 'LR-57425', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Casual Leave', dates: '18/12/2026 to 22/12/2026', days: 1, reason: 'gvuhibjiponoik', status: 'Approved' },
  { id: 'LR-9921', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Sick Leave', dates: '23/01/2027 to 27/01/2027', days: 1, reason: 'dsssdfsfsgsfgefgpjpepfgjbmpekgbmke', status: 'Approved' },
  { id: 'LR-1002', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Casual Leave', dates: '17/12/2026 to 18/12/2026', days: 1, reason: 'picnic', status: 'Approved' },
  { id: 'LR-1003', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Duty / Field Work', dates: '02/12/2026 to 04/12/2026', days: 2, reason: 'kdjfnsdf', status: 'Approved' }
];

const LeaveApprovals: React.FC<Props> = ({ currentUserEmpId = 'PULSO004', currentUserName = 'Rupesh Naik', isManager = true }) => {
  const [requests, setRequests] = useState<LeaveReq[]>([]);
  const [banner, setBanner] = useState<string | null>(null);

  // Form State for Web Employee Leave Submission
  const [leaveType, setLeaveType] = useState('Casual Leave');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [totalDays, setTotalDays] = useState(1);
  const [reason, setReason] = useState('');

  const fetchLeaveRequests = async () => {
    let serverData: LeaveReq[] = [];
    try {
      const res = await fetch('/api/leave');
      if (res.ok) {
        const data = await res.json();
        if (Array.isArray(data)) {
          serverData = data;
        }
      }
    } catch (e) {}

    let localData: LeaveReq[] = [];
    const saved = localStorage.getItem('pulsotronic_leave_requests');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed)) localData = parsed;
      } catch (e) {}
    }

    // Merge serverData, localData, and defaultSampleLeaves uniquely by ID
    const map = new Map<string, LeaveReq>();
    defaultSampleLeaves.forEach(r => map.set(r.id, r));
    localData.forEach(r => map.set(r.id, r));
    serverData.forEach(r => map.set(r.id, r));

    const merged = Array.from(map.values());
    setRequests(merged);
    localStorage.setItem('pulsotronic_leave_requests', JSON.stringify(merged));
    setBanner('Synced latest leave requests successfully!');
    setTimeout(() => setBanner(null), 4000);
  };

  useEffect(() => {
    fetchLeaveRequests();
  }, [currentUserEmpId]);

  const saveRequests = (newReqs: LeaveReq[]) => {
    setRequests(newReqs);
    localStorage.setItem('pulsotronic_leave_requests', JSON.stringify(newReqs));
  };

  const handleStatusChange = async (id: string, newStatus: string, empName: string) => {
    const updated = requests.map(r => r.id === id ? { ...r, status: newStatus } : r);
    saveRequests(updated);

    try {
      await fetch('/api/leave', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ id, status: newStatus })
      });
    } catch (e) {}

    setBanner(`Leave request ${id} for ${empName} updated to ${newStatus.toUpperCase()}`);
    setTimeout(() => setBanner(null), 4000);
  };

  const handleApplyLeave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!startDate || !endDate || !reason) {
      alert('Please select start date, end date, and reason.');
      return;
    }

    const newReq: LeaveReq = {
      id: `LR-${Math.floor(10000 + Math.random() * 90000)}`,
      empId: currentUserEmpId,
      name: currentUserName,
      type: leaveType,
      dates: `${startDate} to ${endDate}`,
      days: Number(totalDays) || 1,
      reason: reason.trim(),
      status: 'Pending'
    };

    const updated = [newReq, ...requests];
    saveRequests(updated);

    try {
      await fetch('/api/leave', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          id: newReq.id,
          employeeId: currentUserEmpId,
          employeeName: currentUserName,
          leaveType: leaveType,
          startDate: startDate,
          endDate: endDate,
          totalDays: Number(totalDays) || 1,
          reason: reason
        })
      });
    } catch (err) {}

    setStartDate('');
    setEndDate('');
    setReason('');
    setBanner(`✓ Leave Application (${leaveType}) submitted successfully for manager approval!`);
    setTimeout(() => setBanner(null), 4000);
  };

  const displayRequests = isManager
    ? requests
    : requests.filter(r => r.empId === currentUserEmpId);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '24px' }}>
      {banner && (
        <div style={{
          backgroundColor: '#10B981',
          color: '#ffffff',
          padding: '14px 20px',
          borderRadius: '10px',
          fontWeight: '700',
          boxShadow: '0 4px 12px rgba(16, 185, 129, 0.25)'
        }}>
          ✓ {banner}
        </div>
      )}

      {/* Web Employee Apply For Leave Form (For Non-Android Staff) */}
      {!isManager && (
        <div style={{
          backgroundColor: '#ffffff',
          padding: '28px',
          borderRadius: '14px',
          boxShadow: '0 4px 20px rgba(0,0,0,0.04)',
          border: '1px solid #E2E8F0'
        }}>
          <h3 style={{ margin: '0 0 6px 0', color: '#752E3F', fontSize: '18px', fontWeight: '800' }}>
            📝 Web Leave Application (For Non-Android Staff)
          </h3>
          <p style={{ margin: '0 0 20px 0', fontSize: '13px', color: '#64748B' }}>
            Submit a leave request directly from your browser for manager approval
          </p>

          <form onSubmit={handleApplyLeave} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr 1fr', gap: '16px' }}>
              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Leave Type</label>
                <select
                  value={leaveType}
                  onChange={e => setLeaveType(e.target.value)}
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', fontWeight: '600' }}
                >
                  <option value="Casual Leave">Casual Leave</option>
                  <option value="Sick Leave">Sick Leave</option>
                  <option value="Earned Leave">Earned Leave</option>
                  <option value="Duty / Field Work">Duty / Field Work</option>
                </select>
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Start Date</label>
                <input
                  type="date"
                  value={startDate}
                  onChange={e => setStartDate(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>End Date</label>
                <input
                  type="date"
                  value={endDate}
                  onChange={e => setEndDate(e.target.value)}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>

              <div>
                <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Total Days</label>
                <input
                  type="number"
                  min="1"
                  max="30"
                  value={totalDays}
                  onChange={e => setTotalDays(Number(e.target.value))}
                  required
                  style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box' }}
                />
              </div>
            </div>

            <div>
              <label style={{ fontSize: '12px', fontWeight: '700', color: '#334155', display: 'block', marginBottom: '6px' }}>Reason for Leave</label>
              <textarea
                value={reason}
                onChange={e => setReason(e.target.value)}
                placeholder="Specify your reason for leave..."
                required
                rows={3}
                style={{ width: '100%', padding: '10px 12px', borderRadius: '8px', border: '1px solid #CBD5E1', fontSize: '14px', boxSizing: 'border-box', fontFamily: 'inherit' }}
              />
            </div>

            <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
              <button
                type="submit"
                style={{
                  background: 'linear-gradient(135deg, #752E3F 0%, #521E2A 100%)',
                  color: '#ffffff',
                  border: 'none',
                  padding: '12px 24px',
                  borderRadius: '8px',
                  cursor: 'pointer',
                  fontWeight: '800',
                  fontSize: '13px',
                  boxShadow: '0 4px 12px rgba(117, 46, 63, 0.25)'
                }}
              >
                SUBMIT LEAVE APPLICATION
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Main Table Container */}
      <div style={{
        backgroundColor: '#ffffff',
        padding: '28px',
        borderRadius: '14px',
        boxShadow: '0 4px 20px rgba(0,0,0,0.04)',
        border: '1px solid #E2E8F0'
      }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px' }}>
          <div>
            <h3 style={{ margin: 0, color: '#752E3F', fontSize: '18px', fontWeight: '800' }}>
              {isManager ? `Employee Leave Requests & Approval Desk (${displayRequests.length})` : `My Leave Applications (${displayRequests.length})`}
            </h3>
            <p style={{ margin: '4px 0 0 0', fontSize: '13px', color: '#64748B' }}>
              {isManager ? 'Review and approve employee leave applications' : 'Track your submitted leave application statuses'}
            </p>
          </div>
          <button
            onClick={fetchLeaveRequests}
            style={{
              background: 'linear-gradient(135deg, #752E3F 0%, #521E2A 100%)',
              color: '#fff',
              border: 'none',
              padding: '10px 20px',
              borderRadius: '8px',
              fontWeight: '700',
              cursor: 'pointer',
              fontSize: '13px',
              boxShadow: '0 2px 8px rgba(117, 46, 63, 0.25)',
              transition: 'all 0.2s ease'
            }}
          >
            🔄 SYNC LEAVE REQUESTS
          </button>
        </div>

        {displayRequests.length === 0 ? (
          <p style={{ color: '#94A3B8', fontStyle: 'italic', padding: '36px 0', textAlign: 'center', fontSize: '14px' }}>No leave requests found.</p>
        ) : (
          <table style={{ width: '100%', borderCollapse: 'separate', borderSpacing: '0', fontSize: '14px' }}>
            <thead>
              <tr style={{ background: 'linear-gradient(90deg, #752E3F 0%, #59212F 100%)', color: '#fff', textAlign: 'left' }}>
                <th style={{ padding: '14px 16px', borderRadius: '8px 0 0 0', fontWeight: '700' }}>Request ID</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Employee</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Leave Type</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Date Range</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Days</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Reason</th>
                <th style={{ padding: '14px 16px', fontWeight: '700' }}>Status</th>
                <th style={{ padding: '14px 16px', borderRadius: '0 8px 0 0', fontWeight: '700' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {displayRequests.map((req, i) => (
                <tr key={req.id} style={{
                  backgroundColor: i % 2 === 0 ? '#F8FAFC' : '#ffffff',
                  borderBottom: '1px solid #E2E8F0'
                }}>
                  <td style={{ padding: '14px 16px', fontWeight: '700', color: '#752E3F' }}>{req.id}</td>
                  <td style={{ padding: '14px 16px', fontWeight: '600', color: '#0F172A' }}>{req.name} ({req.empId})</td>
                  <td style={{ padding: '14px 16px', color: '#475569' }}>{req.type}</td>
                  <td style={{ padding: '14px 16px', color: '#334155' }}>{req.dates}</td>
                  <td style={{ padding: '14px 16px', fontWeight: '600' }}>{req.days} Day(s)</td>
                  <td style={{ padding: '14px 16px', color: '#64748B', maxWidth: '200px' }}>{req.reason}</td>
                  <td style={{ padding: '14px 16px' }}>
                    <span style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: '6px',
                      backgroundColor: req.status === 'Approved' ? '#ECFDF5' : req.status === 'Rejected' ? '#FEF2F2' : '#FFFBEB',
                      color: req.status === 'Approved' ? '#059669' : req.status === 'Rejected' ? '#DC2626' : '#D97706',
                      padding: '6px 14px',
                      borderRadius: '20px',
                      fontSize: '12px',
                      fontWeight: '800',
                      whiteSpace: 'nowrap',
                      border: `1px solid ${req.status === 'Approved' ? '#A7F3D0' : req.status === 'Rejected' ? '#FECACA' : '#FDE68A'}`
                    }}>
                      <span style={{ fontSize: '9px' }}>●</span>
                      {req.status}
                    </span>
                  </td>
                  <td style={{ padding: '14px 16px' }}>
                    {isManager && req.status === 'Pending' ? (
                      <div style={{ display: 'flex', gap: '8px' }}>
                        <button
                          onClick={() => handleStatusChange(req.id, 'Approved', req.name)}
                          style={{
                            backgroundColor: '#059669',
                            color: '#fff',
                            border: 'none',
                            padding: '7px 14px',
                            borderRadius: '6px',
                            fontWeight: '700',
                            cursor: 'pointer',
                            fontSize: '12px',
                            boxShadow: '0 2px 4px rgba(5, 150, 105, 0.2)'
                          }}
                        >
                          APPROVE
                        </button>
                        <button
                          onClick={() => handleStatusChange(req.id, 'Rejected', req.name)}
                          style={{
                            backgroundColor: '#DC2626',
                            color: '#fff',
                            border: 'none',
                            padding: '7px 14px',
                            borderRadius: '6px',
                            fontWeight: '700',
                            cursor: 'pointer',
                            fontSize: '12px',
                            boxShadow: '0 2px 4px rgba(220, 38, 38, 0.2)'
                          }}
                        >
                          REJECT
                        </button>
                      </div>
                    ) : (
                      <span style={{ color: '#94A3B8', fontStyle: 'italic', fontSize: '13px' }}>
                        {req.status === 'Pending' ? 'Awaiting Manager Review' : 'Completed'}
                      </span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
};

export default LeaveApprovals;
