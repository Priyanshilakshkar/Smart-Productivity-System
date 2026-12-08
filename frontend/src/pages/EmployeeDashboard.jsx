
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function EmployeeDashboard() {
  const { user } = useAuth();
  const [score, setScore] = useState(null);
  const [goals, setGoals] = useState([]);
  const [progress, setProgress] = useState([]);
  const [error, setError] = useState("");
  const period = new Date().toISOString().slice(0, 7);

  useEffect(() => {
    if (!user?.id) return;

    async function loadDashboard() {
      try {
        const results = await Promise.allSettled([
          api.get(`/productivity/employee/${user.id}?period=${period}`),
          api.get(`/goals/owner/${user.id}`),
          api.get(`/progress/approved/${user.id}?period=${period}`),
        ]);

        if (results[0].status === "fulfilled") {
          setScore(results[0].value.data);
        }

        if (results[1].status === "fulfilled") {
          setGoals(results[1].value.data || []);
        }

        if (results[2].status === "fulfilled") {
          setProgress(results[2].value.data || []);
        }

        if (results.every((r) => r.status === "rejected")) {
          setError("Unable to load dashboard data. Please try again.");
        }
      } catch {
        setError("Unable to load dashboard.");
      }
    }

    loadDashboard();
  }, [user?.id, period]);

  const scoreValue =
    score?.score ?? score?.productivityScore ?? score?.overallScore;

  return (
    <>
      <div className="page-heading">
        <h2>Good to see you, {user?.fullName?.split(" ")[0]}.</h2>
        <p>Here is an overview of your productivity for {period}.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <span>Productivity Score</span>
          <strong>{scoreValue ?? "—"}</strong>
        </div>

        <div className="stat-card">
          <span>My Goals</span>
          <strong>{goals.length}</strong>
        </div>

        <div className="stat-card">
          <span>Approved Submissions</span>
          <strong>{progress.length}</strong>
        </div>

        <div className="stat-card">
          <span>Review Period</span>
          <strong style={{ fontSize: 20 }}>{period}</strong>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 20 }}>
        <h3>Quick actions</h3>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          <Link className="btn" to="/submit-progress">
            Submit progress
          </Link>
          <Link className="btn btn-secondary" to="/my-kpis">
            View my KPIs
          </Link>
          <Link className="btn btn-secondary" to="/progress-history">
            Progress history
          </Link>
        </div>
      </div>

      <div className="card">
        <h3>My goals</h3>

        {goals.length === 0 ? (
          <div className="empty-state">No goals assigned yet.</div>
        ) : (
          <div style={{ overflowX: "auto" }}>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Goal</th>
                  <th>Period</th>
                  <th>Target</th>
                  <th>Status</th>
                </tr>
              </thead>

              <tbody>
                {goals.map((goal) => (
                  <tr key={goal.id}>
                    <td>{goal.title}</td>
                    <td>{goal.period || "—"}</td>
                    <td>
                      {goal.targetValue ?? "—"} {goal.unit || ""}
                    </td>
                    <td>
                      <span className="status">
                        {goal.status || "Assigned"}
                      </span>
                    </td>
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
