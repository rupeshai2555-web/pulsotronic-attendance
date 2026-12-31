import React, { useState } from 'react';

interface Employee {
  empId: string;
  name: string;
  email: string;
  dept: string;
  designation: string;
  device: string;
  password?: string;
  role: 'Employee' | 'Manager';
  active: boolean;
}

const initialDefaultList: Employee[] = [
  { empId: 'PULSO001', name: 'Swapnil Kamthe', email: 'sk@pulsotronic.co.in', dept: 'Management', designation: 'Managing Partner', device: 'Bound (Pixel 7)', password: 'pulso001', role: 'Manager', active: true },
  { empId: 'PULSO002', name: 'Mangesh Olokar', email: 'mo@pulsotronic.co.in', dept: 'Production & Service', designation: 'Production & Service Manager', device: 'Bound (Samsung A54)', password: 'pulso002', role: 'Employee', active: true },
  { empId: 'PULSO003', name: 'Magesh Karunakaran', email: 'magesh.k@pulsotronic.in', dept: 'Sales & Service', designation: 'Sales and Service Manager South Region', device: 'Bound (OnePlus 11)', password: 'pulso003', role: 'Manager', active: true },
  { empId: 'PULSO004', name: 'Rupesh Naik', email: 'rupesh.naik@pulsotronic.in', dept: 'Technical Services & Management', designation: 'Technical Lead & Manager', device: 'Bound (Galaxy S23)', password: 'pulso004', role: 'Manager', active: true },
  { empId: 'PULSO005', name: 'Siddhhesh Jadhav', email: 'Project1@pulsotronic.co.in', dept: 'Design Department', designation: 'Sr Design and Project Engineer', device: 'Bound (Redmi Note 12)', password: 'pulso005', role: 'Employee', active: true },
  { empId: 'PULSO006', name: 'Amol Suravade', email: 'amol.suravade@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso006', role: 'Employee', active: true },
  { empId: 'PULSO007', name: 'Akshay', email: 'akshay@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso007', role: 'Employee', active: true },
  { empId: 'PULSO008', name: 'Sumit', email: 'sumit@pulsotronic.co.in', dept: 'Technical Services', designation: 'Field Service Engineer', device: 'Unbound', password: 'pulso008', role: 'Employee', active: true },
  { empId: 'PULSO009', name: 'Monal Patil', email: 'West1@pulsotronic.co.in', dept: 'Sales & Service', designation: 'Sr Sales and Application Engineer', device: 'Unbound', password: 'pulso009', role: 'Employee', active: true }
];

