let attendanceEvents = [];

export default function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }
  if (req.method === 'POST' || req.url.includes('punch-in')) {
    const punch = req.body || {};
    attendanceEvents.unshift({ ...punch, eventType: punch.eventType || 'PUNCH_IN' });
    return res.status(200).json({ isSuccess: true });
  }
  return res.status(200).json(attendanceEvents);
}
