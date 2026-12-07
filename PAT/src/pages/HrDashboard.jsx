import { useState, useEffect } from "react";
import {
  LayoutDashboard, PlusCircle, Briefcase, Kanban, Users,
  CalendarClock, Award, Download, FileText, Trash2
} from "lucide-react";
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from "recharts";
import DashboardShell from "../components/DashboardShell";
import KanbanBoard from "../components/KanbanBoard";
import { StatSkeleton, EmptyState } from "../components/Skeletons";
import { apiFetch, apiJson, downloadFile, resolveAssetUrl } from "../services/api";
import { useToast } from "../context/ToastContext";

const DEPARTMENTS = ["CSE", "ISE", "ECE", "EEE", "MECH", "CIVIL", "AIML", "DS"];
const PROCESS_ROUNDS = ["Aptitude Test", "Coding Round", "Technical Interview", "HR Interview"];

export default function HrDashboard({ user, onLogout, dark, onToggleTheme }) {
  const toast = useToast();
  const [tab, setTab] = useState("overview");
  const [loading, setLoading] = useState(true);
  const [jobs, setJobs] = useState([]);
  const [applications, setApplications] = useState([]);
  const [selectedDriveId, setSelectedDriveId] = useState("");
  const [slots, setSlots] = useState([]);
  const [offers, setOffers] = useState([]);

  const [form, setForm] = useState({
    company: "", role: "", jobType: "Full-time", ctc: "", location: "Bangalore",
    driveDate: "", driveTime: "10:00", venue: "Virtual Panel", driveMode: "Online",
    minCgpa: "7.5", maxBacklogs: "0", tenthPercent: "70", twelfthPercent: "70",
    eligibleBranches: ["CSE", "ISE"], graduationYear: "2026", requiredSkills: "Java,React,SQL",
    rounds: ["Coding Round", "Technical Interview", "HR Interview"],
    jobDescription: "", registrationDeadline: "", sendEmailAlert: true,
  });

  const [slotForm, setSlotForm] = useState({
    driveId: "", roundName: "Technical Interview 1", panelName: "HR / Engineering Panel",
    meetingLink: "https://meet.google.com/", location: "Virtual", startTime: "", endTime: "",
  });

  const [offerForm, setOfferForm] = useState({
    studentId: "", driveId: "", ctc: "", joiningDate: "2026-07-15", location: "Bangalore",
  });
  const [offerFile, setOfferFile] = useState(null);

  const userId = user?.userId ?? user?.id;

  async function loadAll() {
    if (!userId) return;
    setLoading(true);
    try {
      const [myJobs, allApps, allSlots, allOffers] = await Promise.all([
        apiJson(`/api/tpo/drives/${userId}`).catch(() => []),
        apiJson("/applications").catch(() => []),
        apiJson("/api/interviews/slots").catch(() => []),
        apiJson("/api/offers").catch(() => []),
      ]);
      const jobList = Array.isArray(myJobs) ? myJobs : [];
      setJobs(jobList);
      const myJobIds = new Set(jobList.map((j) => j.id));
      const filteredApps = (Array.isArray(allApps) ? allApps : []).filter((a) => myJobIds.has(a.driveId));
      setApplications(filteredApps);
      setSlots((Array.isArray(allSlots) ? allSlots : []).filter((s) => myJobIds.has(s.driveId)));
      setOffers((Array.isArray(allOffers) ? allOffers : []).filter((o) => myJobIds.has(o.driveId)));
      if (!selectedDriveId && jobList.length > 0) setSelectedDriveId(String(jobList[0].id));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll();
  }, [userId]);

  async function postJob(e) {
    e.preventDefault();
    if (!form.company || !form.role || !form.driveDate) {
      toast.warning("Company, Role, and Drive Date are required.");
      return;
    }
    try {
      await apiJson("/api/tpo/drive", {
        method: "POST",
        body: JSON.stringify({
          ...form,
          tpoUserId: userId,
          ctc: form.ctc ? Number(form.ctc) : null,
          minCgpa: form.minCgpa ? Number(form.minCgpa) : 0,
          maxBacklogs: Number(form.maxBacklogs || 0),
          tenthPercent: form.tenthPercent ? Number(form.tenthPercent) : 0,
          twelfthPercent: form.twelfthPercent ? Number(form.twelfthPercent) : 0,
          graduationYear: Number(form.graduationYear || 2026),
          eligibleBranches: form.eligibleBranches.join(","),
          rounds: form.rounds.join(","),
          status: "Pending Approval",
        }),
      });
      toast.success("Job submitted for TPO approval!");
      setTab("jobs");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function deleteJob(id) {
    if (!window.confirm("Delete this job posting and its applications?")) return;
    try {
      await apiJson(`/api/tpo/drive/${id}`, { method: "DELETE" });
      toast.info("Job posting deleted.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function quickMoveStage(appId, kanbanStage) {
    try {
      await apiJson(`/api/pipeline/applications/${appId}/stage`, {
        method: "PUT",
        body: JSON.stringify({ kanbanStage, note: `Updated by HR (${user.name})` }),
      });
      toast.success(`Candidate moved to ${kanbanStage}`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function createSlot(e) {
    e.preventDefault();
    try {
      await apiJson("/api/interviews/slots", { method: "POST", body: JSON.stringify(slotForm) });
      toast.success("Interview slot published!");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function issueOffer(e) {
    e.preventDefault();
    try {
      const fd = new FormData();
      fd.append("studentId", offerForm.studentId);
      fd.append("driveId", offerForm.driveId);
      if (offerForm.ctc) fd.append("ctc", offerForm.ctc);
      fd.append("joiningDate", offerForm.joiningDate);
      fd.append("location", offerForm.location);
      if (offerFile) fd.append("file", offerFile);

      const res = await apiFetch("/api/offers", { method: "POST", body: fd });
      const data = await res.json();
      if (!res.ok) throw new Error(data.message || "Offer issuance failed");
      toast.success(`Offer rolled out to ${data.studentName}!`);
      setOfferFile(null);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  const stageChartData = ["APPLIED", "SHORTLISTED", "TEST", "TECH_1", "TECH_2", "HR", "OFFER", "REJECTED"].map((st) => ({
    stage: st.replace("_", " "),
    count: applications.filter((a) => (a.kanbanStage || "APPLIED") === st).length,
  }));

  const navItems = [
    { id: "overview", label: "Overview", icon: <LayoutDashboard size={16} /> },
    { id: "post-job", label: "Post New Job", icon: <PlusCircle size={16} /> },
    { id: "jobs", label: "My Job Postings", icon: <Briefcase size={16} />, badge: jobs.length },
    { id: "kanban", label: "Kanban Pipeline", icon: <Kanban size={16} /> },
    { id: "applications", label: "Candidate Pool", icon: <Users size={16} />, badge: applications.length },
    { id: "interviews", label: "Interview Slots", icon: <CalendarClock size={16} /> },
    { id: "offers", label: "Issue Offers", icon: <Award size={16} /> },
  ];

  const uniqueCandidates = Array.from(
    new Map(applications.map((a) => [a.studentId, { studentId: a.studentId, name: a.studentName, email: a.studentEmail }])).values()
  );

  return (
    <DashboardShell
      user={user}
      roleLabel="Recruiter / HR"
      accentColor="#6366f1"
      navItems={navItems}
      activeTab={tab}
      onTabChange={setTab}
      onLogout={onLogout}
      dark={dark}
      onToggleTheme={onToggleTheme}
    >
      {tab === "overview" && (
        <div>
          <div className="page-head">
            <div><h1>Recruiter Command Center</h1><p>Manage job drives, drag candidates across rounds, and issue digital offers.</p></div>
            <div className="head-actions">
              <button className="btn-secondary" onClick={() => setTab("kanban")}><Kanban size={14} /> Open Kanban</button>
              <button className="btn-primary" onClick={() => setTab("post-job")}><PlusCircle size={14} /> Post a Job</button>
            </div>
          </div>

          {loading ? (
            <StatSkeleton count={4} />
          ) : (
            <div className="stat-grid">
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">My Job Postings</span></div><div className="stat-value tabular-nums">{jobs.length}</div><div className="stat-sub">{jobs.filter((j) => j.status === "Open").length} approved open</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Total Candidates</span></div><div className="stat-value tabular-nums">{applications.length}</div><div className="stat-sub">across your drives</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Interview Slots</span></div><div className="stat-value tabular-nums">{slots.length}</div><div className="stat-sub">{slots.filter((s) => s.status === "BOOKED").length} booked</div></div>
              <div className="stat-card"><div className="stat-card-top"><span className="stat-title">Offers Issued</span></div><div className="stat-value tabular-nums">{offers.length}</div><div className="stat-sub">{offers.filter((o) => o.status === "ACCEPTED").length} accepted</div></div>
            </div>
          )}

          <div className="panel-card">
            <div className="panel-card-header"><h3>Live Candidate Funnel Distribution</h3></div>
            <div style={{ height: 250 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={stageChartData}>
                  <XAxis dataKey="stage" tick={{ fontSize: 11 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 12 }} />
                  <Tooltip />
                  <Bar dataKey="count" fill="#6366f1" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      )}

      {tab === "post-job" && (
        <form className="panel-card stack-md" onSubmit={postJob}>
          <div className="page-head" style={{ marginBottom: 0 }}>
            <div><h1>Post a Job Drive</h1><p>Submitted drives go to the TPO for instant approval &amp; campus broadcast.</p></div>
          </div>
          <div className="form-grid">
            <div className="field-group"><label>Company *</label><input className="input" value={form.company} onChange={(e) => setForm((p) => ({ ...p, company: e.target.value }))} required /></div>
            <div className="field-group"><label>Role *</label><input className="input" value={form.role} onChange={(e) => setForm((p) => ({ ...p, role: e.target.value }))} required /></div>
            <div className="field-group"><label>CTC (LPA)</label><input className="input" type="number" step="0.1" value={form.ctc} onChange={(e) => setForm((p) => ({ ...p, ctc: e.target.value }))} /></div>
            <div className="field-group"><label>Location</label><input className="input" value={form.location} onChange={(e) => setForm((p) => ({ ...p, location: e.target.value }))} /></div>
            <div className="field-group"><label>Drive Date *</label><input className="input" type="date" value={form.driveDate} onChange={(e) => setForm((p) => ({ ...p, driveDate: e.target.value }))} required /></div>
            <div className="field-group"><label>Min CGPA</label><input className="input" type="number" step="0.1" value={form.minCgpa} onChange={(e) => setForm((p) => ({ ...p, minCgpa: e.target.value }))} /></div>
            <div className="field-group"><label>Required Skills</label><input className="input" value={form.requiredSkills} onChange={(e) => setForm((p) => ({ ...p, requiredSkills: e.target.value }))} /></div>
            <div className="field-group"><label>Max Backlogs</label><input className="input" type="number" min="0" value={form.maxBacklogs} onChange={(e) => setForm((p) => ({ ...p, maxBacklogs: e.target.value }))} /></div>
          </div>
          <div className="field-group">
            <label>Allowed Branches</label>
            <div className="chip-wrap">
              {DEPARTMENTS.map((dept) => {
                const checked = form.eligibleBranches.includes(dept);
                return (
                  <label key={dept} className={`check-chip ${checked ? "checked" : ""}`}>
                    <input type="checkbox" checked={checked} onChange={(e) => setForm((p) => ({ ...p, eligibleBranches: e.target.checked ? [...p.eligibleBranches, dept] : p.eligibleBranches.filter((d) => d !== dept) }))} />
                    {dept}
                  </label>
                );
              })}
            </div>
          </div>
          <div className="field-group">
            <label>Selection Rounds</label>
            <div className="chip-wrap">
              {PROCESS_ROUNDS.map((r) => {
                const checked = form.rounds.includes(r);
                return (
                  <label key={r} className={`check-chip ${checked ? "checked" : ""}`}>
                    <input type="checkbox" checked={checked} onChange={(e) => setForm((p) => ({ ...p, rounds: e.target.checked ? [...p.rounds, r] : p.rounds.filter((x) => x !== r) }))} />
                    {r}
                  </label>
                );
              })}
            </div>
          </div>
          <div className="field-group">
            <label>Job Description</label>
            <textarea className="textarea" value={form.jobDescription} onChange={(e) => setForm((p) => ({ ...p, jobDescription: e.target.value }))} placeholder="Enter JD details for ATS matching..." />
          </div>
          <button className="btn-primary" type="submit">Submit Job for TPO Approval</button>
        </form>
      )}

      {tab === "jobs" && (
        <div>
          <div className="page-head"><div><h1>My Job Postings</h1><p>Track approval statuses and jump into candidate pipelines.</p></div></div>
          {jobs.length === 0 ? (
            <EmptyState icon="💼" title="No jobs posted yet" description="Post your first campus role to start receiving eligible applications." actionLabel="Post a Job" onAction={() => setTab("post-job")} />
          ) : (
            <div className="stack-md">
              {jobs.map((j) => (
                <div key={j.id} className="panel-card" style={{ marginBottom: 0 }}>
                  <div className="toolbar-row">
                    <div>
                      <h3>{j.role} @ {j.company}</h3>
                      <div className="muted-text">{j.ctc} LPA • Date: {j.driveDate} • Branches: {j.eligibleBranches}</div>
                    </div>
                    <div className="head-actions">
                      <span className={`pill ${j.status === "Open" ? "pill-emerald" : j.status === "Rejected" ? "pill-danger" : "pill-amber"}`}>{j.status}</span>
                      <button className="btn-secondary" onClick={() => { setSelectedDriveId(String(j.id)); setTab("kanban"); }}>Kanban</button>
                      <button className="btn-secondary" onClick={() => downloadFile(`/api/analytics/export/csv?driveId=${j.id}`, `${j.company}-shortlist.csv`)}>
                        <Download size={14} /> CSV
                      </button>
                      <button className="btn-danger" onClick={() => deleteJob(j.id)}><Trash2 size={14} /></button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {tab === "kanban" && (
        <div>
          <div className="page-head"><div><h1>Candidate Pipeline Kanban</h1><p>Drag candidates between hiring stages or use quick selectors.</p></div></div>
          <KanbanBoard drives={jobs} initialDriveId={selectedDriveId} />
        </div>
      )}

      {tab === "applications" && (
        <div>
          <div className="page-head">
            <div><h1>Candidate Pool &amp; Resume Review</h1><p>Inspect candidate CGPA, ATS score, resumes, and trigger shortlist/reject decisions.</p></div>
          </div>
          {applications.length === 0 ? (
            <EmptyState icon="👥" title="No applications yet" description="Applicants for your posted roles will appear here." />
          ) : (
            <div className="panel-card">
              <div className="table-wrap">
                <table className="data-table">
                  <thead><tr><th>Candidate</th><th>Drive</th><th>CGPA / Branch</th><th>ATS</th><th>Stage</th><th>Resume</th><th>Quick Action</th></tr></thead>
                  <tbody>
                    {applications.map((a) => {
                      const resumeLink = resolveAssetUrl(a.resumeUrl);
                      return (
                        <tr key={a.applicationId}>
                          <td><strong>{a.studentName}</strong><div className="muted-text">{a.studentEmail}</div></td>
                          <td>{a.company} — {a.role}</td>
                          <td>{a.cgpa || "-"} • {a.department || "-"}</td>
                          <td>{a.atsScore != null ? <span className="pill pill-emerald">{a.atsScore}%</span> : "-"}</td>
                          <td><span className="pill pill-indigo">{a.kanbanStage || "APPLIED"}</span></td>
                          <td>
                            {resumeLink ? (
                              <a href={resumeLink} target="_blank" rel="noreferrer" className="btn-secondary" style={{ padding: "5px 10px", fontSize: 12 }}>
                                <FileText size={13} /> View CV
                              </a>
                            ) : <span className="muted-text">No PDF</span>}
                          </td>
                          <td>
                            <div className="head-actions">
                              <button className="btn-emerald" style={{ padding: "5px 10px", fontSize: 12 }} onClick={() => quickMoveStage(a.applicationId, "SHORTLISTED")}>Shortlist</button>
                              <button className="btn-danger" style={{ padding: "5px 10px", fontSize: 12 }} onClick={() => quickMoveStage(a.applicationId, "REJECTED")}>Reject</button>
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {tab === "interviews" && (
        <div className="stack-lg">
          <div className="page-head"><div><h1>Interview Slot Management</h1><p>Publish interview slots and Meet/Zoom links for your drives.</p></div></div>
          <form className="panel-card stack-md" onSubmit={createSlot}>
            <h3>Publish Slot</h3>
            <div className="form-grid">
              <div className="field-group"><label>Drive</label>
                <select className="select-input" value={slotForm.driveId} onChange={(e) => setSlotForm((p) => ({ ...p, driveId: e.target.value }))} required>
                  <option value="">Select Job Drive</option>
                  {jobs.map((j) => <option key={j.id} value={j.id}>{j.company} — {j.role}</option>)}
                </select>
              </div>
              <div className="field-group"><label>Round Name</label><input className="input" value={slotForm.roundName} onChange={(e) => setSlotForm((p) => ({ ...p, roundName: e.target.value }))} /></div>
              <div className="field-group"><label>Panel / Link</label><input className="input" value={slotForm.meetingLink} onChange={(e) => setSlotForm((p) => ({ ...p, meetingLink: e.target.value }))} /></div>
              <div className="field-group"><label>Start Time</label><input className="input" type="datetime-local" value={slotForm.startTime} onChange={(e) => setSlotForm((p) => ({ ...p, startTime: e.target.value }))} required /></div>
              <div className="field-group"><label>End Time</label><input className="input" type="datetime-local" value={slotForm.endTime} onChange={(e) => setSlotForm((p) => ({ ...p, endTime: e.target.value }))} /></div>
            </div>
            <button className="btn-primary" type="submit">Publish Interview Slot</button>
          </form>

          <div className="panel-card">
            <h3>Published Slots ({slots.length})</h3>
            <div className="stack-md">
              {slots.map((s) => (
                <div key={s.id} className="list-card">
                  <div>
                    <strong>{s.company} — {s.roundName}</strong>
                    <div className="muted-text">{new Date(s.startTime).toLocaleString()} • Booked by: {s.bookedStudentName || "Open"}</div>
                  </div>
                  <span className={`pill ${s.status === "BOOKED" ? "pill-emerald" : "pill-indigo"}`}>{s.status}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {tab === "offers" && (
        <div className="grid-2">
          <form className="panel-card stack-md" onSubmit={issueOffer}>
            <h3><Award size={16} /> Roll Out Digital Offer</h3>
            <div className="field-group"><label>Candidate</label>
              <select className="select-input" value={offerForm.studentId} onChange={(e) => setOfferForm((p) => ({ ...p, studentId: e.target.value }))} required>
                <option value="">Select Candidate</option>
                {uniqueCandidates.map((c) => <option key={c.studentId} value={c.studentId}>{c.name} ({c.email})</option>)}
              </select>
            </div>
            <div className="field-group"><label>Drive</label>
              <select className="select-input" value={offerForm.driveId} onChange={(e) => setOfferForm((p) => ({ ...p, driveId: e.target.value }))} required>
                <option value="">Select Drive</option>
                {jobs.map((j) => <option key={j.id} value={j.id}>{j.company} — {j.role}</option>)}
              </select>
            </div>
            <div className="field-group"><label>CTC (LPA)</label><input className="input" type="number" step="0.1" value={offerForm.ctc} onChange={(e) => setOfferForm((p) => ({ ...p, ctc: e.target.value }))} /></div>
            <div className="field-group"><label>Offer Letter PDF (Optional)</label><input className="input" type="file" accept=".pdf" onChange={(e) => setOfferFile(e.target.files?.[0] || null)} /></div>
            <button className="btn-primary" type="submit">Issue Offer Letter</button>
          </form>

          <div className="panel-card">
            <h3>Issued Offers ({offers.length})</h3>
            <div className="stack-md">
              {offers.map((o) => (
                <div key={o.id} className="list-card">
                  <div>
                    <strong>{o.studentName}</strong> — {o.ctc} LPA
                    <div className="muted-text">{o.role} • {o.offerTier}</div>
                  </div>
                  <span className={`pill ${o.status === "ACCEPTED" ? "pill-emerald" : "pill-amber"}`}>{o.status}</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
