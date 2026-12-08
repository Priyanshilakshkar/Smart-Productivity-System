
import { useState } from "react";
import api from "../services/api";

export default function Reports() {
  const [employeeId, setEmployeeId] = useState("");
  const [period, setPeriod] = useState(
    new Date().toISOString().slice(0, 7)
  );
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function downloadReport(e) {
    e.preventDefault();
    setError("");
    setLoading(true);

    try {
      const response = await api.get(
        `/reports/employee/${employeeId}?period=${period}`,
        { responseType: "blob" }
      );

      const blob = new Blob([response.data], {
        type: "application/pdf",
      });

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement("a");

      link.href = url;
      link.download = `employee-report-${employeeId}-${period}.pdf`;
      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(url);
    } catch {
      setError("Unable to generate the PDF report. Check the employee ID and permissions.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Productivity Reports</h2>
        <p>Generate employee performance reports in PDF format.</p>
      </div>

      <div className="card" style={{ maxWidth: 650 }}>
        <h3>Generate Employee Report</h3>

        {error && <div className="error-message">{error}</div>}

        <form onSubmit={downloadReport}>
          <div className="form-field">
            <label>Employee ID</label>
            <input
              type="number"
              min="1"
              value={employeeId}
              onChange={(e) => setEmployeeId(e.target.value)}
              required
            />
          </div>

          <div className="form-field">
            <label>Review Period</label>
            <input
              type="month"
              value={period}
              onChange={(e) => setPeriod(e.target.value)}
              required
            />
          </div>

          <button className="btn" disabled={loading}>
            {loading ? "Generating..." : "Download PDF Report"}
          </button>
        </form>
      </div>
    </>
  );
}
