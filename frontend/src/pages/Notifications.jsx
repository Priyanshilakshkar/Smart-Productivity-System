
import { useEffect, useState } from "react";
import api from "../services/api";

export default function Notifications() {
  const [notifications, setNotifications] = useState([]);
  const [error, setError] = useState("");

  async function loadNotifications() {
    try {
      const res = await api.get("/notifications/me");
      setNotifications(res.data || []);
    } catch {
      setError("Unable to load notifications.");
    }
  }

  useEffect(() => {
    loadNotifications();
  }, []);

  async function markRead(id) {
    try {
      await api.put(`/notifications/${id}/read`);
      setNotifications((previous) =>
        previous.map((item) =>
          item.id === id ? { ...item, isRead: true } : item
        )
      );
    } catch {
      setError("Unable to update notification.");
    }
  }

  return (
    <>
      <div className="page-heading">
        <h2>Notifications</h2>
        <p>Stay updated on your productivity activities.</p>
      </div>

      {error && <div className="error-message">{error}</div>}

      <div className="card">
        {notifications.length === 0 ? (
          <div className="empty-state">You have no notifications.</div>
        ) : (
          notifications.map((item) => (
            <div
              key={item.id}
              style={{
                padding: 16,
                borderBottom: "1px solid var(--border)",
                opacity: item.isRead ? 0.65 : 1,
              }}
            >
              <div style={{ display: "flex", justifyContent: "space-between", gap: 15 }}>
                <div>
                  <h3>{item.title}</h3>
                  <p>{item.message}</p>
                  <small>{item.createdAt ? new Date(item.createdAt).toLocaleString() : ""}</small>
                </div>

                {!item.isRead && (
                  <button className="btn btn-secondary" onClick={() => markRead(item.id)}>
                    Mark read
                  </button>
                )}
              </div>
            </div>
          ))
        )}
      </div>
    </>
  );
}
