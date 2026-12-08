
import { useEffect, useState } from "react";
import api from "../services/api";

export default function ProgressReviews() {
  const [records, setRecords] = useState([]);
  const [comments, setComments] = useState({});
  const [attachments, setAttachments] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  async function loadRecords() {
    try {
      const res = await api.get("/progress/pending");
      const pendingRecords = res.data || [];

      setRecords(pendingRecords);

      // Load evidence attachments for every pending submission
      const attachmentResults = await Promise.all(
        pendingRecords.map(async (record) => {
          try {
            const response = await api.get(
              `/progress/${record.id}/attachments`
            );

            return [record.id, response.data || []];
          } catch {
            return [record.id, []];
          }
        })
      );

      setAttachments(Object.fromEntries(attachmentResults));
    } catch {
      setError("Unable to load pending submissions.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadRecords();
  }, []);

  async function downloadAttachment(attachment) {
    setError("");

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
      setError(
        "Unable to download evidence. Please check your permissions."
      );
    }
  }

  async function review(id, approved) {
    setError("");
    setMessage("");

    try {
      await api.put(`/progress/${id}/review`, {
        approved,
        comment: comments[id] || "",
      });

      setMessage(
        approved
          ? "Progress approved successfully."
          : "Progress rejected."
      );

      setRecords((previous) =>
        previous.filter((record) => record.id !== id)
      );

      setAttachments((previous) => {
        const updated = { ...previous };
        delete updated[id];
        return updated;
      });
    } catch (err) {
      setError(
        err.response?.data?.message || "Review action failed."
      );
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Progress Reviews</h2>
        <p>Evaluate employee submissions awaiting approval.</p>
      </div>

      {message && (
        <div className="success-message">{message}</div>
      )}

      {error && (
        <div className="error-message">{error}</div>
      )}

      {loading ? (
        <div className="loading-screen">
          Loading submissions...
        </div>
      ) : records.length === 0 ? (
        <div className="card empty-state">
          No pending submissions.
        </div>
      ) : (
        <div style={{ display: "grid", gap: 16 }}>
          {records.map((record) => (
            <div className="card" key={record.id}>
              <h3>
                {record.goalTitle ||
                  record.goal?.title ||
                  "Progress submission"}
              </h3>

              <p>
                <strong>Employee:</strong>{" "}
                {record.employeeName ||
                  record.employee?.fullName ||
                  "—"}
              </p>

              <p>
                <strong>KPI:</strong>{" "}
                {record.kpiName || record.kpi?.name || "—"}
              </p>

              <p>
                <strong>Actual value:</strong>{" "}
                {record.actualValue ?? "—"}
              </p>

              <p>
                <strong>Period:</strong>{" "}
                {record.period || "—"}
              </p>

              <p>
                <strong>Remarks:</strong>{" "}
                {record.remarks || "—"}
              </p>

              {record.evidenceReference && (
                <p>
                  <strong>Project / GitHub URL:</strong>{" "}
                  <a
                    href={record.evidenceReference}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    Open Evidence Link
                  </a>
                </p>
              )}

              <div className="form-field">
                <label>Evidence Attachments</label>

                {attachments[record.id] === undefined ? (
                  <p>Loading attachments...</p>
                ) : attachments[record.id].length === 0 ? (
                  <p>No files attached.</p>
                ) : (
                  <div style={{ display: "grid", gap: 10 }}>
                    {attachments[record.id].map((attachment) => (
                      <div
                        key={attachment.id}
                        style={{
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "space-between",
                          gap: 12,
                          padding: 10,
                          border: "1px solid #ddd",
                          borderRadius: 8,
                        }}
                      >
                        <span>
                          {attachment.originalFilename ||
                            attachment.filename ||
                            "Evidence file"}
                        </span>

                        <button
                          type="button"
                          className="btn"
                          onClick={() =>
                            downloadAttachment(attachment)
                          }
                        >
                          Download
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              <div className="form-field">
                <label>Review Comment</label>

                <textarea
                  value={comments[record.id] || ""}
                  onChange={(e) =>
                    setComments({
                      ...comments,
                      [record.id]: e.target.value,
                    })
                  }
                  placeholder="Enter your review comment..."
                />
              </div>

              <div style={{ display: "flex", gap: 10 }}>
                <button
                  className="btn"
                  onClick={() => review(record.id, true)}
                >
                  Approve
                </button>

                <button
                  className="btn btn-danger"
                  onClick={() => review(record.id, false)}
                >
                  Reject
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </>
  );
}
