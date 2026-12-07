import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_attendance_v7.json';

function getEvents() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      const parsed = JSON.parse(data);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) {}

  return [
    { empId: 'PULSO004', eventType: 'PUNCH_IN', timestamp: '2026-12-07T22:40:25.000Z' },
    { empId: 'PULSO004', eventType: 'PUNCH_OUT', timestamp: '2026-12-07T23:20:24.000Z' }
  ];
}

function saveEvents(events) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(events, null, 2));
  } catch (e) {}
}

const defaultEmployees = [
  { empId: 'PULSO001', name: 'Swapnil Kamthe', dept: 'Management' },
  { empId: 'PULSO002', name: 'Mangesh Olokar', dept: 'Production & Service' },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', dept: 'Technical Services' },
  { empId: 'PULSO004', name: 'Rupesh Naik', dept: 'Technical Services & Management' },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', dept: 'Design Department' },
  { empId: 'PULSO006', name: 'Amol Suravade', dept: 'Technical Services' },
  { empId: 'PULSO007', name: 'Akshay', dept: 'Technical Services' },
  { empId: 'PULSO008', name: 'Sumit', dept: 'Technical Services' },
  { empId: 'PULSO009', name: 'Monal Patil', dept: 'Sales & Service' }
];

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, apikey, Authorization');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let events = getEvents();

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

      const empId = body.employeeId || body.EmployeeId || 'PULSO004';
      const eventType = body.eventType || body.EventType || 'PUNCH_IN';
      const timestamp = body.deviceTimestamp || body.DeviceTimestamp || new Date().toISOString();

      events.unshift({
        empId,
        eventType,
        timestamp
      });
      saveEvents(events);
      return res.status(200).json({ isSuccess: true, events });
    }
  } catch (e) {
    // ignore
  }

  const records = defaultEmployees.map(emp => {
    const empEvents = events
      .filter(e => e.empId === emp.empId)
      .sort((a, b) => new Date(a.timestamp).getTime() - new Date(b.timestamp).getTime());

    if (empEvents.length === 0) {
      return {
        empId: emp.empId,
        name: emp.name,
        dept: emp.dept,
        punchIn: '--:--:--',
        punchOut: '--:--:--',
        hours: '00 hrs 00 mins',
        status: 'Absent'
      };
    }

    let totalMs = 0;
    let firstIn = '--:--:--';
    let lastOut = '--:--:--';
    let activeIn = null;

    empEvents.forEach(ev => {
      const timeMs = new Date(ev.timestamp).getTime();
      const dateObj = new Date(ev.timestamp);
      const timeStr = String(dateObj.getUTCHours()).padStart(2, '0') + ':' + String(dateObj.getUTCMinutes()).padStart(2, '0') + ':' + String(dateObj.getUTCSeconds()).padStart(2, '0');

      if (ev.eventType === 'PUNCH_IN') {
        if (firstIn === '--:--:--') firstIn = timeStr;
        activeIn = timeMs;
      } else if (ev.eventType === 'PUNCH_OUT') {
        lastOut = timeStr;
        if (activeIn !== null) {
          totalMs += Math.max(0, timeMs - activeIn);
          activeIn = null;
        }
      }
    });

    if (activeIn !== null) {
      totalMs += Math.max(0, Date.now() - activeIn);
      lastOut = 'Working / Active';
    }

    const hrs = Math.floor(totalMs / (1000 * 60 * 60));
    const mins = Math.floor((totalMs / (1000 * 60)) % 60);
    const hoursStr = `${hrs.toString().padStart(2, '0')} hrs ${mins.toString().padStart(2, '0')} mins`;

    return {
      empId: emp.empId,
      name: emp.name,
      dept: emp.dept,
      punchIn: firstIn,
      punchOut: lastOut,
      hours: hoursStr,
      status: 'Present'
    };
  });

  return res.status(200).json(records);
}
