const SUPABASE_URL = 'https://ztomipmmaksesxnhvalk.supabase.co';
const SUPABASE_KEY = 'sb_publishable_4ny537S5A1NIp2c_Hm80g_AHzcM...';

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
      const rawTs = body.deviceTimestamp || body.DeviceTimestamp || new Date().toISOString();

      let validIsoTs;
      try {
        validIsoTs = new Date(rawTs.replace(' ', 'T')).toISOString();
      } catch (e) {
        validIsoTs = new Date().toISOString();
      }

      // Upsert Employee into Supabase Employees table to prevent FK constraint failure
      try {
        await fetch(`${SUPABASE_URL}/rest/v1/Employees`, {
          method: 'POST',
          headers: {
            'apikey': SUPABASE_KEY,
            'Authorization': `Bearer ${SUPABASE_KEY}`,
            'Content-Type': 'application/json',
            'Prefer': 'resolution=merge-duplicates'
          },
          body: JSON.stringify({
            EmployeeId: empId,
            Name: body.employeeName || empId,
            Email: `${empId.toLowerCase()}@pulsotronic.in`,
            Designation: 'Technical Engineer',
            IsActive: true
          })
        });
      } catch (e) {}

      // Insert Attendance Event into Supabase AttendanceEvents table
      await fetch(`${SUPABASE_URL}/rest/v1/AttendanceEvents`, {
        method: 'POST',
        headers: {
          'apikey': SUPABASE_KEY,
          'Authorization': `Bearer ${SUPABASE_KEY}`,
          'Content-Type': 'application/json',
          'Prefer': 'return=representation'
        },
        body: JSON.stringify({
          EventId: body.eventId || body.EventId || 'evt-' + Math.random(),
          EmployeeId: empId,
          DeviceId: body.deviceId || body.DeviceId || 'MOBILE',
          EventType: eventType,
          DeviceTimestamp: validIsoTs,
          Latitude: body.latitude || 18.5204,
          Longitude: body.longitude || 73.8567,
          GPSAccuracy: body.gpsAccuracy || 10.0,
          IsMockLocation: false,
          LocationVerified: true,
          SyncStatus: 'VERIFIED',
          IdempotencyKey: body.idempotencyKey || 'key-' + Math.random(),
          Remarks: 'Verified Cloud Attendance'
        })
      });

      return res.status(200).json({ isSuccess: true });
    }

    let events = [];
    try {
      const getRes = await fetch(`${SUPABASE_URL}/rest/v1/AttendanceEvents?select=*`, {
        method: 'GET',
        headers: {
          'apikey': SUPABASE_KEY,
          'Authorization': `Bearer ${SUPABASE_KEY}`
        }
      });
      const data = await getRes.json();
      if (Array.isArray(data)) events = data;
    } catch (e) {}

    const records = defaultEmployees.map(emp => {
      const empEvents = events
        .filter(e => (e.EmployeeId || e.employeeId) === emp.empId)
        .sort((a, b) => new Date(a.DeviceTimestamp || a.deviceTimestamp).getTime() - new Date(b.DeviceTimestamp || b.deviceTimestamp).getTime());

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
        const ts = ev.DeviceTimestamp || ev.deviceTimestamp;
        const timeMs = new Date(ts).getTime();
        const dateObj = new Date(ts);
        const timeStr = dateObj.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
        const evType = ev.EventType || ev.eventType;

        if (evType === 'PUNCH_IN') {
          if (firstIn === '--:--:--') firstIn = timeStr;
          activeIn = timeMs;
        } else if (evType === 'PUNCH_OUT') {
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
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
}
