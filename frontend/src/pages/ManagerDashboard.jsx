
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";

export default function ManagerDashboard() {
  const [pending, setPending] = useState([]);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get("/progress/pending")
      .then((res) => setPending(res.data || []))
      .catch(() => setError("Unable to load pending reviews."));
  }, []);

  return (
    <>
      <div className="page-heading">
        <h2>Manager Overview</h2>
        <p>Monitor submissions that require your attention.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <span>Pending Reviews</span>
          <strong>{pending.length}</strong>
        </div>
      </div>

      <div className="card">
        <h3>Recent Pending Submissions</h3>

        {pending.length === 0 ? (
          <div className="empty-state">No submissions are waiting for review.</div>
        ) : (
          <div style={{ overflowX: "auto" }}>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>KPI</th>
                  <th>Actual Value</th>
                  <th>Period</th>
                </tr>
              </thead>
              <tbody>
                {pending.slice(0, 8).map((item) => (
                  <tr key={item.id}>
                    <td>{item.employeeName || item.employee?.fullName || "—"}</td>
                    <td>{item.kpiName || item.kpi?.name || "—"}</td>
                    <td>{item.actualValue ?? "—"}</td>
                    <td>{item.period || "—"}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div style={{ marginTop: 18 }}>
          <Link className="btn" to="/progress-reviews">
            Review submissions
          </Link>
        </div>
      </div>
    </>
  );
}
