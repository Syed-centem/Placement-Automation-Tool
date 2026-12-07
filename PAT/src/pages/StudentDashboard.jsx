import { useState, useEffect, useRef } from "react";
import {
  LayoutDashboard, Briefcase, CheckSquare, Sparkles, CalendarClock,
  Code2, Award, UserCheck, Upload, Download, CheckCircle2, XCircle,
  Lock, Clock, FileText, ExternalLink, Plus, X
} from "lucide-react";
import { ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from "recharts";
import DashboardShell from "../components/DashboardShell";
import KanbanBoard from "../components/KanbanBoard";
import { CardSkeleton, EmptyState, StatSkeleton } from "../components/Skeletons";
import { apiFetch, apiJson, downloadFile, resolveAssetUrl } from "../services/api";
import { useToast } from "../context/ToastContext";

const DEPARTMENTS = ["CSE", "ISE", "ECE", "EEE", "MECH", "CIVIL", "AIML", "DS"];

export default function StudentDashboard({ user, onLogout, dark, onToggleTheme }) {
  const toast = useToast();
  const [tab, setTab] = useState("overview");
  const [loading, setLoading] = useState(true);
  const [profile, setProfile] = useState({
    phone: "", linkedin: "", githubUrl: "", portfolioUrl: "", address: "",
    gradYear: "2026", cgpa: "", department: "", college: "", activeBacklogs: 0, gapYears: 0,
    school10: "", score10: "", year10: "", school12: "", score12: "", year12: "",
    degreeName: "", specialization: "", yearDegree: "", aadharNumber: "", resumeUrl: "",
    verificationStatus: "PENDING", verificationRemarks: "",
    placedCompany: "", placedCtc: 0, placedTier: "NONE", placementFrozen: false,
  });
  const [softSkills, setSoftSkills] = useState([]);
  const [techSkills, setTechSkills] = useState([]);
  const [softInput, setSoftInput] = useState("");
  const [techInput, setTechInput] = useState("");

  const [availableDrives, setAvailableDrives] = useState([]);
  const [appliedDrives, setAppliedDrives] = useState([]);
  const [slots, setSlots] = useState([]);
  const [mySlots, setMySlots] = useState([]);
  const [assessments, setAssessments] = useState([]);
  const [submissions, setSubmissions] = useState([]);
  const [offers, setOffers] = useState([]);
  const [atsHistory, setAtsHistory] = useState([]);

  // ATS State
  const [atsDriveId, setAtsDriveId] = useState("");
  const [atsCustomJd, setAtsCustomJd] = useState("");
  const [atsResult, setAtsResult] = useState(null);
  const [atsLoading, setAtsLoading] = useState(false);
  const atsFileRef = useRef(null);

  // Resume & Marksheet upload refs
  const resumeRef = useRef(null);
  const [uploadingResume, setUploadingResume] = useState(false);

  // Active Mock Test Arena State
  const [activeTest, setActiveTest] = useState(null);
  const [testAnswers, setTestAnswers] = useState({});
  const [testSecondsLeft, setTestSecondsLeft] = useState(0);
  const [testResult, setTestResult] = useState(null);

  // Drive Detail Modal
  const [inspectDrive, setInspectDrive] = useState(null);

  const userId = user?.userId ?? user?.id;

  async function loadAll() {
    if (!userId) return;
    setLoading(true);
    try {
      const [prof, avail, applied, allSlots, mineSlots, tests, subs, myOffers, atsHist] = await Promise.all([
        apiJson(`/api/student/profile/${userId}`).catch(() => ({})),
        apiJson(`/applications/student/${userId}/available`).catch(() => []),
        apiJson(`/applications/student/${userId}/applied`).catch(() => []),
        apiJson("/api/interviews/slots").catch(() => []),
        apiJson("/api/interviews/my-slots").catch(() => []),
        apiJson("/api/assessments").catch(() => []),
        apiJson("/api/assessments/my-submissions").catch(() => []),
        apiJson("/api/offers/my").catch(() => []),
        apiJson("/api/ats/history").catch(() => []),
      ]);

      if (prof && prof.userId) {
        setProfile((prev) => ({ ...prev, ...prof }));
        setSoftSkills(prof.softSkills ? prof.softSkills.split(",").map((s) => s.trim()).filter(Boolean) : []);
        setTechSkills(prof.techSkills ? prof.techSkills.split(",").map((s) => s.trim()).filter(Boolean) : []);
      }
      setAvailableDrives(Array.isArray(avail) ? avail : []);
      setAppliedDrives(Array.isArray(applied) ? applied : []);
      setSlots(Array.isArray(allSlots) ? allSlots : []);
      setMySlots(Array.isArray(mineSlots) ? mineSlots : []);
      setAssessments(Array.isArray(tests) ? tests : []);
      setSubmissions(Array.isArray(subs) ? subs : []);
      setOffers(Array.isArray(myOffers) ? myOffers : []);
      setAtsHistory(Array.isArray(atsHist) ? atsHist : []);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadAll();
  }, [userId]);

  // Countdown timer for active mock test
  useEffect(() => {
    if (!activeTest || testSecondsLeft <= 0) return;
    const id = setInterval(() => {
      setTestSecondsLeft((s) => {
        if (s <= 1) {
          clearInterval(id);
          submitMockTest();
          return 0;
        }
        return s - 1;
      });
    }, 1000);
    return () => clearInterval(id);
  }, [activeTest, testSecondsLeft]);

  async function saveProfile(e) {
    if (e) e.preventDefault();
    try {
      await apiJson("/api/student/profile", {
        method: "POST",
        body: JSON.stringify({
          userId,
          ...profile,
          softSkills: softSkills.join(","),
          techSkills: techSkills.join(","),
        }),
      });
      toast.success("Profile saved & eligibility refreshed!");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function handleResumeUpload() {
    const file = resumeRef.current?.files?.[0];
    if (!file) {
      toast.warning("Select a PDF/DOC resume file first.");
      return;
    }
    setUploadingResume(true);
    try {
      const fd = new FormData();
      fd.append("file", file);
      const res = await apiFetch(`/api/student/profile/${userId}/resume`, { method: "POST", body: fd });
      const data = await res.json();
      if (!res.ok) throw new Error(data.message || "Upload failed");
      setProfile((p) => ({ ...p, resumeUrl: data.resumeUrl }));
      if (resumeRef.current) resumeRef.current.value = "";
      toast.success(`Resume uploaded & parsed (${data.extractedCharacters || 0} chars extracted).`);
    } catch (err) {
      toast.error(err.message);
    } finally {
      setUploadingResume(false);
    }
  }

  async function handleMarksheetUpload(type, file) {
    if (!file) return;
    try {
      const fd = new FormData();
      fd.append("type", type);
      fd.append("file", file);
      const res = await apiFetch(`/api/student/profile/${userId}/marksheet`, { method: "POST", body: fd });
      const data = await res.json();
      if (!res.ok) throw new Error(data.message || "Upload failed");
      toast.success(`${type.toUpperCase()} document uploaded for TPO verification.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function oneClickApply(drive) {
    try {
      await apiJson("/applications", {
        method: "POST",
        body: JSON.stringify({ studentId: userId, driveId: drive.id, stage: "Applied", status: "Pending" }),
      });
      toast.success(`Applied to ${drive.company} (${drive.role})!`);
      setInspectDrive(null);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function withdrawApplication(app) {
    if (!window.confirm(`Withdraw your application to ${app.company}?`)) return;
    try {
      await apiJson(`/applications/${app.applicationId}`, { method: "DELETE" });
      toast.info(`Withdrew application from ${app.company}`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function runAtsAnalysis(e) {
    e.preventDefault();
    setAtsLoading(true);
    try {
      const file = atsFileRef.current?.files?.[0];
      let data;
      if (file) {
        const fd = new FormData();
        fd.append("file", file);
        if (atsDriveId) fd.append("driveId", atsDriveId);
        if (atsCustomJd) fd.append("customJd", atsCustomJd);
        const res = await apiFetch("/api/ats/analyze", { method: "POST", body: fd });
        data = await res.json();
        if (!res.ok) throw new Error(data.message || "ATS analysis failed");
      } else {
        const params = new URLSearchParams();
        if (atsDriveId) params.set("driveId", atsDriveId);
        if (atsCustomJd) params.set("customJd", atsCustomJd);
        data = await apiJson(`/api/ats/analyze-profile?${params.toString()}`, { method: "POST" });
      }
      setAtsResult(data);
      toast.success(`ATS Match Score: ${data.atsScore}/100 (${data.source})`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setAtsLoading(false);
    }
  }

  async function bookInterviewSlot(slotId) {
    try {
      await apiJson(`/api/interviews/slots/${slotId}/book`, { method: "POST" });
      toast.success("Interview slot confirmed! Calendar invite ready.");
      loadAll();
    } catch (err) {
      toast.error(err.message, "Booking Conflict / Error");
    }
  }

  async function cancelInterviewSlot(slotId) {
    try {
      await apiJson(`/api/interviews/slots/${slotId}/cancel`, { method: "POST" });
      toast.info("Interview slot cancelled.");
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  function startTest(test) {
    const initial = {};
    (test.questions || []).forEach((q) => {
      initial[q.id] = q.questionType === "CODING" ? (q.starterCode || "") : "";
    });
    setTestAnswers(initial);
    setTestResult(null);
    setActiveTest(test);
    setTestSecondsLeft((test.durationMinutes || 20) * 60);
  }

  async function submitMockTest() {
    if (!activeTest) return;
    try {
      const totalDuration = (activeTest.durationMinutes || 20) * 60;
      const res = await apiJson(`/api/assessments/${activeTest.id}/submit`, {
        method: "POST",
        body: JSON.stringify({
          answers: testAnswers,
          timeTakenSeconds: Math.max(1, totalDuration - testSecondsLeft),
        }),
      });
      setTestResult(res);
      setActiveTest(null);
      toast.success(`Scored ${res.score}/${res.totalMarks} (${res.percentage}%)`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  async function respondOffer(offerId, decision) {
    try {
      await apiJson(`/api/offers/${offerId}/respond`, {
        method: "PUT",
        body: JSON.stringify({ decision }),
      });
      toast.success(`Offer ${decision.toLowerCase()}!`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  }

  const navItems = [
    { id: "overview", label: "Overview", icon: <LayoutDashboard size={16} /> },
    { id: "available", label: "Eligible Drives", icon: <Briefcase size={16} />, badge: availableDrives.filter((d) => d.eligible).length },
    { id: "drives", label: "My Applications", icon: <CheckSquare size={16} />, badge: appliedDrives.length },
    { id: "ats", label: "AI Resume ATS", icon: <Sparkles size={16} /> },
    { id: "interviews", label: "Interview Slots", icon: <CalendarClock size={16} />, badge: mySlots.length },
    { id: "arena", label: "Mock & Coding Arena", icon: <Code2 size={16} /> },
    { id: "offers", label: "Offer Vault", icon: <Award size={16} />, badge: offers.filter((o) => o.status === "ISSUED").length },
    { id: "profile", label: "Profile & Docs", icon: <UserCheck size={16} /> },
  ];

  const readinessAvg = submissions.length
    ? Math.round(submissions.reduce((acc, s) => acc + (s.percentage || 0), 0) / submissions.length)
    : 0;

  const firstName = (user?.name || user?.fullName || "Student").split(" ")[0];
  const pField = (k) => ({
    value: profile[k] ?? "",
    onChange: (e) => setProfile((prev) => ({ ...prev, [k]: e.target.value })),
  });

  return (
    <DashboardShell
      user={user}
      roleLabel="Student"
      accentColor="#4f46e5"
      navItems={navItems}
      activeTab={tab}
      onTabChange={setTab}
      onLogout={onLogout}
      dark={dark}
      onToggleTheme={onToggleTheme}
    >
      {/* OVERVIEW */}
      {tab === "overview" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Welcome back, {firstName}</h1>
              <p>
                Verification:{" "}
                <span className={`pill ${profile.verificationStatus === "VERIFIED" ? "pill-emerald" : profile.verificationStatus === "FLAGGED" ? "pill-danger" : "pill-amber"}`}>
                  {profile.verificationStatus || "PENDING"}
                </span>{" "}
                {profile.placedCompany && (
                  <span className="pill pill-indigo" style={{ marginLeft: 8 }}>
                    Placed @ {profile.placedCompany} ({profile.placedCtc} LPA • {profile.placedTier})
                  </span>
                )}
              </p>
            </div>
            <div className="head-actions">
              <button className="btn-secondary" onClick={() => setTab("ats")}>
                <Sparkles size={15} /> Check Resume ATS
              </button>
              <button className="btn-primary" onClick={() => setTab("available")}>
                Explore Eligible Drives
              </button>
            </div>
          </div>

          {loading ? (
            <StatSkeleton count={4} />
          ) : (
            <div className="stat-grid">
              <div className="stat-card">
                <div className="stat-card-top">
                  <span className="stat-title">Eligible Open Drives</span>
                  <span className="stat-icon"><Briefcase size={16} /></span>
                </div>
                <div className="stat-value tabular-nums">{availableDrives.filter((d) => d.eligible).length}</div>
                <div className="stat-sub">of {availableDrives.length} open drives</div>
              </div>
              <div className="stat-card">
                <div className="stat-card-top">
                  <span className="stat-title">Active Applications</span>
                  <span className="stat-icon"><CheckSquare size={16} /></span>
                </div>
                <div className="stat-value tabular-nums">{appliedDrives.length}</div>
                <div className="stat-sub">{appliedDrives.filter((a) => a.kanbanStage && a.kanbanStage !== "APPLIED").length} progressed</div>
              </div>
              <div className="stat-card">
                <div className="stat-card-top">
                  <span className="stat-title">Readiness Score</span>
                  <span className="stat-icon"><Code2 size={16} /></span>
                </div>
                <div className="stat-value tabular-nums">{readinessAvg}%</div>
                <div className="stat-sub">{submissions.length} mock assessment(s)</div>
              </div>
              <div className="stat-card">
                <div className="stat-card-top">
                  <span className="stat-title">Offers &amp; Slots</span>
                  <span className="stat-icon"><Award size={16} /></span>
                </div>
                <div className="stat-value tabular-nums">{offers.length} / {mySlots.length}</div>
                <div className="stat-sub">offers • booked interviews</div>
              </div>
            </div>
          )}

          <div className="grid-2">
            <div className="panel-card">
              <div className="panel-card-header">
                <h3>Mock Readiness Trend</h3>
                <button className="text-btn" onClick={() => setTab("arena")}>Take Test →</button>
              </div>
              {submissions.length === 0 ? (
                <EmptyState
                  icon="🎯"
                  title="No assessment scores yet"
                  description="Attempt a timed aptitude or coding assessment to benchmark your placement readiness."
                  actionLabel="Open Mock Arena"
                  onAction={() => setTab("arena")}
                />
              ) : (
                <div style={{ height: 220 }}>
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={submissions.slice(0, 6).reverse()}>
                      <XAxis dataKey="assessmentTitle" tick={{ fontSize: 11 }} />
                      <YAxis domain={[0, 100]} tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Bar dataKey="percentage" fill="#6366f1" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </div>

            <div className="panel-card">
              <div className="panel-card-header">
                <h3>Recent Application Tracker</h3>
                <button className="text-btn" onClick={() => setTab("drives")}>View All →</button>
              </div>
              {appliedDrives.length === 0 ? (
                <EmptyState
                  icon="📋"
                  title="No applications yet"
                  description="Browse eligible drives and apply in one click."
                  actionLabel="Browse Drives"
                  onAction={() => setTab("available")}
                />
              ) : (
                <div className="stack-md">
                  {appliedDrives.slice(0, 4).map((a) => (
                    <div key={a.applicationId} className="list-card">
                      <div>
                        <strong>{a.company}</strong> — {a.role}
                        <div className="muted-text">{a.ctc ? `${a.ctc} LPA` : ""} • Stage: {a.stage}</div>
                      </div>
                      <span className={`pill ${a.kanbanStage === "OFFER" ? "pill-emerald" : a.kanbanStage === "REJECTED" ? "pill-danger" : "pill-indigo"}`}>
                        {a.kanbanStage || "APPLIED"}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* AVAILABLE DRIVES + ELIGIBILITY ENGINE */}
      {tab === "available" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Campus Drives &amp; Real-Time Eligibility</h1>
              <p>Dynamic eligibility matching against your CGPA ({profile.cgpa || "N/A"}), branch ({profile.department || "N/A"}), and placement policy.</p>
            </div>
            <button className="btn-secondary" onClick={loadAll}>Refresh Matches</button>
          </div>

          {availableDrives.length === 0 ? (
            <EmptyState icon="🏢" title="No open drives remaining" description="You have either applied to all active drives or new drives are awaiting TPO approval." />
          ) : (
            <div className="stack-md">
              {availableDrives.map((d) => (
                <div key={d.id} className="panel-card" style={{ marginBottom: 0 }}>
                  <div className="list-card" style={{ border: "none", padding: 0 }}>
                    <div style={{ flex: 1, minWidth: 260 }}>
                      <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap", marginBottom: 8 }}>
                        <h3 style={{ fontSize: 18 }}>{d.company} — {d.role}</h3>
                        <span className="pill pill-indigo">{(d.offerTier || "REGULAR").replace("_", " ")}</span>
                        {d.eligible ? (
                          <span className="pill pill-emerald"><CheckCircle2 size={12} /> Eligible</span>
                        ) : (
                          <span className={`pill ${d.autoFrozen ? "pill-amber" : "pill-danger"}`}>
                            {d.autoFrozen ? <Lock size={12} /> : <XCircle size={12} />} {d.eligibilityReason}
                          </span>
                        )}
                      </div>

                      <div className="chip-wrap" style={{ marginBottom: 10 }}>
                        {d.ctc && <span className="pill pill-emerald">💰 {d.ctc} LPA</span>}
                        {d.jobType && <span className="pill pill-muted">💼 {d.jobType}</span>}
                        {d.location && <span className="pill pill-muted">📍 {d.location}</span>}
                        {d.driveDate && <span className="pill pill-muted">📅 {d.driveDate}</span>}
                        {d.minCgpa && <span className="pill pill-muted">🎓 Min CGPA {d.minCgpa}</span>}
                        {d.eligibleBranches && <span className="pill pill-muted">Branches: {d.eligibleBranches}</span>}
                        {d.requiredSkills && <span className="pill pill-muted">Skills: {d.requiredSkills}</span>}
                      </div>

                      {!d.eligible && d.failedReasons?.length > 1 && (
                        <div className="muted-text" style={{ fontSize: 12 }}>
                          Reasons: {d.failedReasons.join(" • ")}
                        </div>
                      )}
                    </div>

                    <div className="head-actions">
                      <button className="btn-secondary" onClick={() => setInspectDrive(d)}>View JD</button>
                      <button
                        className="btn-primary"
                        disabled={!d.eligible}
                        onClick={() => oneClickApply(d)}
                        title={d.eligible ? "One-Click Apply" : d.eligibilityReason}
                      >
                        {d.eligible ? "One-Click Apply" : "Not Eligible"}
                      </button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}

          {inspectDrive && (
            <div className="cmd-backdrop" onClick={() => setInspectDrive(null)}>
              <div className="cmd-modal" style={{ padding: 24, maxWidth: 640 }} onClick={(e) => e.stopPropagation()}>
                <div className="toolbar-row" style={{ marginBottom: 14 }}>
                  <h2>{inspectDrive.company} — {inspectDrive.role}</h2>
                  <button className="icon-btn" onClick={() => setInspectDrive(null)}><X size={16} /></button>
                </div>
                <p className="muted-text" style={{ marginBottom: 14 }}>
                  {inspectDrive.jobDescription || "Standard campus engineering hiring drive."}
                </p>
                <div className="form-grid" style={{ marginBottom: 18 }}>
                  <div><strong>CTC:</strong> {inspectDrive.ctc} LPA</div>
                  <div><strong>Min CGPA:</strong> {inspectDrive.minCgpa || "None"}</div>
                  <div><strong>10th / 12th:</strong> {inspectDrive.tenthPercent || 0}% / {inspectDrive.twelfthPercent || 0}%</div>
                  <div><strong>Max Backlogs:</strong> {inspectDrive.maxBacklogs ?? 0}</div>
                  <div><strong>Rounds:</strong> {inspectDrive.rounds || "TBA"}</div>
                  <div><strong>Deadline:</strong> {inspectDrive.registrationDeadline || "Open"}</div>
                </div>
                <div className="head-actions">
                  <button className="btn-primary" disabled={!inspectDrive.eligible} onClick={() => oneClickApply(inspectDrive)}>
                    {inspectDrive.eligible ? "Confirm One-Click Apply" : inspectDrive.eligibilityReason}
                  </button>
                  <button className="btn-secondary" onClick={() => { setAtsDriveId(String(inspectDrive.id)); setInspectDrive(null); setTab("ats"); }}>
                    <Sparkles size={14} /> Check ATS Match First
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      {/* MY APPLICATIONS */}
      {tab === "drives" && (
        <div>
          <div className="page-head">
            <div>
              <h1>My Applications &amp; Hiring Progress</h1>
              <p>Track round-by-round Kanban status and ATS match scores.</p>
            </div>
          </div>

          {appliedDrives.length === 0 ? (
            <EmptyState
              icon="📄"
              title="No active applications"
              description="Apply to eligible drives to track your selection pipeline here."
              actionLabel="Browse Eligible Drives"
              onAction={() => setTab("available")}
            />
          ) : (
            <div className="stack-md">
              {appliedDrives.map((a) => (
                <div key={a.applicationId} className="panel-card" style={{ marginBottom: 0 }}>
                  <div className="toolbar-row">
                    <div>
                      <h3>{a.company} — {a.role}</h3>
                      <div className="muted-text">
                        {a.ctc ? `${a.ctc} LPA • ` : ""}Drive: {a.driveDate || "TBA"} • Stage: <strong>{a.stage}</strong>
                      </div>
                    </div>
                    <div className="head-actions">
                      {a.atsScore != null && <span className="pill pill-emerald">ATS {a.atsScore}%</span>}
                      <span className={`pill ${a.kanbanStage === "OFFER" ? "pill-emerald" : a.kanbanStage === "REJECTED" ? "pill-danger" : "pill-indigo"}`}>
                        {a.kanbanStage || "APPLIED"}
                      </span>
                      <button className="btn-danger" onClick={() => withdrawApplication(a)}>Withdraw</button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* AI RESUME ATS ANALYZER */}
      {tab === "ats" && (
        <div>
          <div className="page-head">
            <div>
              <h1>AI Resume ATS Analyzer &amp; JD Match Scorer</h1>
              <p>Extracts text from your PDF resume via Apache PDFBox and scores alignment against any active drive JD.</p>
            </div>
          </div>

          <div className="grid-2">
            <form className="panel-card stack-md" onSubmit={runAtsAnalysis}>
              <h3>Analyze Resume Against JD</h3>
              <div className="field-group">
                <label>Target Placement Drive (Optional)</label>
                <select className="select-input" value={atsDriveId} onChange={(e) => setAtsDriveId(e.target.value)}>
                  <option value="">-- Custom JD / General Tech Role --</option>
                  {availableDrives.map((d) => (
                    <option key={d.id} value={d.id}>{d.company} — {d.role}</option>
                  ))}
                  {appliedDrives.map((a) => (
                    <option key={`app-${a.driveId}`} value={a.driveId}>{a.company} — {a.role} (Applied)</option>
                  ))}
                </select>
              </div>
              <div className="field-group">
                <label>Custom Job Description (Optional override)</label>
                <textarea
                  className="textarea"
                  value={atsCustomJd}
                  onChange={(e) => setAtsCustomJd(e.target.value)}
                  placeholder="Paste full JD text or required skills here..."
                />
              </div>
              <div className="field-group">
                <label>Upload PDF Resume (Leave blank to use saved profile resume)</label>
                <input className="input" type="file" accept=".pdf,.doc,.docx" ref={atsFileRef} />
              </div>
              <button className="btn-primary" type="submit" disabled={atsLoading}>
                <Sparkles size={15} /> {atsLoading ? "Analyzing PDF & Keywords..." : "Run ATS Match Analysis"}
              </button>
            </form>

            <div className="panel-card">
              <h3>ATS Score &amp; Keyword Intelligence</h3>
              {!atsResult ? (
                <EmptyState
                  icon="🧠"
                  title="Ready to analyze"
                  description="Select a target drive or paste a JD to compute your 0–100 ATS match score, missing keywords, and bullet improvements."
                />
              ) : (
                <div className="stack-md">
                  <div style={{ display: "flex", alignItems: "center", gap: 20 }}>
                    <div className="score-ring" style={{ borderColor: atsResult.atsScore >= 75 ? "var(--emerald)" : atsResult.atsScore >= 50 ? "var(--amber)" : "var(--danger)" }}>
                      <div className="score-ring-val">{atsResult.atsScore}</div>
                      <div className="score-ring-lbl">/ 100 ATS</div>
                    </div>
                    <div>
                      <h4>{atsResult.company} — {atsResult.role}</h4>
                      <span className="pill pill-muted">Engine: {atsResult.source}</span>
                      <p className="muted-text" style={{ marginTop: 6 }}>
                        Matched {atsResult.matchedKeywords?.length || 0} keywords • Missing {atsResult.missingKeywords?.length || 0}
                      </p>
                    </div>
                  </div>

                  <div>
                    <strong style={{ fontSize: 12.5 }}>Matched Keywords</strong>
                    <div className="chip-wrap" style={{ marginTop: 6 }}>
                      {(atsResult.matchedKeywords || []).map((k) => (
                        <span key={k} className="pill pill-emerald">✓ {k}</span>
                      ))}
                    </div>
                  </div>

                  <div>
                    <strong style={{ fontSize: 12.5 }}>Missing / Recommended Keywords</strong>
                    <div className="chip-wrap" style={{ marginTop: 6 }}>
                      {(atsResult.missingKeywords || []).map((k) => (
                        <span key={k} className="pill pill-danger">+ {k}</span>
                      ))}
                    </div>
                  </div>

                  <div>
                    <strong style={{ fontSize: 12.5 }}>Actionable Bullet Improvements</strong>
                    <ul style={{ paddingLeft: 18, marginTop: 6, fontSize: 13 }} className="stack-md">
                      {(atsResult.improvements || []).map((tip, idx) => (
                        <li key={idx}>{tip}</li>
                      ))}
                    </ul>
                  </div>
                </div>
              )}
            </div>
          </div>

          {atsHistory.length > 0 && (
            <div className="panel-card">
              <h3>Previous ATS Scans</h3>
              <div className="table-wrap">
                <table className="data-table">
                  <thead><tr><th>Company / Role</th><th>Score</th><th>Engine</th><th>Matched</th><th>Missing</th></tr></thead>
                  <tbody>
                    {atsHistory.map((h) => (
                      <tr key={h.id}>
                        <td><strong>{h.company}</strong> — {h.role}</td>
                        <td><span className="pill pill-indigo">{h.atsScore}/100</span></td>
                        <td>{h.source}</td>
                        <td>{(h.matchedKeywords || []).slice(0, 4).join(", ")}</td>
                        <td>{(h.missingKeywords || []).slice(0, 4).join(", ")}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      )}

      {/* SMART INTERVIEW SLOT SCHEDULER */}
      {tab === "interviews" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Smart Interview Slot Scheduler</h1>
              <p>Self-book interview windows with automatic clash detection and downloadable .ics calendar invites.</p>
            </div>
          </div>

          <div className="grid-2">
            <div className="panel-card">
              <div className="panel-card-header">
                <h3>My Confirmed Interviews ({mySlots.length})</h3>
              </div>
              {mySlots.length === 0 ? (
                <EmptyState icon="📅" title="No interviews booked" description="Book an available panel slot on the right." />
              ) : (
                <div className="stack-md">
                  {mySlots.map((s) => (
                    <div key={s.id} className="list-card">
                      <div>
                        <strong>{s.company} — {s.roundName}</strong>
                        <div className="muted-text">
                          {new Date(s.startTime).toLocaleString()} • {s.panelName} • {s.location}
                        </div>
                        {s.meetingLink && (
                          <a href={s.meetingLink} target="_blank" rel="noreferrer" className="text-btn" style={{ marginTop: 6 }}>
                            <ExternalLink size={13} /> Join Meeting Link
                          </a>
                        )}
                      </div>
                      <div className="head-actions">
                        <button
                          className="btn-secondary"
                          onClick={() => downloadFile(`/api/interviews/slots/${s.id}/ics`, `interview-${s.id}.ics`)}
                        >
                          <Download size={14} /> .ICS
                        </button>
                        <button className="btn-danger" onClick={() => cancelInterviewSlot(s.id)}>Cancel</button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="panel-card">
              <div className="panel-card-header">
                <h3>Available Panel Slots</h3>
              </div>
              {slots.filter((s) => s.status === "AVAILABLE").length === 0 ? (
                <EmptyState icon="🗓️" title="No open slots right now" description="Recruiters and TPOs publish interview slots here." />
              ) : (
                <div className="stack-md">
                  {slots.filter((s) => s.status === "AVAILABLE").map((s) => (
                    <div key={s.id} className="list-card">
                      <div>
                        <strong>{s.company} — {s.roundName}</strong>
                        <div className="muted-text">
                          {new Date(s.startTime).toLocaleString()} – {new Date(s.endTime).toLocaleTimeString()}
                        </div>
                        <div className="muted-text">{s.panelName} • {s.location}</div>
                      </div>
                      <button className="btn-primary" onClick={() => bookInterviewSlot(s.id)}>Book Slot</button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* MOCK ASSESSMENT & CODING ARENA */}
      {tab === "arena" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Mock Assessment &amp; Coding Readiness Arena</h1>
              <p>Timed pre-placement MCQ and coding challenges with instant auto-grading.</p>
            </div>
          </div>

          {activeTest ? (
            <div className="panel-card stack-lg">
              <div className="toolbar-row">
                <div>
                  <h2>{activeTest.title}</h2>
                  <p className="muted-text">{activeTest.questions?.length || 0} questions • Total {activeTest.totalMarks} marks</p>
                </div>
                <div className="head-actions">
                  <span className="pill pill-amber" style={{ fontSize: 14, padding: "6px 12px" }}>
                    <Clock size={14} /> {Math.floor(testSecondsLeft / 60)}:{String(testSecondsLeft % 60).padStart(2, "0")}
                  </span>
                  <button className="btn-primary" onClick={submitMockTest}>Submit &amp; Auto-Grade</button>
                </div>
              </div>

              {(activeTest.questions || []).map((q, idx) => (
                <div key={q.id} className="panel-card" style={{ marginBottom: 0 }}>
                  <div style={{ marginBottom: 10 }}>
                    <span className="pill pill-indigo">{q.questionType} • {q.marks} pts</span>
                    <h4 style={{ marginTop: 8 }}>Q{idx + 1}. {q.prompt}</h4>
                  </div>

                  {q.questionType === "CODING" ? (
                    <textarea
                      className="code-editor"
                      value={testAnswers[q.id] || ""}
                      onChange={(e) => setTestAnswers((p) => ({ ...p, [q.id]: e.target.value }))}
                    />
                  ) : (
                    <div className="stack-md">
                      {[["A", q.optionA], ["B", q.optionB], ["C", q.optionC], ["D", q.optionD]].map(([opt, text]) => (
                        <label key={opt} className={`check-chip ${testAnswers[q.id] === opt ? "checked" : ""}`}>
                          <input
                            type="radio"
                            name={`q-${q.id}`}
                            checked={testAnswers[q.id] === opt}
                            onChange={() => setTestAnswers((p) => ({ ...p, [q.id]: opt }))}
                          />
                          <strong>{opt}.</strong> {text}
                        </label>
                      ))}
                    </div>
                  )}
                </div>
              ))}
            </div>
          ) : (
            <div className="stack-lg">
              {testResult && (
                <div className="panel-card">
                  <div className="toolbar-row">
                    <div>
                      <h3>Last Submission Result: {testResult.assessmentTitle}</h3>
                      <p className="muted-text">
                        Score: <strong>{testResult.score}/{testResult.totalMarks}</strong> ({testResult.percentage}%)
                      </p>
                    </div>
                    <span className={`pill ${testResult.passed ? "pill-emerald" : "pill-amber"}`}>
                      {testResult.passed ? "PASSED" : "NEEDS PRACTICE"}
                    </span>
                  </div>
                  <div className="stack-md" style={{ marginTop: 14 }}>
                    {(testResult.breakdown || []).map((b, i) => (
                      <div key={i} className="list-card">
                        <div>
                          <strong>Q{i + 1}: {b.prompt}</strong>
                          <div className="muted-text">Your answer: {b.givenAnswer || "(blank)"} • Expected: {b.correctAnswer}</div>
                          {b.explanation && <div className="muted-text" style={{ marginTop: 3 }}>💡 {b.explanation}</div>}
                        </div>
                        <span className={`pill ${b.correct ? "pill-emerald" : "pill-danger"}`}>
                          {b.marksEarned}/{b.maxMarks}
                        </span>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div className="grid-2">
                {assessments.map((a) => (
                  <div key={a.id} className="panel-card" style={{ marginBottom: 0 }}>
                    <div className="toolbar-row" style={{ marginBottom: 8 }}>
                      <span className="pill pill-indigo">{a.category}</span>
                      <span className="pill pill-muted">{a.durationMinutes} mins • {a.totalMarks} marks</span>
                    </div>
                    <h3 style={{ marginBottom: 6 }}>{a.title}</h3>
                    <p className="muted-text" style={{ marginBottom: 16 }}>{a.description}</p>
                    <button className="btn-primary" onClick={() => startTest(a)}>Start Timed Assessment</button>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* DIGITAL OFFER LETTER VAULT */}
      {tab === "offers" && (
        <div>
          <div className="page-head">
            <div>
              <h1>Digital Offer Letter Vault</h1>
              <p>Review CTC breakdowns, download official offer PDFs, and accept or decline offers.</p>
            </div>
          </div>

          {offers.length === 0 ? (
            <EmptyState icon="🏆" title="No offer letters yet" description="When a company or TPO issues a digital offer, it appears here with its CTC breakdown." />
          ) : (
            <div className="stack-md">
              {offers.map((o) => {
                const fileLink = resolveAssetUrl(o.offerFileUrl);
                return (
                  <div key={o.id} className="panel-card" style={{ marginBottom: 0 }}>
                    <div className="toolbar-row">
                      <div>
                        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                          <h3>{o.company} — {o.role}</h3>
                          <span className="pill pill-indigo">{o.offerTier}</span>
                          <span className={`pill ${o.status === "ACCEPTED" ? "pill-emerald" : o.status === "DECLINED" ? "pill-danger" : "pill-amber"}`}>
                            {o.status}
                          </span>
                        </div>
                        <div className="muted-text" style={{ marginTop: 4 }}>
                          Total CTC: <strong>{o.ctc} LPA</strong> (Base: {o.baseSalary} • Variable: {o.variablePay} • Bonus: {o.joiningBonus}) • Joining: {o.joiningDate} • {o.location}
                        </div>
                      </div>
                      <div className="head-actions">
                        {fileLink && (
                          <a href={fileLink} target="_blank" rel="noreferrer" className="btn-secondary">
                            <FileText size={14} /> View Offer PDF
                          </a>
                        )}
                        {o.status === "ISSUED" && (
                          <>
                            <button className="btn-emerald" onClick={() => respondOffer(o.id, "ACCEPTED")}>Accept Offer</button>
                            <button className="btn-danger" onClick={() => respondOffer(o.id, "DECLINED")}>Decline</button>
                          </>
                        )}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      )}

      {/* PROFILE, RESUME & DOCUMENT VERIFICATION */}
      {tab === "profile" && (
        <form onSubmit={saveProfile} className="stack-lg">
          <div className="page-head">
            <div>
              <h1>Profile, Resume &amp; Academic Verification</h1>
              <p>Keep your academic records verified for instant One-Click Drive Applications.</p>
            </div>
            <button type="submit" className="btn-primary">Save All Changes</button>
          </div>

          <div className="grid-2">
            <div className="panel-card stack-md" style={{ marginBottom: 0 }}>
              <h3>PDF Resume Upload (Auto-Parsed by PDFBox)</h3>
              {profile.resumeUrl && (
                <div className="pill pill-emerald" style={{ padding: "8px 12px", borderRadius: 8 }}>
                  ✅ Active Resume on File
                  {resolveAssetUrl(profile.resumeUrl) && (
                    <a href={resolveAssetUrl(profile.resumeUrl)} target="_blank" rel="noreferrer" style={{ marginLeft: 10 }}>
                      Open PDF ↗
                    </a>
                  )}
                </div>
              )}
              <input className="input" type="file" accept=".pdf,.doc,.docx" ref={resumeRef} />
              <button type="button" className="btn-secondary" onClick={handleResumeUpload} disabled={uploadingResume}>
                <Upload size={15} /> {uploadingResume ? "Uploading & Parsing..." : "Upload Resume PDF"}
              </button>
            </div>

            <div className="panel-card stack-md" style={{ marginBottom: 0 }}>
              <h3>Marksheets &amp; TPO Verification Vault</h3>
              <div className="toolbar-row">
                <span>Status: <strong>{profile.verificationStatus || "PENDING"}</strong></span>
                {profile.verificationRemarks && <span className="muted-text">{profile.verificationRemarks}</span>}
              </div>
              <div className="form-grid">
                <div className="field-group">
                  <label>10th Marksheet {profile.marksheet10Url ? "✓" : ""}</label>
                  <input className="input" type="file" accept=".pdf,.png,.jpg" onChange={(e) => handleMarksheetUpload("10th", e.target.files?.[0])} />
                </div>
                <div className="field-group">
                  <label>12th Marksheet {profile.marksheet12Url ? "✓" : ""}</label>
                  <input className="input" type="file" accept=".pdf,.png,.jpg" onChange={(e) => handleMarksheetUpload("12th", e.target.files?.[0])} />
                </div>
              </div>
            </div>
          </div>

          <div className="panel-card">
            <h3 style={{ marginBottom: 14 }}>Personal &amp; Academic Details</h3>
            <div className="form-grid">
              <div className="field-group"><label>Phone</label><input className="input" {...pField("phone")} /></div>
              <div className="field-group"><label>Department</label>
                <select className="select-input" {...pField("department")}>
                  <option value="">Select Branch</option>
                  {DEPARTMENTS.map((d) => <option key={d} value={d}>{d}</option>)}
                </select>
              </div>
              <div className="field-group"><label>CGPA</label><input className="input" {...pField("cgpa")} placeholder="8.5" /></div>
              <div className="field-group"><label>10th %</label><input className="input" {...pField("score10")} placeholder="92.5" /></div>
              <div className="field-group"><label>12th / Diploma %</label><input className="input" {...pField("score12")} placeholder="89.0" /></div>
              <div className="field-group"><label>Active Backlogs</label><input className="input" type="number" min="0" {...pField("activeBacklogs")} /></div>
              <div className="field-group"><label>Gap Years</label><input className="input" type="number" min="0" {...pField("gapYears")} /></div>
              <div className="field-group"><label>Graduation Year</label><input className="input" {...pField("gradYear")} placeholder="2026" /></div>
              <div className="field-group"><label>College</label><input className="input" {...pField("college")} /></div>
              <div className="field-group"><label>LinkedIn URL</label><input className="input" {...pField("linkedin")} /></div>
              <div className="field-group"><label>GitHub URL</label><input className="input" {...pField("githubUrl")} /></div>
              <div className="field-group"><label>Aadhaar Number</label><input className="input" {...pField("aadharNumber")} /></div>
            </div>
          </div>

          <div className="panel-card">
            <h3 style={{ marginBottom: 12 }}>Technical &amp; Soft Skills</h3>
            <div className="grid-2">
              <div>
                <label className="inline-label">Technical Skills</label>
                <div className="chip-wrap" style={{ margin: "8px 0" }}>
                  {techSkills.map((s, i) => (
                    <span key={i} className="pill pill-indigo">
                      {s} <X size={12} style={{ cursor: "pointer" }} onClick={() => setTechSkills((p) => p.filter((_, j) => j !== i))} />
                    </span>
                  ))}
                </div>
                <div className="toolbar-group">
                  <input className="input" value={techInput} onChange={(e) => setTechInput(e.target.value)} placeholder="Add Java, React, SQL..." />
                  <button type="button" className="btn-secondary" onClick={() => { if (techInput.trim()) { setTechSkills((p) => [...p, techInput.trim()]); setTechInput(""); } }}>
                    <Plus size={14} /> Add
                  </button>
                </div>
              </div>

              <div>
                <label className="inline-label">Soft Skills</label>
                <div className="chip-wrap" style={{ margin: "8px 0" }}>
                  {softSkills.map((s, i) => (
                    <span key={i} className="pill pill-emerald">
                      {s} <X size={12} style={{ cursor: "pointer" }} onClick={() => setSoftSkills((p) => p.filter((_, j) => j !== i))} />
                    </span>
                  ))}
                </div>
                <div className="toolbar-group">
                  <input className="input" value={softInput} onChange={(e) => setSoftInput(e.target.value)} placeholder="Add Leadership..." />
                  <button type="button" className="btn-secondary" onClick={() => { if (softInput.trim()) { setSoftSkills((p) => [...p, softInput.trim()]); setSoftInput(""); } }}>
                    <Plus size={14} /> Add
                  </button>
                </div>
              </div>
            </div>
          </div>
        </form>
      )}
    </DashboardShell>
  );
}
