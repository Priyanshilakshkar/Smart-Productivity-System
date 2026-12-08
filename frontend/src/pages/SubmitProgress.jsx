
import { useEffect, useState } from "react";
import { useAuth } from "../context/AuthContext";
import api from "../services/api";

export default function SubmitProgress() {
  const { user } = useAuth();
  const period = new Date().toISOString().slice(0, 7);

  const [goals, setGoals] = useState([]);
  const [kpis, setKpis] = useState([]);
  const [files, setFiles] = useState([]);
  const [attachments, setAttachments] = useState([]);

  const [form, setForm] = useState({
    goalId: "",
    kpiId: "",
    actualValue: "",
    remarks: "",
    evidenceReference: "",
    period,
  });

  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!user?.id) return;

    Promise.all([
      api.get(`/goals/owner/${user.id}`),
      api.get("/kpis"),
    ])
      .then(([goalResponse, kpiResponse]) => {
        setGoals(goalResponse.data || []);
        setKpis(kpiResponse.data || []);
      })
      .catch(() => setError("Unable to load goals and KPIs."));
  }, [user?.id]);

  function updateField(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  function handleFileChange(e) {
    const selectedFiles = Array.from(e.target.files || []);
    const allowedExtensions = ["pdf", "docx", "zip"];

    for (const file of selectedFiles) {
      const extension = file.name.split(".").pop().toLowerCase();

      if (!allowedExtensions.includes(extension)) {
        setError("Only PDF, DOCX and ZIP files are allowed.");
        e.target.value = "";
        return;
      }

      if (file.size > 20 * 1024 * 1024) {
        setError(`${file.name} exceeds the 20 MB file size limit.`);
        e.target.value = "";
        return;
      }
    }

    setError("");
    setFiles(selectedFiles);
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setMessage("");
    setError("");
    setLoading(true);

    try {
      const formData = new FormData();

      const progressData = {
        ...form,
        goalId: Number(form.goalId),
        kpiId: Number(form.kpiId),
        actualValue: Number(form.actualValue),
      };

      formData.append(
        "progress",
        new Blob([JSON.stringify(progressData)], {
          type: "application/json",
        })
      );

      files.forEach((file) => {
        formData.append("files", file);
      });

      const response = await api.post(
        "/progress/submit",
        formData,
        {
          headers: {
            "Content-Type": undefined,
          },
        }
      );

      const savedProgress = response.data;

      setMessage("Your progress has been submitted successfully.");

      // Fetch uploaded attachments for this progress record
      if (savedProgress.id) {
        const attachmentResponse = await api.get(
          `/progress/${savedProgress.id}/attachments`
        );

        setAttachments(attachmentResponse.data || []);
      }

      setForm({
        goalId: "",
        kpiId: "",
        actualValue: "",
        remarks: "",
        evidenceReference: "",
        period,
      });

      setFiles([]);

      const fileInput = document.getElementById("evidenceFiles");
      if (fileInput) fileInput.value = "";

    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to submit progress."
      );
    } finally {
      setLoading(false);
    }
  }

  async function downloadAttachment(attachment) {
    try {
      const response = await api.get(
        `/progress/attachments/${attachment.id}/download`,
        { responseType: "blob" }
      );

      const blobUrl = window.URL.createObjectURL(response.data);
      const link = document.createElement("a");

      link.href = blobUrl;
      link.download =
        attachment.originalFilename ||
        attachment.filename ||
        "evidence-file";

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(blobUrl);
    } catch {
      setError("Unable to download the attachment.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Submit Progress</h2>
        <p>Record your achievements for the current review period.</p>
      </div>

      <div className="card">
        {message && (
          <div className="success-message">{message}</div>
        )}

        {error && (
          <div className="error-message">{error}</div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="form-field">
              <label>Goal</label>
              <select
                name="goalId"
                value={form.goalId}
                onChange={updateField}
                required
              >
                <option value="">Select goal</option>
                {goals.map((goal) => (
                  <option key={goal.id} value={goal.id}>
                    {goal.title}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-field">
              <label>KPI</label>
              <select
                name="kpiId"
                value={form.kpiId}
                onChange={updateField}
                required
              >
                <option value="">Select KPI</option>
                {kpis.map((kpi) => (
                  <option key={kpi.id} value={kpi.id}>
                    {kpi.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-field">
              <label>Actual Value</label>
              <input
                type="number"
                step="any"
                min="0"
                name="actualValue"
                value={form.actualValue}
                onChange={updateField}
                required
              />
            </div>

            <div className="form-field">
              <label>Review Period</label>
              <input
                type="month"
                name="period"
                value={form.period}
                onChange={updateField}
                required
              />
            </div>

            <div className="form-field">
              <label>Project / GitHub URL</label>
              <input
                type="url"
                name="evidenceReference"
                value={form.evidenceReference}
                onChange={updateField}
                placeholder="https://github.com/username/project"
              />
            </div>
          </div>

          <div className="form-field">
            <label>Upload Evidence Files</label>

            <input
              id="evidenceFiles"
              type="file"
              accept=".pdf,.docx,.zip"
              multiple
              onChange={handleFileChange}
            />

            <small>
              Allowed formats: PDF, DOCX, ZIP. Maximum 20 MB per file.
            </small>

            {files.length > 0 && (
              <div className="selected-files">
                <p><strong>Selected files:</strong></p>

                {files.map((file, index) => (
                  <div key={index}>
                    {file.name} ({(file.size / 1024).toFixed(1)} KB)
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="form-field">
            <label>Remarks</label>
            <textarea
              name="remarks"
              value={form.remarks}
              onChange={updateField}
              placeholder="Describe the work you completed..."
            />
          </div>

          <button className="btn" disabled={loading}>
            {loading ? "Submitting..." : "Submit Progress"}
          </button>
        </form>

        {attachments.length > 0 && (
          <div className="uploaded-attachments">
            <h3>Uploaded Evidence</h3>

            {attachments.map((attachment) => (
              <div key={attachment.id} className="attachment-item">
                <span>
                  {attachment.originalFilename ||
                    attachment.filename ||
                    "Evidence file"}
                </span>

                <button
                  type="button"
                  className="btn"
                  onClick={() => downloadAttachment(attachment)}
                >
                  Download
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </>
  );
}
