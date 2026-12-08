
import { useEffect, useState } from "react";
import api from "../services/api";

export default function MyKPIs() {
  const [kpis, setKpis] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    api.get("/kpis")
      .then((res) => setKpis(res.data || []))
      .catch(() => setError("Unable to load KPIs."))
      .finally(() => setLoading(false));
  }, []);

  return (
    <>
      <div className="page-heading">
        <h2>Key Performance Indicators</h2>
        <p>Explore the performance indicators used to measure productivity.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      {loading ? (
        <div className="loading-screen">Loading KPIs...</div>
      ) : kpis.length === 0 ? (
        <div className="card empty-state">No KPIs available.</div>
      ) : (
        <div className="stats-grid">
          {kpis.map((kpi) => (
            <div className="card" key={kpi.id}>
              <h3>{kpi.name}</h3>
              <p>{kpi.description || "No description available."}</p>
              <p><strong>Target:</strong> {kpi.targetValue ?? "—"} {kpi.unit || ""}</p>
              <p><strong>Direction:</strong> {kpi.direction || "—"}</p>
              <p><strong>Weight:</strong> {kpi.weight ?? "—"}</p>
            </div>
          ))}
        </div>
      )}
    </>
  );
}
