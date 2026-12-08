
import { useAuth } from "../context/AuthContext";

export default function Profile() {
  const { user } = useAuth();

  return (
    <>
      <div className="page-heading">
        <h2>My Profile</h2>
        <p>View your account and organizational information.</p>
      </div>

      <div className="card" style={{ maxWidth: 650 }}>
        <div className="avatar" style={{ width: 70, height: 70, fontSize: 25 }}>
          {user?.fullName?.charAt(0)?.toUpperCase() || "U"}
        </div>

        <h2 style={{ color: "var(--navy)" }}>{user?.fullName}</h2>

        <div style={{ display: "grid", gap: 17, marginTop: 25 }}>
          <div>
            <span className="eyebrow">FULL NAME</span>
            <p>{user?.fullName || "—"}</p>
          </div>

          <div>
            <span className="eyebrow">EMAIL</span>
            <p>{user?.email || "—"}</p>
          </div>

          <div>
            <span className="eyebrow">ROLE</span>
            <p>{user?.role || "—"}</p>
          </div>

          <div>
            <span className="eyebrow">DEPARTMENT</span>
            <p>{user?.departmentName || "Not assigned"}</p>
          </div>

          <div>
            <span className="eyebrow">DEPARTMENT ID</span>
            <p>{user?.departmentId ?? "—"}</p>
          </div>
        </div>
      </div>
    </>
  );
}
