
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";

export default function EmployeeDirectory() {
  const [employees, setEmployees] = useState([]);
  const [search, setSearch] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    api.get("/employees")
      .then((res) => setEmployees(res.data || []))
      .catch(() => setError("Unable to load employees. Check your permissions."));
  }, []);

  const filtered = employees.filter((employee) =>
    `${employee.fullName} ${employee.email} ${employee.employeeCode || ""}`
      .toLowerCase()
      .includes(search.toLowerCase())
  );

  return (
    <>
      <div className="page-heading">
        <h2>Employee Directory</h2>
        <p>View employee information and organizational details.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="card">
        <div className="form-field" style={{ maxWidth: 350 }}>
          <label>Search employees</label>
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search name, email or employee code..."
          />
        </div>

        <div style={{ overflowX: "auto" }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>Employee</th>
                <th>Email</th>
                <th>Employee Code</th>
                <th>Department</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((employee) => (
                <tr key={employee.id}>
                  <td>{employee.fullName}</td>
                  <td>{employee.email}</td>
                  <td>{employee.employeeCode || "—"}</td>
                  <td>{employee.departmentName || "—"}</td>
                  <td>
                    <span className="status">
                      {employee.active ? "Active" : "Inactive"}
                    </span>
                  </td>
                  <td>
                    <Link to={`/employees/${employee.id}`}>View details</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {filtered.length === 0 && (
          <div className="empty-state">No matching employees found.</div>
        )}
      </div>
    </>
  );
}
