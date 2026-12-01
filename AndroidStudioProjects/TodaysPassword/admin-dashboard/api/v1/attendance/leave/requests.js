import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_leaves.json';

function getLeaves() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      return JSON.parse(data);
    }
  } catch (e) {}

  return [
    { id: 'LR-49102', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Earned Leave', startDate: '07/12/2026', endDate: '09/12/2026', totalDays: 2, reason: 'family function', requestDate: '27/11/2026 13:44', status: 'Pending' },
    { id: 'LR-88215', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Sick Leave', startDate: '22/12/2026', endDate: '28/12/2026', totalDays: 6, reason: 'trip', requestDate: '30/11/2026 17:12', status: 'Pending' }
  ];
}

function saveLeaves(leaves) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(leaves, null, 2));
  } catch (e) {}
}

export default function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let leaveRequests = getLeaves();

  if (req.method === 'POST' || (req.url && req.url.includes('apply'))) {
    const newLeave = req.body || {};
    if (newLeave.status) {
      const idx = leaveRequests.findIndex(l => l.id === newLeave.id);
      if (idx !== -1) {
        leaveRequests[idx].status = newLeave.status;
        saveLeaves(leaveRequests);
      }
    } else if (newLeave.employeeId) {
      leaveRequests.unshift({
        id: newLeave.id || `LR-${Math.floor(10000 + Math.random() * 90000)}`,
        employeeId: newLeave.employeeId,
        employeeName: newLeave.employeeName || 'Rupesh Naik',
        leaveType: newLeave.leaveType || 'Casual Leave',
        startDate: newLeave.startDate,
        endDate: newLeave.endDate,
        totalDays: newLeave.totalDays || 1,
        reason: newLeave.reason || '',
        requestDate: new Date().toLocaleString(),
        status: 'Pending'
      });
      saveLeaves(leaveRequests);
    }
    return res.status(200).json({ isSuccess: true });
  }

  return res.status(200).json(leaveRequests);
}
