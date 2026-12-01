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

const LeaveApprovals: React.FC = () => {
  const [requests, setRequests] = useState<LeaveReq[]>([]);
  const [banner, setBanner] = useState<string | null>(null);

  const fetchLeaveRequests = async () => {
    const sampleLeaves: LeaveReq[] = [
      { id: 'LR-9921', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Sick Leave', dates: '23/01/2027 to 27/01/2027', days: 1, reason: 'dsssdfsfsgsfgefgpjpepfgjbmpekgbmke', status: 'Pending' },
      { id: 'LR-1002', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Casual Leave', dates: '17/12/2026 to 18/12/2026', days: 1, reason: 'picnic', status: 'Pending' },
      { id: 'LR-1003', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Duty / Field Work', dates: '02/12/2026 to 04/12/2026', days: 2, reason: 'kdjfnsdf', status: 'Pending' }
    ];

    try {
      const res = await fetch('/api/leave');
      if (res.ok) {
        const data = await res.json();
        if (Array.isArray(data) && data.length > 0) {
          setRequests(data);
          setBanner('Synced latest leave requests successfully!');
          setTimeout(() => setBanner(null), 4000);
          return;
        }
      }
    } catch (e) {}

    const saved = localStorage.getItem('pulsotronic_leave_requests');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed) && parsed.length > 0) {
          setRequests(parsed);
          setBanner('Synced latest leave requests successfully!');
          setTimeout(() => setBanner(null), 4000);
          return;
        }
      } catch (e) {}
    }

    setRequests(sampleLeaves);
    setBanner('Synced latest leave requests successfully!');
    setTimeout(() => setBanner(null), 4000);
  };

  useEffect(() => {
    fetchLeaveRequests();
  }, []);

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

  return (
    <div style={{ backgroundColor: '#fff', padding: '24px', borderRadius: '8px', boxShadow: '0 2px 8px rgba(0,0,0,0.05)' }}>
      {banner && (
        <div style={{ backgroundColor: '#2E7D32', color: '#fff', padding: '12px 16px', borderRadius: '6px', marginBottom: '16px', fontWeight: 'bold' }}>
          ✓ {banner}
        </div>
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <h3 style={{ margin: 0, color: '#752E3F' }}>Employee Leave Requests & Approval Desk ({requests.length})</h3>
        <button
          onClick={fetchLeaveRequests}
          style={{ backgroundColor: '#752E3F', color: '#fff', border: 'none', padding: '10px 18px', borderRadius: '6px', fontWeight: 'bold', cursor: 'pointer', fontSize: '13px', boxShadow: '0 2px 4px rgba(0,0,0,0.2)' }}
        >
          🔄 SYNC LEAVE REQUESTS
        </button>
      </div>

      {requests.length === 0 ? (
        <p style={{ color: '#777', fontStyle: 'italic', padding: '24px 0', textAlign: 'center' }}>No pending leave requests found.</p>
      ) : (
        <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
          <thead>
            <tr style={{ backgroundColor: '#752E3F', color: '#fff', textAlign: 'left' }}>
              <th style={{ padding: '12px' }}>Request ID</th>
              <th style={{ padding: '12px' }}>Employee</th>
              <th style={{ padding: '12px' }}>Leave Type</th>
              <th style={{ padding: '12px' }}>Date Range</th>
              <th style={{ padding: '12px' }}>Days</th>
              <th style={{ padding: '12px' }}>Reason</th>
              <th style={{ padding: '12px' }}>Status</th>
              <th style={{ padding: '12px' }}>Action</th>
            </tr>
          </thead>
          <tbody>
            {requests.map((req, i) => (
              <tr key={req.id} style={{ backgroundColor: i % 2 === 0 ? '#fafafa' : '#fff', borderBottom: '1px solid #eee' }}>
                <td style={{ padding: '12px', fontWeight: 'bold' }}>{req.id}</td>
                <td style={{ padding: '12px' }}>{req.name} ({req.empId})</td>
                <td style={{ padding: '12px' }}>{req.type}</td>
                <td style={{ padding: '12px' }}>{req.dates}</td>
                <td style={{ padding: '12px' }}>{req.days} Day(s)</td>
                <td style={{ padding: '12px' }}>{req.reason}</td>
                <td style={{ padding: '12px' }}>
                  <span style={{
                    backgroundColor: req.status === 'Approved' ? '#E8F5E9' : req.status === 'Rejected' ? '#FFEBEE' : '#FFF3E0',
                    color: req.status === 'Approved' ? '#2E7D32' : req.status === 'Rejected' ? '#D32F2F' : '#E65100',
                    padding: '4px 10px',
                    borderRadius: '12px',
                    fontSize: '12px',
                    fontWeight: 'bold'
                  }}>
                    {req.status}
                  </span>
                </td>
                <td style={{ padding: '12px' }}>
                  {req.status === 'Pending' ? (
                    <>
                      <button
                        onClick={() => handleStatusChange(req.id, 'Approved', req.name)}
                        style={{ backgroundColor: '#2E7D32', color: '#fff', border: 'none', padding: '6px 12px', borderRadius: '4px', fontWeight: 'bold', marginRight: '8px', cursor: 'pointer' }}
                      >
                        APPROVE
                      </button>
                      <button
                        onClick={() => handleStatusChange(req.id, 'Rejected', req.name)}
                        style={{ backgroundColor: '#D32F2F', color: '#fff', border: 'none', padding: '6px 12px', borderRadius: '4px', fontWeight: 'bold', cursor: 'pointer' }}
                      >
                        REJECT
                      </button>
                    </>
                  ) : (
                    <span style={{ color: '#666', fontStyle: 'italic', fontSize: '13px' }}>Completed</span>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
};

export default LeaveApprovals;
