
import { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function Disputes() {
  const { user } = useAuth();
  const [scoreId, setScoreId] = useState("");
  const [reason, setReason] = useState("");
  const [disputes, setDisputes] = useState([]);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadDisputes() {
    if (user?.role !== "ADMIN") return;

    try {
      const res = await api.get("/productivity/disputes");
      setDisputes(res.data || []);
    } catch {
      setError("Unable to load disputes.");
    }
  }

  useEffect(() => {
    loadDisputes();
  }, [user?.role]);

  async function submitDispute(e) {
    e.preventDefault();
    setError("");
    setMessage("");

    try {
      await api.post(
        `/productivity/scores/${scoreId}/disputes`,
        { reason }
      );

      setMessage("Your dispute has been submitted.");
      setScoreId("");
      setReason("");
    } catch (err) {
      setError(err.response?.data?.message || "Unable to submit dispute.");
    }
  }

  async function resolveDispute(id) {
    const resolution = window.prompt("Enter the resolution:");

    if (!resolution?.trim()) return;

    try {
      await api.put(`/productivity/disputes/${id}/resolve`, {
        resolution,
      });

      setMessage("Dispute resolved successfully.");
      loadDisputes();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to resolve dispute.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Score Disputes</h2>
        <p>Submit or review productivity score disputes.</p>
      </div>

      {message && <div className="success-message">{message}</div>}
      {error && <div className="error-message">{error}</div>}

      {user?.role !== "ADMIN" && (
        <div className="card" style={{ maxWidth: 650 }}>
          <h3>Submit a Dispute</h3>

          <form onSubmit={submitDispute}>
            <div className="form-field">
              <label>Productivity Score ID</label>
              <input
                type="number"
                min="1"
                value={scoreId}
                onChange={(e) => setScoreId(e.target.value)}
                required
              />
            </div>

            <div className="form-field">
              <label>Reason</label>
              <textarea
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                required
              />
            </div>

            <button className="btn">Submit Dispute</button>
          </form>
        </div>
      )}

      {user?.role === "ADMIN" && (
        <div className="card">
          <h3>All Disputes</h3>

          {disputes.length === 0 ? (
            <div className="empty-state">No disputes found.</div>
          ) : (
            <div style={{ overflowX: "auto" }}>
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Dispute ID</th>
                    <th>Score ID</th>
                    <th>Employee ID</th>
                    <th>Reason</th>
                    <th>Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {disputes.map((item) => (
                    <tr key={item.disputeId}>
                      <td>{item.disputeId}</td>
                      <td>{item.scoreId}</td>
                      <td>{item.employeeId}</td>
                      <td>{item.reason}</td>
                      <td>{item.status}</td>
                      <td>
                        {item.status !== "RESOLVED" && (
                          <button
                            className="btn"
                            onClick={() => resolveDispute(item.disputeId)}
                          >
                            Resolve
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </>
  );
}
