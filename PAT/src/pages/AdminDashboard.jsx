import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { LayoutDashboard, Users, Settings, ShieldAlert, CheckCircle2, Trash2, ArrowUpRight } from "lucide-react";
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from "recharts";
import DashboardShell from "../components/DashboardShell";
import { StatSkeleton } from "../components/Skeletons";
import { apiJson } from "../services/api";
import { useToast } from "../context/ToastContext";

export default function AdminDashboard({ user, onLogout, dark, onToggleTheme }) {
  const toast = useToast();
  const navigate = useNavigate();
  const [tab, setTab] = useState("overview");
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState({ totalStudents: 0, totalTpos: 0, totalCoordinators: 0, totalRecruiters: 0, activeDrives: 0 });
  const [usersList, setUsersList] = useState([]);
  const [isMaintenanceMode, setIsMaintenanceMode] = useState(false);

  async function loadAll() {
    setLoading(true);
    try {
      const [st, us, maint] = await Promise.all([
        apiJson("/api/admin/stats").catch(() => ({})),
        apiJson("/api/admin/users").catch(() => []),
        apiJson("/api/admin/maintenance").catch(() => ({ maintenanceMode: false })),
      ]);
      setStats(st);
      setUsersList(Array.isArray(us) ? us : []);
      setIsMaintenanceMode(Boolean(maint.maintenanceMode));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll();
  }, []);

  async function toggleUserActive(id) {
    try {
      await apiJson(`/api/admin/users/${id}/toggle-active`, { method: "PUT" });
      toast.success("User active status updated.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function verifyUser(id) {
    try {
      await apiJson(`/api/users/verify/${id}`, { method: "POST" });
      toast.success("User verified!");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function deleteUser(id) {
    if (!window.confirm("Permanently delete this user?")) return;
    try {
      await apiJson(`/api/admin/users/${id}`, { method: "DELETE" });
      toast.info("User deleted.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function toggleMaintenance() {
    const next = !isMaintenanceMode;
    try {
      const res = await apiJson("/api/admin/maintenance", {
        method: "POST",
        body: JSON.stringify({ status: next }),
      });
      setIsMaintenanceMode(Boolean(res.maintenanceMode));
      toast.warning(res.maintenanceMode ? "Maintenance mode ENABLED." : "System is back ONLINE.");
    } catch (err) {
      toast.error(err.message);
    }
  }

  const roleChart = [
    { role: "Students", count: stats.totalStudents || 0 },
    { role: "TPOs", count: stats.totalTpos || 0 },
    { role: "Recruiters", count: stats.totalRecruiters || 0 },
    { role: "Coordinators", count: stats.totalCoordinators || 0 },
  ];

  const navItems = [
    { id: "overview", label: "System Overview", icon: <LayoutDashboard size={16} /> },
    { id: "users", label: "User Directory", icon: <Users size={16} />, badge: usersList.length },
    { id: "settings", label: "Maintenance & Security", icon: <Settings size={16} /> },
  ];

  return (
    <DashboardShell
      user={user}
      roleLabel="System Admin"
      accentColor="#e11d48"
      navItems={navItems}
      activeTab={tab}
      onTabChange={setTab}
      onLogout={onLogout}
      dark={dark}
      onToggleTheme={onToggleTheme}
      commandExtras={[
        {
          id: "go-tpo",
          label: "Open TPO Command Center",
          group: "Switch View",
          icon: <ArrowUpRight size={14} />,
          action: () => navigate("/tpo"),
        },
      ]}
    >
      {tab === "overview" && (
        <div>
          <div className="page-head">
            <div><h1>System Administration Overview</h1><p>Platform-wide user health, RBAC governance, and placement operations.</p></div>
            <div className="head-actions">
              <button className="btn-primary" onClick={() => navigate("/tpo")}>
                Open TPO Command Center <ArrowUpRight size={15} />
              </button>
            </div>
          </div>

          {loading ? (
            <StatSkeleton count={4} />
          ) : (
            <div className="stat-grid">
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Students</span></div><div className="stat-value tabular-nums">{stats.totalStudents || 0}</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Recruiters / HR</span></div><div className="stat-value tabular-nums">{stats.totalRecruiters || 0}</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">TPO &amp; Coordinators</span></div><div className="stat-value tabular-nums">{(stats.totalTpos || 0) + (stats.totalCoordinators || 0)}</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Active Drives</span></div><div className="stat-value tabular-nums">{stats.activeDrives || 0}</div></div>
            </div>
          )}

          <div className="panel-card">
            <div className="panel-card-header"><h3>User Role Distribution</h3></div>
            <div style={{ height: 240 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={roleChart}>
                  <XAxis dataKey="role" tick={{ fontSize: 12 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#e11d48" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      )}

      {tab === "users" && (
        <div>
          <div className="page-head">
            <div><h1>Manage System Users ({usersList.length})</h1><p>Verify accounts, suspend access, or remove stale records.</p></div>
            <button className="btn-secondary" onClick={loadAll}>Refresh</button>
          </div>
          <div className="panel-card">
            <div className="table-wrap">
              <table className="data-table">
                <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Verified</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {usersList.map((u) => (
                    <tr key={u.id}>
                      <td><strong>{u.name}</strong></td>
                      <td>{u.email}</td>
                      <td><span className="pill pill-indigo">{u.role}</span></td>
                      <td>{u.isVerified ? <span className="pill pill-emerald">Verified</span> : <span className="pill pill-amber">Pending</span>}</td>
                      <td><span className={`pill ${u.status === "Active" ? "pill-emerald" : "pill-danger"}`}>{u.status}</span></td>
                      <td>
                        <div className="head-actions">
                          {!u.isVerified && <button className="btn-emerald" style={{ padding: "5px 10px", fontSize: 12 }} onClick={() => verifyUser(u.id)}><CheckCircle2 size={13} /> Verify</button>}
                          <button className="btn-secondary" style={{ padding: "5px 10px", fontSize: 12 }} disabled={u.id === user.id} onClick={() => toggleUserActive(u.id)}>
                            {u.status === "Active" ? "Suspend" : "Activate"}
                          </button>
                          <button className="btn-danger" style={{ padding: "5px 10px", fontSize: 12 }} disabled={u.id === user.id} onClick={() => deleteUser(u.id)}>
                            <Trash2 size={13} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {tab === "settings" && (
        <div className="panel-card stack-md">
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <ShieldAlert size={20} style={{ color: "var(--amber)" }} />
            <h3>Global Maintenance Mode</h3>
          </div>
          <p className="muted-text">
            {isMaintenanceMode
              ? "Maintenance Mode is ACTIVE. Only System Admins can sign in."
              : "Portal is online for all Students, TPOs, Recruiters, and Coordinators."}
          </p>
          <div>
            <button className={isMaintenanceMode ? "btn-emerald" : "btn-danger"} onClick={toggleMaintenance}>
              {isMaintenanceMode ? "Bring System Back Online" : "Enable Maintenance Mode"}
            </button>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
