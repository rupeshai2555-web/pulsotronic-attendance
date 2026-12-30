import fs from 'fs';

const TMP_FILE = '/tmp/pulsotronic_employees_v2.json';

const initialDefaultList = [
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

function getEmployees() {
  try {
    if (fs.existsSync(TMP_FILE)) {
      const data = fs.readFileSync(TMP_FILE, 'utf8');
      const parsed = JSON.parse(data);
      if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    }
  } catch (e) {}
  return initialDefaultList;
}

function saveEmployees(emps) {
  try {
    fs.writeFileSync(TMP_FILE, JSON.stringify(emps, null, 2));
  } catch (e) {}
}

export default async function handler(req, res) {
  res.setHeader('Access-Control-Allow-Origin', '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, PUT, OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, apikey, Authorization');
  if (req.method === 'OPTIONS') {
    res.status(200).end();
    return;
  }

  let employeesData = getEmployees();

  if (req.method === 'POST' || req.method === 'PUT') {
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

    const updatedUser = body || {};
    const idx = employeesData.findIndex(e => e.empId.toUpperCase() === (updatedUser.empId || updatedUser.employeeId || '').toUpperCase());
    if (idx !== -1) {
      employeesData[idx] = {
        ...employeesData[idx],
        ...updatedUser,
        dept: updatedUser.dept || updatedUser.department || employeesData[idx].dept,
        designation: updatedUser.designation || employeesData[idx].designation
      };
    } else {
      employeesData.unshift(updatedUser);
    }
    saveEmployees(employeesData);
    return res.status(200).json({ isSuccess: true, employee: employeesData[idx !== -1 ? idx : 0] });
  }

  return res.status(200).json(employeesData);
}
