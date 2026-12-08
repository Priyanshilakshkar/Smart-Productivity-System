
import { useEffect, useState } from "react";
import api from "../services/api";

const initialForm = {
  title: "",
  description: "",
  ownerId: "",
  parentGoalId: "",
  period: new Date().toISOString().slice(0, 7),
  targetValue: "",
  unit: "",
  weight: "1",
  startDate: "",
  endDate: "",
};

export default function Goals() {
  const [goals, setGoals] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadGoals() {
    try {
      const res = await api.get("/goals");
      setGoals(res.data || []);
    } catch {
      setError("Unable to load goals.");
    }
  }

  useEffect(() => {
    loadGoals();

    api.get("/employees")
      .then((res) => setEmployees(res.data || []))
      .catch(() => setEmployees([]));
  }, []);

  function update(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function createGoal(e) {
    e.preventDefault();
    setError("");
    setMessage("");

    try {
      await api.post("/goals", {
        ...form,
        ownerId: Number(form.ownerId),
        parentGoalId: form.parentGoalId
          ? Number(form.parentGoalId)
          : null,
        targetValue: Number(form.targetValue),
        weight: Number(form.weight),
      });

      setMessage("Goal created successfully.");
      setForm(initialForm);
      loadGoals();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to create goal.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Goal Management</h2>
        <p>Create and monitor employee goals.</p>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <h3>Create a New Goal</h3>

        {message && <div className="success-message">{message}</div>}
        {error && <div className="error-message">{error}</div>}

        <form onSubmit={createGoal}>
          <div className="form-grid">
            <div className="form-field">
              <label>Goal Title</label>
              <input name="title" value={form.title} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Assign Employee</label>
              <select name="ownerId" value={form.ownerId} onChange={update} required>
                <option value="">Select employee</option>
                {employees.map((employee) => (
                  <option key={employee.id} value={employee.id}>
                    {employee.fullName}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-field">
              <label>Review Period</label>
              <input type="month" name="period" value={form.period} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Target Value</label>
              <input type="number" step="any" name="targetValue" value={form.targetValue} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Unit</label>
              <input name="unit" value={form.unit} onChange={update} placeholder="Tasks, %, Hours..." />
            </div>

            <div className="form-field">
              <label>Weight</label>
              <input type="number" step="any" name="weight" value={form.weight} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Start Date</label>
              <input type="date" name="startDate" value={form.startDate} onChange={update} required />
            </div>

            <div className="form-field">
              <label>End Date</label>
              <input type="date" name="endDate" value={form.endDate} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Parent Goal ID (Optional)</label>
              <input type="number" name="parentGoalId" value={form.parentGoalId} onChange={update} />
            </div>
          </div>

          <div className="form-field">
            <label>Description</label>
            <textarea name="description" value={form.description} onChange={update} />
          </div>

          <button className="btn">Create Goal</button>
        </form>
      </div>

      <div className="card">
        <h3>Existing Goals</h3>
        <div style={{ overflowX: "auto" }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>Goal</th>
                <th>Owner ID</th>
                <th>Period</th>
                <th>Target</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {goals.map((goal) => (
                <tr key={goal.id}>
                  <td>{goal.title}</td>
                  <td>{goal.ownerId}</td>
                  <td>{goal.period}</td>
                  <td>{goal.targetValue} {goal.unit}</td>
                  <td><span className="status">{goal.status || "—"}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}
