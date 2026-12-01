let leaveRequests = [
  { id: 'LR-49102', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Earned Leave', startDate: '07/12/2026', endDate: '09/12/2026', totalDays: 2, reason: 'family function', requestDate: '27/11/2026 13:44', status: 'Pending' }
];

export default function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }
  if (req.method === 'POST' || req.url.includes('apply')) {
    const newLeave = req.body || {};
    if (newLeave.status) {
      const idx = leaveRequests.findIndex(l => l.id === newLeave.id);
      if (idx !== -1) {
        leaveRequests[idx].status = newLeave.status;
      }
    } else if (newLeave.employeeId) {
      leaveRequests.unshift({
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
    return res.status(200).json({ isSuccess: true });
  }
  return res.status(200).json(leaveRequests);
}
