
import { NavLink, Outlet, useLocation } from "react-router-dom";
import {
  LayoutDashboard,
  Target,
  Send,
  History,
  Users,
  ClipboardCheck,
  Building2,
  BarChart3,
  Bell,
  UserCircle,
  FileText,
  Settings,
  LogOut,
  Scale,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";

const employeeLinks = [
  { label: "Overview", path: "/dashboard", icon: LayoutDashboard },
  { label: "My KPIs", path: "/my-kpis", icon: Target },
  { label: "Submit Progress", path: "/submit-progress", icon: Send },
  { label: "Progress History", path: "/progress-history", icon: History },
];

const managementLinks = [
  { label: "Manager Overview", path: "/manager-dashboard", icon: LayoutDashboard, roles: ["MANAGER", "ADMIN"] },
  { label: "Progress Reviews", path: "/progress-reviews", icon: ClipboardCheck, roles: ["MANAGER", "ADMIN"] },
  { label: "Employees", path: "/employees", icon: Users, roles: ["MANAGER", "ADMIN"] },
  { label: "Goals", path: "/goals", icon: Target, roles: ["MANAGER", "ADMIN"] },
];

const adminLinks = [
  { label: "KPI Management", path: "/kpi-management", icon: Settings },
  { label: "Departments", path: "/departments", icon: Building2 },
  { label: "Reports", path: "/reports", icon: BarChart3 },
  { label: "Audit Logs", path: "/audit-logs", icon: FileText },
];

export default function MainLayout() {
  const { user, logout } = useAuth();
  const location = useLocation();

  const links = [
    ...employeeLinks,
    ...managementLinks.filter((link) => !link.roles || link.roles.includes(user?.role)),
    ...(user?.role === "ADMIN" ? adminLinks : []),
    { label: "Notifications", path: "/notifications", icon: Bell },
    { label: "Disputes", path: "/disputes", icon: Scale },
    { label: "My Profile", path: "/profile", icon: UserCircle },
  ];

  const current = links.find((link) => link.path === location.pathname);

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">P</div>
          <div>
            <h2>Performly</h2>
            <span>PRODUCTIVITY SUITE</span>
          </div>
        </div>

        <div className="sidebar-caption">WORKSPACE</div>

        <nav className="nav-links">
          {links.map(({ label, path, icon: Icon }) => (
            <NavLink
              key={path}
              to={path}
              className={({ isActive }) =>
                `nav-link ${isActive ? "active" : ""}`
              }
            >
              <Icon size={18} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="user-mini">
            <div className="avatar">
              {user?.fullName?.charAt(0)?.toUpperCase() || "U"}
            </div>
            <div className="user-mini-info">
              <strong>{user?.fullName || "User"}</strong>
              <span>{user?.role || "EMPLOYEE"}</span>
            </div>
          </div>

          <button className="logout-button" onClick={logout}>
            <LogOut size={17} /> Sign out
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div>
            <span className="eyebrow">PRODUCTIVITY MANAGEMENT</span>
            <h1>{current?.label || "Workspace"}</h1>
          </div>
          <div className="topbar-user">
            <span>{user?.departmentName || "Organization"}</span>
            <div className="avatar">{user?.fullName?.charAt(0) || "U"}</div>
          </div>
        </header>

        <section className="page-content">
          <Outlet />
        </section>
      </main>
    </div>
  );
}
