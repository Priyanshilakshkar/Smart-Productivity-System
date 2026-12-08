
import { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function ProgressHistory() {
  const { user } = useAuth();
  const [period, setPeriod] = useState(
    new Date().toISOString().slice(0, 7)
  );
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user?.id) return;

    setLoading(true);
    setError("");

    api.get(`/progress/approved/${user.id}?period=${period}`)
      .then((res) => setRecords(res.data || []))
      .catch(() => setError("Unable to load progress history."))
      .finally(() => setLoading(false));
  }, [user?.id, period]);

  return (
    <>
      <div className="page-heading">
        <h2>Progress History</h2>
        <p>Review your approved progress submissions.</p>
      </div>

      <div className="card">
        <div className="form-field" style={{ maxWidth: 230 }}>
          <label>Review Period</label>
          <input
            type="month"
            value={period}
            onChange={(e) => setPeriod(e.target.value)}
          />
        </div>

        {error && <div className="error-message">{error}</div>}

        {loading ? (
          <div className="loading-screen">Loading history...</div>
        ) : records.length === 0 ? (
          <div className="empty-state">
            No approved progress records for this period.
          </div>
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
                {records.map((record) => (
                  <tr key={record.id}>
                    <td>{record.goalTitle || record.goal?.title || "—"}</td>
                    <td>{record.kpiName || record.kpi?.name || "—"}</td>
                    <td>{record.actualValue ?? "—"}</td>
                    <td>{record.period || "—"}</td>
                    <td>{record.remarks || "—"}</td>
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
