import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_leaves.json';

function getLeaves() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      return JSON.parse(data);
    }
  } catch (e) {}
  return [];
}

function saveLeaves(leaves) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(leaves, null, 2));
  } catch (e) {}
}

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let leaveRequests = getLeaves();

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

    if (body.status && body.id) {
      const idx = leaveRequests.findIndex(l => l.id === body.id);
      if (idx !== -1) {
        leaveRequests[idx].status = body.status;
        saveLeaves(leaveRequests);
      }
    } else if (body.employeeId) {
      leaveRequests.unshift({
        id: body.id || `LR-${Math.floor(10000 + Math.random() * 90000)}`,
        employeeId: body.employeeId,
        employeeName: body.employeeName || 'Employee',
        leaveType: body.leaveType || 'Casual Leave',
        startDate: body.startDate || '',
        endDate: body.endDate || '',
        totalDays: body.totalDays || 1,
        reason: body.reason || '',
        requestDate: new Date().toLocaleString(),
        status: 'Pending'
      });
      saveLeaves(leaveRequests);
    }
    return res.status(200).json({ isSuccess: true, received: body });
  }

  return res.status(200).json(leaveRequests);
}
