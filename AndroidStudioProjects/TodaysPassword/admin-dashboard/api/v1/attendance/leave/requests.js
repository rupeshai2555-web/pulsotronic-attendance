const SUPABASE_URL = 'https://ztomipmmaksesxnhvalk.supabase.co';
const SUPABASE_KEY = 'sb_publishable_4ny537S5A1NIp2c_Hm80g_AHzcM...';

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS, PATCH');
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

      if (body.status && (body.id || body.RequestId)) {
        const leaveId = body.id || body.RequestId;
        const updateRes = await fetch(`${SUPABASE_URL}/rest/v1/LeaveRequests?RequestId=eq.${leaveId}`, {
          method: 'PATCH',
          headers: {
            'apikey': SUPABASE_KEY,
            'Authorization': `Bearer ${SUPABASE_KEY}`,
            'Content-Type': 'application/json',
            'Prefer': 'return=representation'
          },
          body: JSON.stringify({ Status: body.status })
        });
        const result = await updateRes.json();
        return res.status(200).json({ isSuccess: true, result });
      } else if (body.employeeId || body.EmployeeId) {
        const empId = body.employeeId || body.EmployeeId;
        const leaveType = body.leaveType || body.LeaveType || 'Casual Leave';
        const startDate = body.startDate || body.StartDate || new Date().toISOString().slice(0, 10);
        const endDate = body.endDate || body.EndDate || new Date().toISOString().slice(0, 10);
        const totalDays = body.totalDays || body.TotalDays || 1;
        const reason = body.reason || body.Reason || '';
        const reqId = body.id || body.Id || `LR-${Math.floor(10000 + Math.random() * 90000)}`;

        const insertRes = await fetch(`${SUPABASE_URL}/rest/v1/LeaveRequests`, {
          method: 'POST',
          headers: {
            'apikey': SUPABASE_KEY,
            'Authorization': `Bearer ${SUPABASE_KEY}`,
            'Content-Type': 'application/json',
            'Prefer': 'return=representation'
          },
          body: JSON.stringify({
            RequestId: reqId,
            EmployeeId: empId,
            LeaveType: leaveType,
            StartDate: startDate,
            EndDate: endDate,
            TotalDays: totalDays,
            Reason: reason,
            Status: 'Pending'
          })
        });
        const result = await insertRes.json();
        return res.status(200).json({ isSuccess: true, result });
      }
    }

    const getRes = await fetch(`${SUPABASE_URL}/rest/v1/LeaveRequests?select=*`, {
      method: 'GET',
      headers: {
        'apikey': SUPABASE_KEY,
        'Authorization': `Bearer ${SUPABASE_KEY}`
      }
    });
    const rows = await getRes.json();

    const mapped = Array.isArray(rows) ? rows.map(r => ({
      id: r.RequestId || r.requestId || r.id,
      empId: r.EmployeeId || r.employeeId,
      name: r.EmployeeName || r.employeeName || r.EmployeeId || 'Employee',
      type: r.LeaveType || r.leaveType,
      dates: `${r.StartDate || r.startDate} to ${r.EndDate || r.endDate}`,
      days: r.TotalDays || r.totalDays || 1,
      reason: r.Reason || r.reason,
      status: r.Status || r.status || 'Pending'
    })) : [];

    return res.status(200).json(mapped);
  } catch (e) {
    return res.status(500).json({ error: e.message });
  }
}
