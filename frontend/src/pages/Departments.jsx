
import { useEffect, useState } from "react";
import api from "../services/api";

const initialForm = {
  name: "",
  unitType: "",
  parentId: "",
};

export default function Departments() {
  const [departments, setDepartments] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadDepartments() {
    try {
      const res = await api.get("/departments");
      setDepartments(res.data || []);
    } catch {
      setError("Unable to load departments.");
    }
  }

  useEffect(() => {
    loadDepartments();
  }, []);

  function update(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function createDepartment(e) {
    e.preventDefault();
    setError("");
    setMessage("");

    try {
      await api.post("/departments", {
        name: form.name,
        unitType: form.unitType,
        parentId: form.parentId ? Number(form.parentId) : null,
      });

      setMessage("Department created successfully.");
      setForm(initialForm);
      loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to create department.");
    }
  }

  async function deleteDepartment(id) {
    if (!window.confirm("Are you sure you want to delete this department?")) return;

    try {
      await api.delete(`/departments/${id}`);
      setMessage("Department deleted.");
      loadDepartments();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to delete department.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Department Management</h2>
        <p>Organize your company structure and departments.</p>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <h3>Create Department</h3>

        {message && <div className="success-message">{message}</div>}
        {error && <div className="error-message">{error}</div>}

        <form onSubmit={createDepartment}>
          <div className="form-grid">
            <div className="form-field">
              <label>Department Name</label>
              <input name="name" value={form.name} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Unit Type</label>
              <input name="unitType" value={form.unitType} onChange={update} required />
            </div>

            <div className="form-field">
              <label>Parent Department ID (Optional)</label>
              <input type="number" name="parentId" value={form.parentId} onChange={update} />
            </div>
          </div>

          <button className="btn">Create Department</button>
        </form>
      </div>

      <div className="card">
        <h3>Departments</h3>
        <div style={{ overflowX: "auto" }}>
          <table className="data-table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Unit Type</th>
                <th>Parent ID</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {departments.map((department) => (
                <tr key={department.id}>
                  <td>{department.id}</td>
                  <td>{department.name}</td>
                  <td>{department.unitType}</td>
                  <td>{department.parentId ?? "—"}</td>
                  <td>
                    <button className="btn btn-danger" onClick={() => deleteDepartment(department.id)}>
                      Delete
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}