const EmployeeManagement: React.FC = () => {
  const [employees, setEmployees] = useState<Employee[]>(() => {
    const saved = localStorage.getItem('pulsotronic_employees');
    if (saved) {
      try {
        return JSON.parse(saved);
      } catch (e) {}
    }
    return initialDefaultList;
  });

  const saveEmployeesList = (newEmployees: Employee[]) => {
    setEmployees(newEmployees);
    localStorage.setItem('pulsotronic_employees', JSON.stringify(newEmployees));
  };

  const [showAddModal, setShowAddModal] = useState(false);
  const [editingEmp, setEditingEmp] = useState<Employee | null>(null);
  const [messageBanner, setMessageBanner] = useState<string | null>(null);

  const [empId, setEmpId] = useState('PULSO121');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [dept, setDept] = useState('Technical Services');
  const [designation, setDesignation] = useState('Field Service Engineer');
  const [password, setPassword] = useState('password123');
  const [role, setRole] = useState<'Employee' | 'Manager'>('Employee');

  const showNotification = (msg: string) => {
    setMessageBanner(msg);
    setTimeout(() => setMessageBanner(null), 4000);
  };

  const syncServer = (emp: Employee) => {
    fetch('/api/employees/update', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(emp)
    }).catch(err => console.error('Sync error:', err));
  };

  const handleAddEmployee = (e: React.FormEvent) => {
    e.preventDefault();
    if (!empId || !name) return;
    const newEmp: Employee = {
      empId,
      name,
      email: email || `${name.toLowerCase().replace(/\s+/g, '.')}@pulsotronic.in`,
      dept,
      designation,
      device: 'Unbound',
      password,
      role,
      active: true
    };
    const newList = [newEmp, ...employees];
    saveEmployeesList(newList);

    // Save password for login
    try {
      const customPassMap = JSON.parse(localStorage.getItem('pulsotronic_custom_passwords') || '{}');
      customPassMap[empId] = password;
      localStorage.setItem('pulsotronic_custom_passwords', JSON.stringify(customPassMap));
    } catch (err) {}

    syncServer(newEmp);
    setShowAddModal(false);
    showNotification(`Successfully created new employee ${name} (${empId})!`);
  };

  const handleEditEmployee = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editingEmp) return;
    const updatedEmp: Employee = {
      ...editingEmp,
      name,
      email,
      dept,
      designation,
      password,
      role
    };
    const newList = employees.map(emp => emp.empId === editingEmp.empId ? updatedEmp : emp);
    saveEmployeesList(newList);

    // Save updated password for login
    try {
      const customPassMap = JSON.parse(localStorage.getItem('pulsotronic_custom_passwords') || '{}');
      customPassMap[editingEmp.empId] = password;
      localStorage.setItem('pulsotronic_custom_passwords', JSON.stringify(customPassMap));
    } catch (err) {}

    syncServer(updatedEmp);
    setEditingEmp(null);
    showNotification(`Updated employee details & password for ${name} (${editingEmp.empId})!`);
  };

  const handleResetDevice = (emp: Employee) => {
    saveEmployeesList(employees.map(e => e.empId === emp.empId ? { ...e, device: 'Unbound' } : e));
    showNotification(`Reset single-device hardware binding for ${emp.name} (${emp.empId}). Device is now Unbound.`);
  };

  const openEditModal = (emp: Employee) => {
    setEditingEmp(emp);
    setName(emp.name);
    setEmail(emp.email);
    setDept(emp.dept);
    setDesignation(emp.designation);

    // Get current password
    try {
      const customPassMap = JSON.parse(localStorage.getItem('pulsotronic_custom_passwords') || '{}');
      setPassword(customPassMap[emp.empId] || emp.password || emp.empId.toLowerCase());
    } catch (e) {
      setPassword(emp.password || emp.empId.toLowerCase());
    }

    setRole(emp.role);
  };

  return (
    <div style={{ backgroundColor: '#fff', padding: '24px', borderRadius: '8px', boxShadow: '0 2px 8px rgba(0,0,0,0.05)' }}>
      {messageBanner && (
        <div style={{ backgroundColor: '#2E7D32', color: '#fff', padding: '12px 16px', borderRadius: '6px', marginBottom: '16px', fontWeight: 'bold' }}>
          ✓ {messageBanner}
        </div>
      )}

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <h3 style={{ margin: 0, color: '#752E3F' }}>Employee Master Management ({employees.length})</h3>
        <button
          onClick={() => {
            setEmpId(`PULSO1${Math.floor(10 + Math.random() * 90)}`);
            setName('');
            setEmail('');
            setPassword('password123');
            setShowAddModal(true);
          }}
          style={{ backgroundColor: '#752E3F', color: '#fff', border: 'none', padding: '10px 16px', borderRadius: '6px', fontWeight: 'bold', cursor: 'pointer' }}
        >
          + ADD NEW EMPLOYEE
        </button>
      </div>

      <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '14px' }}>
        <thead>
          <tr style={{ backgroundColor: '#752E3F', color: '#fff', textAlign: 'left' }}>
            <th style={{ padding: '12px' }}>Emp ID</th>
            <th style={{ padding: '12px' }}>Full Name</th>
            <th style={{ padding: '12px' }}>Email</th>
            <th style={{ padding: '12px' }}>Department</th>
            <th style={{ padding: '12px' }}>Designation</th>
            <th style={{ padding: '12px' }}>Role</th>
            <th style={{ padding: '12px' }}>Device Status</th>
            <th style={{ padding: '12px' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {employees.map((emp, i) => (
            <tr key={emp.empId} style={{ backgroundColor: i % 2 === 0 ? '#fafafa' : '#fff', borderBottom: '1px solid #eee' }}>
              <td style={{ padding: '12px', fontWeight: 'bold' }}>{emp.empId}</td>
              <td style={{ padding: '12px' }}>{emp.name}</td>
              <td style={{ padding: '12px' }}>{emp.email}</td>
              <td style={{ padding: '12px' }}>{emp.dept}</td>
              <td style={{ padding: '12px' }}>{emp.designation}</td>
              <td style={{ padding: '12px' }}>
                <span style={{
                  backgroundColor: emp.role === 'Manager' ? '#752E3F15' : '#eee',
                  color: emp.role === 'Manager' ? '#752E3F' : '#333',
                  padding: '4px 10px',
                  borderRadius: '12px',
                  fontSize: '12px',
                  fontWeight: 'bold'
                }}>
                  {emp.role}
                </span>
              </td>
              <td style={{ padding: '12px', color: emp.device.startsWith('Bound') ? '#2E7D32' : '#666', fontWeight: '600' }}>
                {emp.device}
              </td>
              <td style={{ padding: '12px' }}>
                <button
                  onClick={() => openEditModal(emp)}
                  style={{ backgroundColor: '#0288D1', color: '#fff', border: 'none', padding: '6px 12px', borderRadius: '4px', fontWeight: 'bold', marginRight: '6px', cursor: 'pointer', fontSize: '12px' }}
                >
                  Edit / Password
                </button>
                <button
                  onClick={() => handleResetDevice(emp)}
                  style={{ backgroundColor: '#E65100', color: '#fff', border: 'none', padding: '6px 12px', borderRadius: '4px', fontWeight: 'bold', cursor: 'pointer', fontSize: '12px' }}
                >
                  Reset Device
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      {/* Add Modal */}
      {showAddModal && (
        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex', justifyContent: 'center', alignItems: 'center', zIndex: 1000 }}>
          <div style={{ backgroundColor: '#fff', padding: '32px', borderRadius: '8px', width: '450px' }}>
            <h3 style={{ margin: '0 0 16px 0', color: '#752E3F' }}>Add New Employee</h3>
            <form onSubmit={handleAddEmployee} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Employee ID</label>
                <input value={empId} onChange={e => setEmpId(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Full Name</label>
                <input value={name} onChange={e => setName(e.target.value)} required placeholder="e.g. Rahul Sharma" style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Email Address</label>
                <input value={email} onChange={e => setEmail(e.target.value)} placeholder="email@pulsotronic.in" style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Department</label>
                <input value={dept} onChange={e => setDept(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Designation</label>
                <input value={designation} onChange={e => setDesignation(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Initial Login Password</label>
                <input value={password} onChange={e => setPassword(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Role</label>
                <select value={role} onChange={e => setRole(e.target.value as any)} style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}>
                  <option value="Employee">Employee</option>
                  <option value="Manager">Manager</option>
                </select>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '16px' }}>
                <button type="button" onClick={() => setShowAddModal(false)} style={{ padding: '8px 16px', background: '#ccc', border: 'none', borderRadius: '4px', cursor: 'pointer' }}>Cancel</button>
                <button type="submit" style={{ padding: '8px 16px', background: '#752E3F', color: '#fff', border: 'none', borderRadius: '4px', fontWeight: 'bold', cursor: 'pointer' }}>Create Employee</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Edit Modal */}
      {editingEmp && (
        <div style={{ position: 'fixed', top: 0, left: 0, right: 0, bottom: 0, backgroundColor: 'rgba(0,0,0,0.5)', display: 'flex', justifyContent: 'center', alignItems: 'center', zIndex: 1000 }}>
          <div style={{ backgroundColor: '#fff', padding: '32px', borderRadius: '8px', width: '450px' }}>
            <h3 style={{ margin: '0 0 16px 0', color: '#752E3F' }}>Edit Employee: {editingEmp.empId}</h3>
            <form onSubmit={handleEditEmployee} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Full Name</label>
                <input value={name} onChange={e => setName(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Email Address</label>
                <input value={email} onChange={e => setEmail(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Department</label>
                <input value={dept} onChange={e => setDept(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Designation</label>
                <input value={designation} onChange={e => setDesignation(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Employee Password (Manager Reset)</label>
                <input value={password} onChange={e => setPassword(e.target.value)} required style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
              </div>
              <div>
                <label style={{ fontSize: '12px', fontWeight: 'bold' }}>Role</label>
                <select value={role} onChange={e => setRole(e.target.value as any)} style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}>
                  <option value="Employee">Employee</option>
                  <option value="Manager">Manager</option>
                </select>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '16px' }}>
                <button type="button" onClick={() => setEditingEmp(null)} style={{ padding: '8px 16px', background: '#ccc', border: 'none', borderRadius: '4px', cursor: 'pointer' }}>Cancel</button>
                <button type="submit" style={{ padding: '8px 16px', background: '#752E3F', color: '#fff', border: 'none', borderRadius: '4px', fontWeight: 'bold', cursor: 'pointer' }}>Update Details</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

export default EmployeeManagement;
