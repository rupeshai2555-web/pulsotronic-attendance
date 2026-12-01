import React, { useState } from 'react';

const GeofenceConfig: React.FC = () => {
  const [officeName, setOfficeName] = useState('Pulsotronic India Technology LLP, Pune');
  const [lat, setLat] = useState('18.5204');
  const [lng, setLng] = useState('73.8567');
  const [radius, setRadius] = useState('150');
  const [accuracy, setAccuracy] = useState('50');
  const [banner, setBanner] = useState<string | null>(null);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    setBanner(`Geofence configuration for ${officeName} saved! (Lat: ${lat}, Lng: ${lng}, Radius: ${radius}m)`);
    setTimeout(() => setBanner(null), 4000);
  };

  return (
    <div style={{ backgroundColor: '#fff', padding: '24px', borderRadius: '8px', maxWidth: '700px', boxShadow: '0 2px 8px rgba(0,0,0,0.05)' }}>
      {banner && (
        <div style={{ backgroundColor: '#2E7D32', color: '#fff', padding: '12px 16px', borderRadius: '6px', marginBottom: '16px', fontWeight: 'bold' }}>
          ✓ {banner}
        </div>
      )}

      <h3 style={{ margin: '0 0 16px 0', color: '#752E3F' }}>Office Geofence & GPS Verification Settings</h3>
      <p style={{ fontSize: '13px', color: '#666', marginBottom: '20px' }}>
        Configure the authoritative Pulsotronic office GPS coordinates and geofence radius. PUNCH IN / OUT will be strictly validated against these settings.
      </p>

      <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: '16px' }}>
        <div>
          <label style={{ display: 'block', fontSize: '13px', fontWeight: 'bold', marginBottom: '4px' }}>Office Name</label>
          <input type="text" value={officeName} onChange={(e) => setOfficeName(e.target.value)} style={{ width: '100%', padding: '10px', borderRadius: '4px', border: '1px solid #ccc' }} />
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
          <div>
            <label style={{ display: 'block', fontSize: '13px', fontWeight: 'bold', marginBottom: '4px' }}>Latitude</label>
            <input type="text" value={lat} onChange={(e) => setLat(e.target.value)} style={{ width: '100%', padding: '10px', borderRadius: '4px', border: '1px solid #ccc' }} />
          </div>
          <div>
            <label style={{ display: 'block', fontSize: '13px', fontWeight: 'bold', marginBottom: '4px' }}>Longitude</label>
            <input type="text" value={lng} onChange={(e) => setLng(e.target.value)} style={{ width: '100%', padding: '10px', borderRadius: '4px', border: '1px solid #ccc' }} />
          </div>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
          <div>
            <label style={{ display: 'block', fontSize: '13px', fontWeight: 'bold', marginBottom: '4px' }}>Allowed Radius (Metres)</label>
            <input type="text" value={radius} onChange={(e) => setRadius(e.target.value)} style={{ width: '100%', padding: '10px', borderRadius: '4px', border: '1px solid #ccc' }} />
          </div>
          <div>
            <label style={{ display: 'block', fontSize: '13px', fontWeight: 'bold', marginBottom: '4px' }}>Target GPS Accuracy (Metres)</label>
            <input type="text" value={accuracy} onChange={(e) => setAccuracy(e.target.value)} style={{ width: '100%', padding: '10px', borderRadius: '4px', border: '1px solid #ccc' }} />
          </div>
        </div>

        <button type="submit" style={{ backgroundColor: '#752E3F', color: '#fff', padding: '12px', border: 'none', borderRadius: '6px', fontWeight: 'bold', cursor: 'pointer', marginTop: '12px' }}>
          SAVE GEOFENCE CONFIGURATION
        </button>
      </form>
    </div>
  );
};

export default GeofenceConfig;
