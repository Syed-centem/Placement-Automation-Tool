import { useState, useEffect } from "react";
import { LayoutDashboard, Users, Megaphone, Building2, Calendar, Handshake, Globe, Eye, Trash2, X } from "lucide-react";
import DashboardShell from "../components/DashboardShell";
import { EmptyState } from "../components/Skeletons";
import { apiJson } from "../services/api";
import { useToast } from "../context/ToastContext";

const CONTENT_META = {
  announcements: { label: "Announcement", title: "Announcements & Circulars" },
  companies: { label: "Company", title: "About Recruiting Companies" },
  drives: { label: "Drive Schedule", title: "Drive Schedules" },
  partnerships: { label: "Partnership", title: "Industry Partnerships" },
  global: { label: "Global Entry", title: "Global Footprints" },
};

function ContentSection({ type, coordUserId }) {
  const toast = useToast();
  const [items, setItems] = useState([]);
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const meta = CONTENT_META[type];

  async function loadItems() {
    try {
      const data = await apiJson(`/api/content/${type}`);
      setItems(Array.isArray(data) ? data : []);
    } catch {
      /* ignore */
    }
  }

  useEffect(() => {
    let active = true;
    apiJson(`/api/content/${type}`)
      .then((data) => { if (active) setItems(Array.isArray(data) ? data : []); })
      .catch(() => { /* ignore */ });
    return () => { active = false; };
  }, [type]);

  async function addItem(e) {
    e.preventDefault();
    if (!title.trim()) return;
    try {
      await apiJson("/api/content", {
        method: "POST",
        body: JSON.stringify({ type, title, body, coordinatorUserId: String(coordUserId || "0") }),
      });
      toast.success(`${meta.label} published!`);
      setTitle("");
      setBody("");
      loadItems();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function removeItem(id) {
    try {
      await apiJson(`/api/content/${id}`, { method: "DELETE" });
      toast.info(`${meta.label} deleted.`);
      loadItems();
    } catch (err) {
      toast.error(err.message);
    }
  }

  return (
    <div className="stack-lg">
      <form className="panel-card stack-md" onSubmit={addItem}>
        <h3>Publish {meta.label}</h3>
        <div className="field-group"><label>Title</label><input className="input" value={title} onChange={(e) => setTitle(e.target.value)} required /></div>
        <div className="field-group"><label>Details</label><textarea className="textarea" value={body} onChange={(e) => setBody(e.target.value)} /></div>
        <button className="btn-primary" type="submit">Publish {meta.label}</button>
      </form>

      {items.length === 0 ? (
        <EmptyState icon="📭" title={`No ${meta.title} yet`} description="Published entries appear immediately on the public portal." />
      ) : (
        <div className="stack-md">
          {items.map((item) => (
            <div key={item.id} className="panel-card" style={{ marginBottom: 0 }}>
              <div className="toolbar-row">
                <div>
                  <h4>{item.title}</h4>
                  <p className="muted-text">{item.body}</p>
                </div>
                <button className="btn-danger" onClick={() => removeItem(item.id)}><Trash2 size={14} /></button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default function CoordinatorDashboard({ user, onLogout, dark, onToggleTheme }) {
  const toast = useToast();
  const [tab, setTab] = useState("overview");
  const [students, setStudents] = useState([]);
  const [inspectProfile, setInspectProfile] = useState(null);

  async function loadStudents() {
    try {
      const data = await apiJson("/api/auth/students");
      setStudents(Array.isArray(data) ? data : []);
    } catch {
      /* ignore */
    }
  }

  useEffect(() => {
    let active = true;
    apiJson("/api/auth/students")
      .then((data) => { if (active) setStudents(Array.isArray(data) ? data : []); })
      .catch(() => { /* ignore */ });
    return () => { active = false; };
  }, []);

  async function viewProfile(s) {
    try {
      const d = await apiJson(`/api/student/profile/${s.id}`);
      if (!d.userId) {
        toast.info(`${s.name} has not completed their profile yet.`);
        return;
      }
      setInspectProfile({ ...d, name: s.name, email: s.email });
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function deleteStudent(id) {
    if (!window.confirm("Remove this student account?")) return;
    try {
      await apiJson(`/api/auth/students/${id}`, { method: "DELETE" });
      toast.info("Student removed.");
      loadStudents();
    } catch (err) {
      toast.error(err.message);
    }
  }

  const navItems = [
    { id: "overview", label: "Overview", icon: <LayoutDashboard size={16} /> },
    { id: "students", label: "Students", icon: <Users size={16} />, badge: students.length },
    { id: "announcements", label: "Announcements", icon: <Megaphone size={16} /> },
    { id: "companies", label: "Companies", icon: <Building2 size={16} /> },
    { id: "drives", label: "Drive Schedules", icon: <Calendar size={16} /> },
    { id: "partnerships", label: "Partnerships", icon: <Handshake size={16} /> },
    { id: "global", label: "Global Footprints", icon: <Globe size={16} /> },
  ];

  return (
    <DashboardShell
      user={user}
      roleLabel="Coordinator"
      accentColor="#0ea5e9"
      navItems={navItems}
      activeTab={tab}
      onTabChange={setTab}
      onLogout={onLogout}
      dark={dark}
      onToggleTheme={onToggleTheme}
    >
      {tab === "overview" && (
        <div>
          <div className="page-head"><div><h1>Coordinator Dashboard</h1><p>Manage student directory and public campus portal content.</p></div></div>
          <div className="stat-grid">
            <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Registered Students</span></div><div className="stat-value tabular-nums">{students.length}</div></div>
            <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Verified Profiles</span></div><div className="stat-value tabular-nums">{students.filter((s) => s.verificationStatus === "VERIFIED").length}</div></div>
            <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Placed Students</span></div><div className="stat-value tabular-nums">{students.filter((s) => s.placedCompany).length}</div></div>
          </div>
        </div>
      )}

      {tab === "students" && (
        <div className="panel-card">
          <div className="panel-card-header"><h3>Student Directory ({students.length})</h3></div>
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Name</th><th>Branch / CGPA</th><th>Docs</th><th>Placement</th><th>Actions</th></tr></thead>
              <tbody>
                {students.map((s) => (
                  <tr key={s.id}>
                    <td><strong>{s.name}</strong><div className="muted-text">{s.email}</div></td>
                    <td>{s.department || "-"} • {s.cgpa || "-"}</td>
                    <td><span className={`pill ${s.verificationStatus === "VERIFIED" ? "pill-emerald" : "pill-amber"}`}>{s.verificationStatus || "PENDING"}</span></td>
                    <td>{s.placedCompany ? `${s.placedCompany} (${s.placedCtc} LPA)` : "Unplaced"}</td>
                    <td>
                      <div className="head-actions">
                        <button className="btn-secondary" style={{ padding: "5px 10px", fontSize: 12 }} onClick={() => viewProfile(s)}><Eye size={13} /> Inspect</button>
                        <button className="btn-danger" style={{ padding: "5px 10px", fontSize: 12 }} onClick={() => deleteStudent(s.id)}><Trash2 size={13} /></button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {["announcements", "companies", "drives", "partnerships", "global"].includes(tab) && (
        <ContentSection type={tab} coordUserId={user?.userId} />
      )}

      {inspectProfile && (
        <div className="cmd-backdrop" onClick={() => setInspectProfile(null)}>
          <div className="cmd-modal" style={{ padding: 24 }} onClick={(e) => e.stopPropagation()}>
            <div className="toolbar-row" style={{ marginBottom: 14 }}>
              <h2>{inspectProfile.name}</h2>
              <button className="icon-btn" onClick={() => setInspectProfile(null)}><X size={16} /></button>
            </div>
            <div className="form-grid">
              <div><strong>Email:</strong> {inspectProfile.email}</div>
              <div><strong>Phone:</strong> {inspectProfile.phone || "-"}</div>
              <div><strong>Branch:</strong> {inspectProfile.department || "-"}</div>
              <div><strong>CGPA:</strong> {inspectProfile.cgpa || "-"}</div>
              <div><strong>10th / 12th:</strong> {inspectProfile.score10 || "-"}% / {inspectProfile.score12 || "-"}%</div>
              <div><strong>Grad Year:</strong> {inspectProfile.gradYear || "-"}</div>
              <div style={{ gridColumn: "1/-1" }}><strong>Tech Skills:</strong> {inspectProfile.techSkills || "-"}</div>
              <div style={{ gridColumn: "1/-1" }}><strong>Soft Skills:</strong> {inspectProfile.softSkills || "-"}</div>
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
