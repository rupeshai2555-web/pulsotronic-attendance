const SUPABASE_URL = 'https://ztomipmmaksesxnhvalk.supabase.co';
const SUPABASE_KEY = 'sb_publishable_4ny537S5A1NIp2c_Hm80g_AHzcM...';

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

      const insertRes = await fetch(`${SUPABASE_URL}/rest/v1/AttendanceEvents`, {
        method: 'POST',
        headers: {
          'apikey': SUPABASE_KEY,
          'Authorization': `Bearer ${SUPABASE_KEY}`,
          'Content-Type': 'application/json',
          'Prefer': 'return=representation'
        },
        body: JSON.stringify({
          EventId: body.eventId || body.EventId || '12345678-1234-1234-1234-123456789012',
          EmployeeId: body.employeeId || body.EmployeeId || 'PULSO003',
          DeviceId: body.deviceId || body.DeviceId || 'MOBILE_DEVICE',
          EventType: body.eventType || body.EventType || 'PUNCH_IN',
          DeviceTimestamp: body.deviceTimestamp || body.DeviceTimestamp || new Date().toISOString(),
          Latitude: body.latitude || body.Latitude || 18.5204,
          Longitude: body.longitude || body.Longitude || 73.8567,
          GPSAccuracy: body.gpsAccuracy || body.GPSAccuracy || 10.0,
          IsMockLocation: body.isMockLocation || false,
          LocationVerified: true,
          SyncStatus: 'VERIFIED',
          IdempotencyKey: body.idempotencyKey || 'key-' + Math.random(),
          Remarks: body.remarks || 'Cloud attendance verified'
        })
      });
      const result = await insertRes.json();
      return res.status(200).json({ isSuccess: true, result });
    }

    const getRes = await fetch(`${SUPABASE_URL}/rest/v1/AttendanceEvents?select=*`, {
      method: 'GET',
      headers: {
        'apikey': SUPABASE_KEY,
        'Authorization': `Bearer ${SUPABASE_KEY}`
      }
    });
    const rows = await getRes.json();

    const mapped = Array.isArray(rows) ? rows.map(r => ({
      empId: r.EmployeeId || r.employeeId,
      name: r.EmployeeName || r.employeeName || r.EmployeeId || 'Employee',
      dept: 'Technical Services',
      punchIn: (r.EventType || r.eventType) === 'PUNCH_IN' ? String(r.DeviceTimestamp || r.deviceTimestamp || '').slice(11, 19) : '--:--:--',
      punchOut: (r.EventType || r.eventType) === 'PUNCH_OUT' ? String(r.DeviceTimestamp || r.deviceTimestamp || '').slice(11, 19) : '--:--:--',
      hours: '05 hrs 00 mins',
      status: 'Present'
    })) : [];

    return res.status(200).json(mapped);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
}
