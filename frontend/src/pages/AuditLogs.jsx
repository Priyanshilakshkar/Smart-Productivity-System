
import { useEffect, useState } from "react";
import api from "../services/api";

export default function AuditLogs() {
  const [logs, setLogs] = useState([]);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get("/audit-logs")
      .then((res) => setLogs(res.data || []))
      .catch(() => setError("Unable to load audit logs."));
  }, []);

  return (
    <>
      <div className="page-heading">
        <h2>Audit Logs</h2>
        <p>Track important actions performed in the application.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="card">
        <div style={{ overflowX: "auto" }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Performed By</th>
                <th>Action</th>
                <th>Entity</th>
                <th>Details</th>
                <th>Date</th>
              </tr>
            </thead>
            <tbody>
              {logs.map((log) => (
                <tr key={log.id}>
                  <td>{log.id}</td>
                  <td>{log.performedBy || log.userId}</td>
                  <td>{log.action}</td>
                  <td>{log.entityType} #{log.entityId}</td>
                  <td>{log.details || "—"}</td>
                  <td>
                    {log.createdAt
                      ? new Date(log.createdAt).toLocaleString()
                      : "—"}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {logs.length === 0 && (
          <div className="empty-state">No audit records found.</div>
        )}
      </div>
    </>
  );
}
