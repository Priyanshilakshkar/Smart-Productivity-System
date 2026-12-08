
import { Navigate, Route, Routes } from "react-router-dom";
import ProtectedRoute from "./components/ProtectedRoute";
import MainLayout from "./layouts/MainLayout";

import Login from "./pages/Login";
import EmployeeDashboard from "./pages/EmployeeDashboard";
import ManagerDashboard from "./pages/ManagerDashboard";
import MyKPIs from "./pages/MyKPIs";
import SubmitProgress from "./pages/SubmitProgress";
import ProgressHistory from "./pages/ProgressHistory";
import ProgressReviews from "./pages/ProgressReviews";
import EmployeeDirectory from "./pages/EmployeeDirectory";
import EmployeeDetails from "./pages/EmployeeDetails";
import Departments from "./pages/Departments";
import KPIManagement from "./pages/KPIManagement";
import Goals from "./pages/Goals";
import Notifications from "./pages/Notifications";
import Profile from "./pages/Profile";
import Reports from "./pages/Reports";
import Disputes from "./pages/Disputes";
import AuditLogs from "./pages/AuditLogs";


import { useAuth } from "./context/AuthContext";

function DashboardRedirect() {
  const { user } = useAuth();

  if (user?.role === "ADMIN") {
    return <Navigate to="/kpi-management" replace />;
  }

  if (user?.role === "MANAGER") {
    return <Navigate to="/manager-dashboard" replace />;
  }

  return <EmployeeDashboard />;
}



export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<MainLayout />}>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<DashboardRedirect />} />
          <Route path="/my-kpis" element={<MyKPIs />} />
          <Route path="/submit-progress" element={<SubmitProgress />} />
          <Route path="/progress-history" element={<ProgressHistory />} />
          <Route path="/notifications" element={<Notifications />} />
          <Route path="/profile" element={<Profile />} />
          <Route path="/disputes" element={<Disputes />} />

          <Route element={<ProtectedRoute allowedRoles={["MANAGER", "ADMIN"]} />}>
            <Route path="/manager-dashboard" element={<ManagerDashboard />} />
            <Route path="/progress-reviews" element={<ProgressReviews />} />
            <Route path="/employees" element={<EmployeeDirectory />} />
            <Route path="/employees/:id" element={<EmployeeDetails />} />
            <Route path="/goals" element={<Goals />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={["ADMIN"]} />}>
            <Route path="/kpi-management" element={<KPIManagement />} />
            <Route path="/departments" element={<Departments />} />
            <Route path="/reports" element={<Reports />} />
            <Route path="/audit-logs" element={<AuditLogs />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
