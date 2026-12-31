import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_leaves_v7.json';

function getLeaves() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      const parsed = JSON.parse(data);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) {}

  return [
    { id: 'LR-2001', employeeId: 'PULSO002', employeeName: 'Mangesh Olokar', leaveType: 'Casual Leave', startDate: '10/12/2026', endDate: '12/12/2026', totalDays: 2, reason: 'Personal work & travel', status: 'Pending' },
    { id: 'LR-57425', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Casual Leave', startDate: '18/12/2026', endDate: '22/12/2026', totalDays: 1, reason: 'gvuhibjiponoik', status: 'Approved' },
    { id: 'LR-9921', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Sick Leave', startDate: '23/01/2027', endDate: '27/01/2027', totalDays: 1, reason: 'dsssdfsfsgsfgefgpjpepfgjbmpekgbmke', status: 'Approved' },
    { id: 'LR-1002', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', leaveType: 'Casual Leave', startDate: '17/12/2026', endDate: '18/12/2026', totalDays: 1, reason: 'picnic', status: 'Approved' },
    { id: 'LR-1003', employeeId: 'PULSO004', employeeName: 'Rupesh Naik', type: 'Duty / Field Work', startDate: '02/12/2026', endDate: '04/12/2026', totalDays: 2, reason: 'kdjfnsdf', status: 'Approved' }
  ];
}

function saveLeaves(leaves) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(leaves, null, 2));
  } catch (e) {}
}

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS, PATCH');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, apikey, Authorization');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let leaveRequests = getLeaves();

  try {
    if (req.method === 'POST') {
      let body = req.body;
      if (!body || Object.keys(body).length === 0) {
        body = await new Promise((resolve) => {
          let data = '';
          req.on('data', chunk => { data += chunk; });
          req.on('end', () => {
            try { resolve(JSON.parse(data)); } catch (e) { resolve({}); }
          });
        });
      }

      if (body.status && (body.id || body.RequestId)) {
        const leaveId = body.id || body.RequestId;
        const idx = leaveRequests.findIndex(l => l.id === leaveId);
        if (idx !== -1) {
          leaveRequests[idx].status = body.status;
          saveLeaves(leaveRequests);
        }
      } else if (body.employeeId || body.EmployeeId) {
        const empId = body.employeeId || body.EmployeeId;
        const leaveType = body.leaveType || body.LeaveType || 'Casual Leave';
        const startDate = body.startDate || body.StartDate || '';
        const endDate = body.endDate || body.EndDate || '';
        const totalDays = body.totalDays || body.TotalDays || 1;
        const reason = body.reason || body.Reason || '';
        const reqId = body.id || body.Id || `LR-${Math.floor(10000 + Math.random() * 90000)}`;

        leaveRequests.unshift({
          id: reqId,
          employeeId: empId,
          employeeName: body.employeeName || 'Rupesh Naik',
          leaveType: leaveType,
          startDate: startDate,
          endDate: endDate,
          totalDays: totalDays,
          reason: reason,
          status: 'Pending'
        });
        saveLeaves(leaveRequests);
      }
      return res.status(200).json({ isSuccess: true, leaveRequests });
    }
  } catch (e) {
    // ignore
  }

  const formatted = leaveRequests.map(r => ({
    id: r.id,
    employeeId: r.employeeId || r.empId,
    employeeName: r.employeeName || r.name,
    leaveType: r.leaveType || r.type,
    startDate: r.startDate || (r.dates ? r.dates.split(' to ')[0] : ''),
    endDate: r.endDate || (r.dates ? r.dates.split(' to ')[1] : ''),
    totalDays: r.totalDays || r.days || 1,
    reason: r.reason,
    status: r.status,
    empId: r.employeeId || r.empId,
    name: r.employeeName || r.name,
    type: r.leaveType || r.type,
    dates: `${r.startDate || ''} to ${r.endDate || ''}`,
    days: r.totalDays || r.days || 1
  }));

  return res.status(200).json(formatted);
}
