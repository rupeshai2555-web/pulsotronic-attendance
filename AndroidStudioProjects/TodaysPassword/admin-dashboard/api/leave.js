import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_leaves_v5.json';

function getLeaves() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      const parsed = JSON.parse(data);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) {}

  const defaults = [
    { id: 'LR-9921', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Sick Leave', dates: '23/01/2027 to 27/01/2027', days: 1, reason: 'dsssdfsfsgsfgefgpjpepfgjbmpekgbmke', status: 'Pending' },
    { id: 'LR-1002', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Casual Leave', dates: '17/12/2026 to 18/12/2026', days: 1, reason: 'picnic', status: 'Pending' },
    { id: 'LR-1003', empId: 'PULSO004', name: 'Rupesh Naik', type: 'Duty / Field Work', dates: '02/12/2026 to 04/12/2026', days: 2, reason: 'kdjfnsdf', status: 'Pending' }
  ];
  saveLeaves(defaults);
  return defaults;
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
          empId: empId,
          name: body.employeeName || 'Rupesh Naik',
          type: leaveType,
          dates: `${startDate} to ${endDate}`,
          days: totalDays,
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

  return res.status(200).json(leaveRequests);
}
