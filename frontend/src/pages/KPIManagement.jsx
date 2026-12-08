
import { useEffect, useState } from "react";
import api from "../services/api";

const initialForm = {
  name: "",
  description: "",
  unit: "",
  direction: "HIGHER_IS_BETTER",
  targetValue: "",
  weight: "1",
  applicableRole: "EMPLOYEE",
};

export default function KPIManagement() {
  const [kpis, setKpis] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadKPIs() {
    try {
      const res = await api.get("/kpis");
      setKpis(res.data || []);
    } catch {
      setError("Unable to load KPIs.");
    }
  }

  useEffect(() => {
    loadKPIs();
  }, []);

  function update(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function createKPI(e) {
    e.preventDefault();
    setError("");
    setMessage("");

    try {
      await api.post("/kpis", {
        ...form,
        targetValue: Number(form.targetValue),
        weight: Number(form.weight),
      });

      setMessage("KPI created successfully.");
      setForm(initialForm);
      loadKPIs();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to create KPI.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>KPI Management</h2>
        <p>Create and manage organizational performance indicators.</p>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <h3>Create KPI</h3>

        {message && <div className="success-message">{message}</div>}
        {error && <div className="error-message">{error}</div>}

        <form onSubmit={createKPI}>
          <div className="form-grid">
            <div className="form-field">
              <label>KPI Name</label>
              <input name="name" value={form.name} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Unit</label>
              <input name="unit" value={form.unit} onChange={update} required />
            </div>

            <div className="form-field">
  <label>Direction</label>
  <select
    name="direction"
    value={form.direction}
    onChange={update}
  >
    <option value="HIGHER_IS_BETTER">Higher is better</option>
    <option value="LOWER_IS_BETTER">Lower is better</option>
  </select>
</div>

            <div className="form-field">
              <label>Target Value</label>
              <input type="number" step="any" name="targetValue" value={form.targetValue} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Weight</label>
              <input type="number" step="any" name="weight" value={form.weight} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Applicable Role</label>
              <input name="applicableRole" value={form.applicableRole} onChange={update} required />
            </div>
          </div>

          <div className="form-field">
            <label>Description</label>
            <textarea name="description" value={form.description} onChange={update} />
          </div>

          <button className="btn">Create KPI</button>
        </form>
      </div>

      <div className="card">
        <h3>Available KPIs</h3>
        <div style={{ overflowX: "auto" }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Unit</th>
                <th>Direction</th>
                <th>Target</th>
                <th>Weight</th>
              </tr>
            </thead>
            <tbody>
              {kpis.map((kpi) => (
                <tr key={kpi.id}>
                  <td>{kpi.name}</td>
                  <td>{kpi.unit}</td>
                  <td>{kpi.direction}</td>
                  <td>{kpi.targetValue}</td>
                  <td>{kpi.weight}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}
