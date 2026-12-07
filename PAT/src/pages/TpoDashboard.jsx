import { useState, useEffect } from "react";
import {
  BarChart3, CheckCircle2, Building2, Kanban, CalendarClock,
  Code2, ShieldCheck, FileSpreadsheet, FileText, Download, Plus, Award, Trash2
} from "lucide-react";
import {
  ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip, PieChart, Pie, Cell, Legend
} from "recharts";
import DashboardShell from "../components/DashboardShell";
import KanbanBoard from "../components/KanbanBoard";
import { StatSkeleton, EmptyState } from "../components/Skeletons";
import { apiFetch, apiJson, downloadFile, resolveAssetUrl } from "../services/api";
import { useToast } from "../context/ToastContext";

const DEPARTMENTS = ["CSE", "ISE", "ECE", "EEE", "MECH", "CIVIL", "AIML", "DS"];
const PROCESS_ROUNDS = ["Aptitude Test", "Coding Round", "Technical Interview", "HR Interview", "Group Discussion"];
const PIE_COLORS = ["#6366f1", "#10b981", "#f59e0b", "#64748b"];

export default function TpoDashboard({ user, onLogout, dark, onToggleTheme }) {
  const toast = useToast();
  const [tab, setTab] = useState("analytics");
  const [loading, setLoading] = useState(true);

  const [analytics, setAnalytics] = useState(null);
  const [branchFilter, setBranchFilter] = useState("ALL");
  const [batchFilter, setBatchFilter] = useState("ALL");

  const [drives, setDrives] = useState([]);
  const [verifications, setVerifications] = useState([]);
  const [slots, setSlots] = useState([]);
  const [readiness, setReadiness] = useState(null);
  const [offers, setOffers] = useState([]);

  const [form, setForm] = useState({
    company: "", role: "", jobType: "Full-time", ctc: "", stipend: "", location: "", companyType: "Product-based",
    driveDate: "", driveTime: "", venue: "", driveMode: "Offline",
    minCgpa: "7.0", maxBacklogs: "0", tenthPercent: "70", twelfthPercent: "70", gapYears: "0",
    eligibleBranches: ["CSE", "ISE"], graduationYear: "2026", requiredSkills: "Java,SQL",
    rounds: ["Aptitude Test", "Technical Interview", "HR Interview"],
    jobDescription: "", registrationDeadline: "", bondDetails: "", sendEmailAlert: true,
  });

  const [slotForm, setSlotForm] = useState({
    driveId: "", roundName: "Technical Interview 1", panelName: "Panel Alpha",
    meetingLink: "https://meet.google.com/", location: "Placement Block", startTime: "", endTime: "",
  });

  const [offerForm, setOfferForm] = useState({
    studentId: "", driveId: "", ctc: "", joiningDate: "2026-07-01", location: "Bangalore",
  });
  const [offerFile, setOfferFile] = useState(null);

  const [testForm, setTestForm] = useState({
    title: "", category: "TECHNICAL", durationMinutes: 30, targetBranches: "ALL",
    prompt: "", optionA: "", optionB: "", optionC: "", optionD: "", correctAnswer: "A",
  });

  async function loadAll() {
    setLoading(true);
    try {
      const qs = new URLSearchParams();
      if (branchFilter !== "ALL") qs.set("branch", branchFilter);
      if (batchFilter !== "ALL") qs.set("batch", batchFilter);

      const [ov, drv, ver, slt, rdn, off] = await Promise.all([
        apiJson(`/api/analytics/overview?${qs.toString()}`).catch(() => null),
        apiJson("/api/tpo/drives/all").catch(() => []),
        apiJson("/api/verification/students").catch(() => []),
        apiJson("/api/interviews/slots").catch(() => []),
        apiJson("/api/assessments/analytics").catch(() => null),
        apiJson("/api/offers").catch(() => []),
      ]);
      setAnalytics(ov);
      setDrives(Array.isArray(drv) ? drv : []);
      setVerifications(Array.isArray(ver) ? ver : []);
      setSlots(Array.isArray(slt) ? slt : []);
      setReadiness(rdn);
      setOffers(Array.isArray(off) ? off : []);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll();
  }, [branchFilter, batchFilter]);

  async function createDrive(e) {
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
          ctc: form.ctc ? Number(form.ctc) : null,
          stipend: form.stipend ? Number(form.stipend) : null,
          minCgpa: form.minCgpa ? Number(form.minCgpa) : 0,
          maxBacklogs: Number(form.maxBacklogs || 0),
          tenthPercent: form.tenthPercent ? Number(form.tenthPercent) : 0,
          twelfthPercent: form.twelfthPercent ? Number(form.twelfthPercent) : 0,
          gapYears: Number(form.gapYears || 0),
          graduationYear: Number(form.graduationYear || 2026),
          eligibleBranches: form.eligibleBranches.join(","),
          rounds: form.rounds.join(","),
          status: "Open",
        }),
      });
      toast.success(`Drive created for ${form.company}! Eligible students notified.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function approveDrive(id) {
    try {
      await apiJson(`/api/tpo/drive/${id}/approve`, { method: "PUT" });
      toast.success("Drive approved & eligible students notified.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function rejectDrive(id) {
    try {
      await apiJson(`/api/tpo/drive/${id}/reject`, { method: "PUT" });
      toast.info("Drive rejected.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function deleteDrive(id) {
    if (!window.confirm("Delete this drive and its applications?")) return;
    try {
      await apiJson(`/api/tpo/drive/${id}`, { method: "DELETE" });
      toast.info("Drive removed.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function updateStudentVerification(userId, status) {
    const remarks = status === "FLAGGED" ? window.prompt("Enter verification remarks / mismatch reason:", "Marksheet CGPA mismatch") || "" : "Verified by TPO";
    try {
      await apiJson(`/api/verification/students/${userId}`, {
        method: "PUT",
        body: JSON.stringify({ status, remarks }),
      });
      toast.success(`Student marked as ${status}`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function createSlot(e) {
    e.preventDefault();
    if (!slotForm.driveId || !slotForm.startTime) {
      toast.warning("Select a drive and start date/time.");
      return;
    }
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
    if (!offerForm.studentId || !offerForm.driveId) {
      toast.warning("Select student and drive.");
      return;
    }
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
      if (!res.ok) throw new Error(data.message || "Failed to issue offer");
      toast.success(`Digital offer issued to ${data.studentName} (${data.ctc} LPA)!`);
      setOfferFile(null);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function createAssessment(e) {
    e.preventDefault();
    if (!testForm.title || !testForm.prompt) {
      toast.warning("Title and at least one question prompt are required.");
      return;
    }
    try {
      await apiJson("/api/assessments", {
        method: "POST",
        body: JSON.stringify({
          title: testForm.title,
          category: testForm.category,
          durationMinutes: Number(testForm.durationMinutes),
          targetBranches: testForm.targetBranches,
          passingMarks: 10,
          questions: [{
            questionType: "MCQ",
            prompt: testForm.prompt,
            optionA: testForm.optionA || "Option A",
            optionB: testForm.optionB || "Option B",
            optionC: testForm.optionC || "Option C",
            optionD: testForm.optionD || "Option D",
            correctAnswer: testForm.correctAnswer,
            marks: 20,
          }],
        }),
      });
      toast.success("Mock Assessment published to students!");
      setTestForm({ title: "", category: "TECHNICAL", durationMinutes: 30, targetBranches: "ALL", prompt: "", optionA: "", optionB: "", optionC: "", optionD: "", correctAnswer: "A" });
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  const pendingDrives = drives.filter((d) => d.status === "Pending Approval");
  const openDrives = drives.filter((d) => d.status !== "Pending Approval" && d.status !== "Rejected");

  const navItems = [
    { id: "analytics", label: "Executive Analytics", icon: <BarChart3 size={16} /> },
    { id: "approvals", label: "Job Approvals", icon: <CheckCircle2 size={16} />, badge: pendingDrives.length },
    { id: "drives", label: "Drives & Eligibility", icon: <Building2 size={16} /> },
    { id: "kanban", label: "Hiring Kanban", icon: <Kanban size={16} /> },
    { id: "interviews", label: "Interview Slots", icon: <CalendarClock size={16} /> },
    { id: "arena", label: "Readiness Arena", icon: <Code2 size={16} /> },
    { id: "verification", label: "Verification & Offers", icon: <ShieldCheck size={16} /> },
  ];

  const exportQs = `?branch=${encodeURIComponent(branchFilter)}&batch=${encodeURIComponent(batchFilter)}`;

  return (
    <DashboardShell
      user={user}
      roleLabel="TPO Admin"
      accentColor="#10b981"
      navItems={navItems}
      activeTab={tab}
      onTabChange={setTab}
      onLogout={onLogout}
      dark={dark}
      onToggleTheme={onToggleTheme}
      commandExtras={[
        {
          id: "exp-xlsx",
          label: "Export NAAC/NBA Master Excel (.xlsx)",
          group: "Exports",
          icon: <FileSpreadsheet size={14} />,
          action: () => downloadFile(`/api/analytics/export/excel${exportQs}`, "PAT_NAAC_NBA_Master_Report.xlsx"),
        },
        {
          id: "exp-pdf",
          label: "Export Placement Summary PDF (.pdf)",
          group: "Exports",
          icon: <FileText size={14} />,
          action: () => downloadFile(`/api/analytics/export/pdf${exportQs}`, "PAT_Placement_Summary_Report.pdf"),
        },
      ]}
    >
      {/* EXECUTIVE ANALYTICS & NAAC EXPORTS */}
      {tab === "analytics" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Executive Placement Analytics &amp; NAAC/NBA Reports</h1>
              <p>Live campus conversion metrics, CTC distributions, risk alerts, and one-click institutional exports.</p>
            </div>
            <div className="head-actions">
              <select className="select-input" style={{ width: 130 }} value={branchFilter} onChange={(e) => setBranchFilter(e.target.value)}>
                <option value="ALL">All Branches</option>
                {DEPARTMENTS.map((d) => <option key={d} value={d}>{d}</option>)}
              </select>
              <select className="select-input" style={{ width: 120 }} value={batchFilter} onChange={(e) => setBatchFilter(e.target.value)}>
                <option value="ALL">All Batches</option>
                {["2025", "2026", "2027"].map((y) => <option key={y} value={y}>{y}</option>)}
              </select>
              <button className="btn-emerald" onClick={() => downloadFile(`/api/analytics/export/excel${exportQs}`, "PAT_NAAC_NBA_Master_Report.xlsx").then(() => toast.success("Excel downloaded!")).catch((e) => toast.error(e.message))}>
                <FileSpreadsheet size={14} /> .XLSX
              </button>
              <button className="btn-secondary" onClick={() => downloadFile(`/api/analytics/export/csv${exportQs}`, "PAT_Shortlist_Export.csv").then(() => toast.success("CSV downloaded!")).catch((e) => toast.error(e.message))}>
                <Download size={14} /> .CSV
              </button>
              <button className="btn-primary" onClick={() => downloadFile(`/api/analytics/export/pdf${exportQs}`, "PAT_Placement_Summary_Report.pdf").then(() => toast.success("PDF report downloaded!")).catch((e) => toast.error(e.message))}>
                <FileText size={14} /> .PDF
              </button>
            </div>
          </div>

          {loading || !analytics ? (
            <StatSkeleton count={4} />
          ) : (
            <>
              <div className="stat-grid">
                <div className="stat-card">
                  <div className="stat-card-top"><span className="stat-title">Placement Rate</span></div>
                  <div className="stat-value tabular-nums">{analytics.placementRate}%</div>
                  <div className="stat-sub">{analytics.placedStudents} of {analytics.totalStudents} students placed</div>
                </div>
                <div className="stat-card">
                  <div className="stat-card-top"><span className="stat-title">Highest / Median CTC</span></div>
                  <div className="stat-value tabular-nums">{analytics.highestCtc} / {analytics.medianCtc}</div>
                  <div className="stat-sub">LPA • Average {analytics.averageCtc} LPA</div>
                </div>
                <div className="stat-card">
                  <div className="stat-card-top"><span className="stat-title">Active Drives</span></div>
                  <div className="stat-value tabular-nums">{analytics.activeDrives}</div>
                  <div className="stat-sub">{analytics.totalApplications} total applications</div>
                </div>
                <div className="stat-card">
                  <div className="stat-card-top"><span className="stat-title">Unplaced Risk Alerts</span></div>
                  <div className="stat-value tabular-nums" style={{ color: "var(--amber)" }}>{analytics.riskAlerts?.length || 0}</div>
                  <div className="stat-sub">students flagged for readiness</div>
                </div>
              </div>

              <div className="grid-2">
                <div className="panel-card">
                  <div className="panel-card-header"><h3>Branch-Wise Placement % &amp; Avg CTC</h3></div>
                  <div style={{ height: 260 }}>
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={analytics.branchStats || []}>
                        <XAxis dataKey="branch" tick={{ fontSize: 12 }} />
                        <YAxis tick={{ fontSize: 12 }} />
                        <Tooltip />
                        <Legend />
                        <Bar dataKey="placementRate" name="Placement %" fill="#6366f1" radius={[6, 6, 0, 0]} />
                        <Bar dataKey="avgCtc" name="Avg CTC (LPA)" fill="#10b981" radius={[6, 6, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>

                <div className="panel-card">
                  <div className="panel-card-header"><h3>Offer Tier Distribution</h3></div>
                  <div style={{ height: 260 }}>
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie data={analytics.tierDistribution || []} dataKey="count" nameKey="tier" cx="50%" cy="50%" outerRadius={85} label>
                          {(analytics.tierDistribution || []).map((_, idx) => (
                            <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                          ))}
                        </Pie>
                        <Tooltip />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                </div>
              </div>

              <div className="grid-2">
                <div className="panel-card">
                  <div className="panel-card-header"><h3>Company Hiring Breakdown</h3></div>
                  <div className="table-wrap">
                    <table className="data-table">
                      <thead><tr><th>Company</th><th>CTC (LPA)</th><th>Applicants</th><th>Offers</th></tr></thead>
                      <tbody>
                        {(analytics.companyBreakdown || []).map((c, i) => (
                          <tr key={i}>
                            <td><strong>{c.company}</strong></td>
                            <td className="tabular-nums">{c.ctc}</td>
                            <td className="tabular-nums">{c.applicants}</td>
                            <td><span className="pill pill-emerald">{c.offers}</span></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>

                <div className="panel-card">
                  <div className="panel-card-header"><h3>Unplaced Student Risk Alerts</h3></div>
                  {(analytics.riskAlerts || []).length === 0 ? (
                    <EmptyState icon="🎉" title="Zero risk alerts" description="All filtered students are placed or on track." />
                  ) : (
                    <div className="stack-md">
                      {analytics.riskAlerts.map((r) => (
                        <div key={r.studentId} className="list-card">
                          <div>
                            <strong>{r.name}</strong> ({r.department} • CGPA {r.cgpa})
                            <div className="muted-text">{(r.reasons || []).join(" • ")}</div>
                          </div>
                          <span className={`pill ${r.riskLevel === "HIGH" ? "pill-danger" : "pill-amber"}`}>{r.riskLevel}</span>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </>
          )}
        </div>
      )}

      {/* JOB APPROVALS */}
      {tab === "approvals" && (
        <div>
          <div className="page-head">
            <div><h1>Recruiter Job Approvals</h1><p>Approve HR-submitted job drives to automatically trigger eligibility alerts.</p></div>
          </div>
          {pendingDrives.length === 0 ? (
            <EmptyState icon="✅" title="All caught up" description="No recruiter postings are awaiting TPO approval." />
          ) : (
            <div className="stack-md">
              {pendingDrives.map((d) => (
                <div key={d.id} className="panel-card" style={{ marginBottom: 0 }}>
                  <div className="toolbar-row">
                    <div>
                      <h3>{d.role} @ {d.company}</h3>
                      <div className="muted-text">
                        CTC: {d.ctc} LPA • Min CGPA: {d.minCgpa} • Branches: {d.eligibleBranches} • Date: {d.driveDate}
                      </div>
                    </div>
                    <div className="head-actions">
                      <button className="btn-emerald" onClick={() => approveDrive(d.id)}>Approve &amp; Notify</button>
                      <button className="btn-danger" onClick={() => rejectDrive(d.id)}>Reject</button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* DRIVES & DYNAMIC RULE BUILDER */}
      {tab === "drives" && (
        <div className="stack-lg">
          <div className="page-head">
            <div><h1>Dynamic Eligibility Rule Builder &amp; Drives</h1><p>Define automated CGPA, 10th/12th, backlog, branch, and skill tag rules.</p></div>
          </div>

          <form className="panel-card stack-md" onSubmit={createDrive}>
            <h3>Create New Placement Drive</h3>
            <div className="form-grid">
              <div className="field-group"><label>Company *</label><input className="input" value={form.company} onChange={(e) => setForm((p) => ({ ...p, company: e.target.value }))} placeholder="Stripe" required /></div>
              <div className="field-group"><label>Role *</label><input className="input" value={form.role} onChange={(e) => setForm((p) => ({ ...p, role: e.target.value }))} placeholder="SDE-1" required /></div>
              <div className="field-group"><label>CTC (LPA)</label><input className="input" type="number" step="0.1" value={form.ctc} onChange={(e) => setForm((p) => ({ ...p, ctc: e.target.value }))} placeholder="18.0" /></div>
              <div className="field-group"><label>Location</label><input className="input" value={form.location} onChange={(e) => setForm((p) => ({ ...p, location: e.target.value }))} placeholder="Bangalore" /></div>
              <div className="field-group"><label>Drive Date *</label><input className="input" type="date" value={form.driveDate} onChange={(e) => setForm((p) => ({ ...p, driveDate: e.target.value }))} required /></div>
              <div className="field-group"><label>Registration Deadline</label><input className="input" type="date" value={form.registrationDeadline} onChange={(e) => setForm((p) => ({ ...p, registrationDeadline: e.target.value }))} /></div>
              <div className="field-group"><label>Min CGPA</label><input className="input" type="number" step="0.1" value={form.minCgpa} onChange={(e) => setForm((p) => ({ ...p, minCgpa: e.target.value }))} /></div>
              <div className="field-group"><label>10th % Threshold</label><input className="input" type="number" step="0.1" value={form.tenthPercent} onChange={(e) => setForm((p) => ({ ...p, tenthPercent: e.target.value }))} /></div>
              <div className="field-group"><label>12th % Threshold</label><input className="input" type="number" step="0.1" value={form.twelfthPercent} onChange={(e) => setForm((p) => ({ ...p, twelfthPercent: e.target.value }))} /></div>
              <div className="field-group"><label>Max Active Backlogs</label><input className="input" type="number" min="0" value={form.maxBacklogs} onChange={(e) => setForm((p) => ({ ...p, maxBacklogs: e.target.value }))} /></div>
              <div className="field-group"><label>Graduation Year</label><input className="input" type="number" value={form.graduationYear} onChange={(e) => setForm((p) => ({ ...p, graduationYear: e.target.value }))} /></div>
              <div className="field-group"><label>Mandatory Skill Tags</label><input className="input" value={form.requiredSkills} onChange={(e) => setForm((p) => ({ ...p, requiredSkills: e.target.value }))} placeholder="Java,Spring Boot,SQL" /></div>
            </div>

            <div className="field-group">
              <label>Allowed Branches</label>
              <div className="chip-wrap">
                {DEPARTMENTS.map((dept) => {
                  const checked = form.eligibleBranches.includes(dept);
                  return (
                    <label key={dept} className={`check-chip ${checked ? "checked" : ""}`}>
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={(e) =>
                          setForm((p) => ({
                            ...p,
                            eligibleBranches: e.target.checked
                              ? [...p.eligibleBranches, dept]
                              : p.eligibleBranches.filter((d) => d !== dept),
                          }))
                        }
                      />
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
                      <input
                        type="checkbox"
                        checked={checked}
                        onChange={(e) =>
                          setForm((p) => ({
                            ...p,
                            rounds: e.target.checked ? [...p.rounds, r] : p.rounds.filter((x) => x !== r),
                          }))
                        }
                      />
                      {r}
                    </label>
                  );
                })}
              </div>
            </div>

            <div className="field-group">
              <label>Job Description (Used by AI Resume ATS Scorer)</label>
              <textarea className="textarea" value={form.jobDescription} onChange={(e) => setForm((p) => ({ ...p, jobDescription: e.target.value }))} placeholder="Paste full JD responsibilities & tech stack..." />
            </div>

            <button className="btn-primary" type="submit"><Plus size={15} /> Publish Drive &amp; Run Eligibility Matching</button>
          </form>

          <div className="panel-card">
            <div className="panel-card-header"><h3>Active &amp; Closed Drives ({openDrives.length})</h3></div>
            <div className="stack-md">
              {openDrives.map((d) => (
                <div key={d.id} className="list-card">
                  <div>
                    <strong>{d.company} — {d.role}</strong> <span className="pill pill-indigo">{d.offerTier || "REGULAR"}</span>
                    <div className="muted-text">
                      {d.ctc} LPA • Min CGPA {d.minCgpa} • {d.eligibleBranches} • Skills: {d.requiredSkills || "Any"}
                    </div>
                  </div>
                  <div className="head-actions">
                    <button className="btn-secondary" onClick={() => setTab("kanban")}>Open Kanban</button>
                    <button className="btn-danger" onClick={() => deleteDrive(d.id)}><Trash2 size={14} /></button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {/* KANBAN PIPELINE */}
      {tab === "kanban" && (
        <div>
          <div className="page-head">
            <div><h1>Visual Hiring Pipeline Kanban</h1><p>Drag candidates across rounds to update MySQL, log audit trails, and trigger instant alerts.</p></div>
          </div>
          <KanbanBoard drives={openDrives} />
        </div>
      )}

      {/* INTERVIEW SLOTS */}
      {tab === "interviews" && (
        <div className="stack-lg">
          <div className="page-head">
            <div><h1>Interview Slot Publisher</h1><p>Publish interview panels and monitor student self-bookings.</p></div>
          </div>

          <form className="panel-card stack-md" onSubmit={createSlot}>
            <h3>Publish New Interview Slot</h3>
            <div className="form-grid">
              <div className="field-group">
                <label>Drive</label>
                <select className="select-input" value={slotForm.driveId} onChange={(e) => setSlotForm((p) => ({ ...p, driveId: e.target.value }))} required>
                  <option value="">Select Drive</option>
                  {openDrives.map((d) => <option key={d.id} value={d.id}>{d.company} — {d.role}</option>)}
                </select>
              </div>
              <div className="field-group"><label>Round Name</label><input className="input" value={slotForm.roundName} onChange={(e) => setSlotForm((p) => ({ ...p, roundName: e.target.value }))} /></div>
              <div className="field-group"><label>Panel Name</label><input className="input" value={slotForm.panelName} onChange={(e) => setSlotForm((p) => ({ ...p, panelName: e.target.value }))} /></div>
              <div className="field-group"><label>Meeting Link</label><input className="input" value={slotForm.meetingLink} onChange={(e) => setSlotForm((p) => ({ ...p, meetingLink: e.target.value }))} /></div>
              <div className="field-group"><label>Start Time</label><input className="input" type="datetime-local" value={slotForm.startTime} onChange={(e) => setSlotForm((p) => ({ ...p, startTime: e.target.value }))} required /></div>
              <div className="field-group"><label>End Time</label><input className="input" type="datetime-local" value={slotForm.endTime} onChange={(e) => setSlotForm((p) => ({ ...p, endTime: e.target.value }))} /></div>
            </div>
            <button className="btn-primary" type="submit">Publish Slot</button>
          </form>

          <div className="panel-card">
            <h3>All Scheduled Slots ({slots.length})</h3>
            <div className="table-wrap">
              <table className="data-table">
                <thead><tr><th>Company / Round</th><th>Time</th><th>Panel</th><th>Booked By</th><th>Status</th><th>ICS</th></tr></thead>
                <tbody>
                  {slots.map((s) => (
                    <tr key={s.id}>
                      <td><strong>{s.company}</strong> — {s.roundName}</td>
                      <td>{new Date(s.startTime).toLocaleString()}</td>
                      <td>{s.panelName}</td>
                      <td>{s.bookedStudentName || "Open"}</td>
                      <td><span className={`pill ${s.status === "BOOKED" ? "pill-emerald" : "pill-indigo"}`}>{s.status}</span></td>
                      <td>
                        <button className="btn-secondary" onClick={() => downloadFile(`/api/interviews/slots/${s.id}/ics`, `slot-${s.id}.ics`)}>
                          .ICS
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* MOCK ARENA BUILDER & LEADERBOARD */}
      {tab === "arena" && (
        <div className="stack-lg">
          <div className="page-head">
            <div><h1>Mock Assessment Arena &amp; Readiness Analytics</h1><p>Publish aptitude/coding drills and view student readiness rankings.</p></div>
          </div>

          <div className="grid-2">
            <form className="panel-card stack-md" onSubmit={createAssessment}>
              <h3>Publish Assessment</h3>
              <div className="field-group"><label>Assessment Title</label><input className="input" value={testForm.title} onChange={(e) => setTestForm((p) => ({ ...p, title: e.target.value }))} placeholder="System Design & SQL Mock" required /></div>
              <div className="form-grid">
                <div className="field-group"><label>Category</label>
                  <select className="select-input" value={testForm.category} onChange={(e) => setTestForm((p) => ({ ...p, category: e.target.value }))}>
                    <option value="TECHNICAL">TECHNICAL</option>
                    <option value="APTITUDE">APTITUDE</option>
                    <option value="CODING">CODING</option>
                  </select>
                </div>
                <div className="field-group"><label>Duration (mins)</label><input className="input" type="number" value={testForm.durationMinutes} onChange={(e) => setTestForm((p) => ({ ...p, durationMinutes: e.target.value }))} /></div>
              </div>
              <div className="field-group"><label>Question Prompt</label><textarea className="textarea" value={testForm.prompt} onChange={(e) => setTestForm((p) => ({ ...p, prompt: e.target.value }))} required /></div>
              <div className="form-grid">
                <input className="input" placeholder="Option A" value={testForm.optionA} onChange={(e) => setTestForm((p) => ({ ...p, optionA: e.target.value }))} />
                <input className="input" placeholder="Option B" value={testForm.optionB} onChange={(e) => setTestForm((p) => ({ ...p, optionB: e.target.value }))} />
                <input className="input" placeholder="Option C" value={testForm.optionC} onChange={(e) => setTestForm((p) => ({ ...p, optionC: e.target.value }))} />
                <input className="input" placeholder="Option D" value={testForm.optionD} onChange={(e) => setTestForm((p) => ({ ...p, optionD: e.target.value }))} />
              </div>
              <div className="field-group"><label>Correct Option</label>
                <select className="select-input" value={testForm.correctAnswer} onChange={(e) => setTestForm((p) => ({ ...p, correctAnswer: e.target.value }))}>
                  {["A", "B", "C", "D"].map((o) => <option key={o} value={o}>{o}</option>)}
                </select>
              </div>
              <button className="btn-primary" type="submit">Publish Mock Test</button>
            </form>

            <div className="panel-card">
              <h3>Readiness Leaderboard</h3>
              {!readiness || !(readiness.leaderboard || []).length ? (
                <EmptyState icon="📊" title="No submissions yet" description="Student scores appear here once tests are attempted." />
              ) : (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead><tr><th>Student</th><th>Attempts</th><th>Avg Score</th></tr></thead>
                    <tbody>
                      {readiness.leaderboard.map((r) => (
                        <tr key={r.studentId}>
                          <td><strong>{r.studentName}</strong><div className="muted-text">{r.studentEmail}</div></td>
                          <td className="tabular-nums">{r.attempts}</td>
                          <td><span className="pill pill-emerald">{r.avgScorePct}%</span></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* STUDENT VERIFICATION & DIGITAL OFFER VAULT */}
      {tab === "verification" && (
        <div className="stack-lg">
          <div className="page-head">
            <div><h1>Academic Verification &amp; Digital Offer Letter Vault</h1><p>Verify student marksheets and issue official offer letters with CTC parsing.</p></div>
          </div>

          <div className="panel-card">
            <div className="panel-card-header"><h3>Student Document Verification ({verifications.length})</h3></div>
            <div className="table-wrap">
              <table className="data-table">
                <thead><tr><th>Student</th><th>Branch / CGPA</th><th>10th / 12th</th><th>Docs</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                  {verifications.map((v) => (
                    <tr key={v.userId}>
                      <td><strong>{v.name}</strong><div className="muted-text">{v.email}</div></td>
                      <td>{v.department || "-"} • {v.cgpa || "-"}</td>
                      <td>{v.score10 || "-"}% / {v.score12 || "-"}%</td>
                      <td>
                        {resolveAssetUrl(v.resumeUrl) && <a href={resolveAssetUrl(v.resumeUrl)} target="_blank" rel="noreferrer" className="mini-link">CV</a>}{" "}
                        {resolveAssetUrl(v.marksheet10Url) && <a href={resolveAssetUrl(v.marksheet10Url)} target="_blank" rel="noreferrer" className="mini-link">10th</a>}
                      </td>
                      <td>
                        <span className={`pill ${v.verificationStatus === "VERIFIED" ? "pill-emerald" : v.verificationStatus === "FLAGGED" ? "pill-danger" : "pill-amber"}`}>
                          {v.verificationStatus}
                        </span>
                      </td>
                      <td>
                        <div className="head-actions">
                          <button className="btn-emerald" onClick={() => updateStudentVerification(v.userId, "VERIFIED")}>Verify</button>
                          <button className="btn-danger" onClick={() => updateStudentVerification(v.userId, "FLAGGED")}>Flag</button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="grid-2">
            <form className="panel-card stack-md" onSubmit={issueOffer}>
              <h3><Award size={16} /> Issue Digital Offer Letter</h3>
              <div className="field-group">
                <label>Student</label>
                <select className="select-input" value={offerForm.studentId} onChange={(e) => setOfferForm((p) => ({ ...p, studentId: e.target.value }))} required>
                  <option value="">Select Student</option>
                  {verifications.map((v) => <option key={v.userId} value={v.userId}>{v.name} ({v.department || "Student"})</option>)}
                </select>
              </div>
              <div className="field-group">
                <label>Drive</label>
                <select className="select-input" value={offerForm.driveId} onChange={(e) => setOfferForm((p) => ({ ...p, driveId: e.target.value }))} required>
                  <option value="">Select Drive</option>
                  {openDrives.map((d) => <option key={d.id} value={d.id}>{d.company} — {d.role} ({d.ctc} LPA)</option>)}
                </select>
              </div>
              <div className="form-grid">
                <div className="field-group"><label>CTC (LPA, or auto-parsed from PDF)</label><input className="input" type="number" step="0.1" value={offerForm.ctc} onChange={(e) => setOfferForm((p) => ({ ...p, ctc: e.target.value }))} /></div>
                <div className="field-group"><label>Joining Date</label><input className="input" type="date" value={offerForm.joiningDate} onChange={(e) => setOfferForm((p) => ({ ...p, joiningDate: e.target.value }))} /></div>
              </div>
              <div className="field-group">
                <label>Offer Letter PDF (Optional)</label>
                <input className="input" type="file" accept=".pdf" onChange={(e) => setOfferFile(e.target.files?.[0] || null)} />
              </div>
              <button className="btn-primary" type="submit">Issue Digital Offer</button>
            </form>

            <div className="panel-card">
              <h3>Issued Offers ({offers.length})</h3>
              <div className="stack-md">
                {offers.map((o) => (
                  <div key={o.id} className="list-card">
                    <div>
                      <strong>{o.studentName}</strong> → {o.company} ({o.ctc} LPA)
                      <div className="muted-text">{o.role} • Tier: {o.offerTier}</div>
                    </div>
                    <span className={`pill ${o.status === "ACCEPTED" ? "pill-emerald" : o.status === "DECLINED" ? "pill-danger" : "pill-amber"}`}>
                      {o.status}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </DashboardShell>
  );
}
