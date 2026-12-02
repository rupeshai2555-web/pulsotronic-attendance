import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_attendance_v2.json';

function getPunches() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      const parsed = JSON.parse(data);
      if (Array.isArray(parsed)) return parsed;
    }
  } catch (e) {}
  return [];
}

function savePunches(punches) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(punches, null, 2));
  } catch (e) {}
}

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, apikey, Authorization');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let punches = getPunches();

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

    const empId = body.employeeId || body.EmployeeId || 'PULSO003';
    const eventType = body.eventType || body.EventType || 'PUNCH_IN';
    const timeStr = String(body.deviceTimestamp || new Date()).slice(11, 19);

    let existing = punches.find(p => p.empId === empId);
    if (existing) {
      if (eventType === 'PUNCH_OUT') {
        existing.punchOut = timeStr;
      } else {
        existing.punchIn = timeStr;
      }
      existing.status = 'Present';
    } else {
      punches.unshift({
        empId: empId,
        name: body.employeeName || empId,
        dept: 'Technical Services',
        punchIn: eventType === 'PUNCH_IN' ? timeStr : '09:00:00 AM',
        punchOut: eventType === 'PUNCH_OUT' ? timeStr : '--:--:--',
        hours: '04 hrs 30 mins',
        status: 'Present'
      });
    }
    savePunches(punches);
    return res.status(200).json({ isSuccess: true, punches });
  }

  return res.status(200).json(punches);
}
