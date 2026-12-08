
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../services/api";

export default function EmployeeDetails() {
  const { id } = useParams();
  const [employee, setEmployee] = useState(null);
  const [progress, setProgress] = useState([]);
  const [error, setError] = useState("");

  useEffect(() => {
    Promise.all([
      api.get(`/employees/${id}`),
      api.get(`/employees/${id}/progress`),
    ])
      .then(([employeeRes, progressRes]) => {
        setEmployee(employeeRes.data);
        setProgress(progressRes.data || []);
      })
      .catch(() => setError("Unable to load employee details."));
  }, [id]);

  if (error) return <div className="error-message">{error}</div>;
  if (!employee) return <div className="loading-screen">Loading employee...</div>;

  return (
    <>
      <div className="page-heading">
        <h2>{employee.fullName}</h2>
        <p>Employee information and progress records.</p>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <h3>Employee Information</h3>
        <p><strong>Employee ID:</strong> {employee.id}</p>
        <p><strong>Email:</strong> {employee.email}</p>
        <p><strong>Employee Code:</strong> {employee.employeeCode || "—"}</p>
        <p><strong>Department:</strong> {employee.departmentName || "—"}</p>
        <p><strong>Status:</strong> {employee.active ? "Active" : "Inactive"}</p>
        <Link className="btn btn-secondary" to="/employees">Back to directory</Link>
      </div>

      <div className="card">
        <h3>Progress Records</h3>

        {progress.length === 0 ? (
          <div className="empty-state">No progress records available.</div>
        ) : (
          <div style={{ overflowX: "auto" }}>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Goal</th>
                  <th>KPI</th>
                  <th>Actual Value</th>
                  <th>Period</th>
                  <th>Remarks</th>
                </tr>
              </thead>
              <tbody>
                {progress.map((item) => (
                  <tr key={item.id}>
                    <td>{item.goalTitle || item.goal?.title || "—"}</td>
                    <td>{item.kpiName || item.kpi?.name || "—"}</td>
                    <td>{item.actualValue ?? "—"}</td>
                    <td>{item.period || "—"}</td>
                    <td>{item.remarks || "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  );
}
