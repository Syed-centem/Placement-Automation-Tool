import { useState, useEffect } from "react";

const DEPARTMENTS = ["CSE", "ISE", "ECE", "EEE", "MECH", "CIVIL", "AIML", "DS"];
const PROCESS_ROUNDS = ["Aptitude Test", "Coding Round", "Technical Interview", "HR Interview", "Group Discussion"];

function latestCandidates(studentRows) {
  const latestByEmail = new Map();
  for (const student of studentRows) {
    const existing = latestByEmail.get(student.email);
    if (!existing || student.roundIdx > existing.roundIdx || (student.roundIdx === existing.roundIdx && student.id > existing.id)) {
      latestByEmail.set(student.email, student);
    }
  }
  return Array.from(latestByEmail.values());
}

export default function HrDashboard({ user, onLogout }) {
  const [tab, setTab] = useState("overview");
  const [jobs, setJobs] = useState([]);
  const [funnelJobId, setFunnelJobId] = useState(null);
  const [applications, setApplications] = useState([]); // ✅ Restored Applications State
  const [loading, setLoading] = useState(false);
  
  const [form, setForm] = useState({ 
    company: '', role: '', jobType: 'Full-time', ctc: '', stipend: '', location: '', companyType: 'Product-based',
    driveDate: '', driveTime: '', venue: '', driveMode: 'Online', minCgpa: '', maxBacklogs: '0', tenthPercent: '', twelfthPercent: '', gapYears: '0', 
    eligibleBranches: [], graduationYear: new Date().getFullYear(), yearAllowed: '4th year', rounds: [], registrationDeadline: '', resultDate: '', jdLink: '', applyLink: '', companyWebsite: '', bondDetails: '', 
    status: 'Pending Approval', numberOfPositions: '', autoShortlist: false, sendEmailAlert: true
  });

  const loadJobs = async () => {
    if (!user.userId) return;
    setLoading(true);
    try {
      const res = await fetch(`http://localhost:8080/api/tpo/drives/${user.userId}`);
      const data = await res.json();
      if (!Array.isArray(data)) { setJobs([]); return; }

      const loaded = [];
      for (const d of data) {
        const sr = await fetch(`http://localhost:8080/api/tpo/drive/${d.id}/students`);
        const students = await sr.json();
        const studentList = Array.isArray(students) ? students : [];
        loaded.push({
          id: d.id, company: d.company, role: d.role, date: d.driveDate, status: d.status || 'Pending Approval',
          candidates: latestCandidates(studentList.map(s => ({ id: s.id, name: s.studentName, email: s.studentEmail, roundIdx: s.roundIndex, status: s.status })))
        });
      }
      setJobs(loaded);
    } catch (err) {
      console.error("Failed to load HR jobs", err);
    } finally { setLoading(false); }
  };

  // ✅ Restored Application Fetching for HR
  async function loadApplications(driveId) {
    try {
      const res = await fetch(`http://localhost:8080/applications/drive/${driveId}`);
      const data = await res.json();
      setApplications(Array.isArray(data) ? data : []);
      setTab("applications");
    } catch {
      alert("Could not load applications for this job.");
    }
  }

  useEffect(() => { loadJobs(); }, [user.userId]);

  async function postJob() {
    if (!form.company || !form.role || !form.driveDate) { alert("Company name, Role, and Date are required."); return; }
    try {
      const res = await fetch("http://localhost:8080/api/tpo/drive", {
        method:"POST", headers:{"Content-Type":"application/json"},
        body: JSON.stringify({ tpoUserId: user.userId, ...form, status: 'Pending Approval', eligibleBranches: (form.eligibleBranches || []).join(','), rounds: (form.rounds || []).join(',') })
      });
      if (!res.ok) throw new Error();
      
      alert("Job Submitted! It is currently 'Pending Approval' by the College TPO.");
      setTab("jobs");
      loadJobs();
      setForm({ 
        company: '', role: '', jobType: 'Full-time', ctc: '', stipend: '', location: '', companyType: 'Product-based',
        driveDate: '', driveTime: '', venue: '', driveMode: 'Online', minCgpa: '', maxBacklogs: '0', tenthPercent: '', twelfthPercent: '', gapYears: '0', 
        eligibleBranches: [], graduationYear: new Date().getFullYear(), yearAllowed: '4th year', rounds: [], registrationDeadline: '', resultDate: '', jdLink: '', applyLink: '', companyWebsite: '', bondDetails: '', 
        status: 'Pending Approval', numberOfPositions: '', autoShortlist: false, sendEmailAlert: true
      });
    } catch { alert("Cannot connect to server to post job."); }
  }

  async function deleteJob(jobId) {
    if(!window.confirm("Delete this job posting and all its applications?")) return;
    try {
      const res = await fetch(`http://localhost:8080/api/tpo/drive/${jobId}`, { method:"DELETE" });
      if (res.ok) { if (funnelJobId === jobId) setFunnelJobId(null); loadJobs(); }
    } catch { alert("Failed to delete job."); }
  }

  async function advanceCandidate(studentId) {
    try {
      const res = await fetch("http://localhost:8080/api/tpo/drive/student/promote", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ studentId }) });
      if (res.ok) loadJobs();
    } catch { alert("Failed to advance candidate."); }
  }

  async function rejectCandidate(studentId) {
    try {
      const res = await fetch(`http://localhost:8080/api/tpo/drive/student/${studentId}/status`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ status: "Rejected" }) });
      if (res.ok) loadJobs();
    } catch { alert("Failed to update status."); }
  }

  const totalJobs = jobs.length;
  const allCandidates = jobs.flatMap(j => j.candidates);
  const totalApplicants = allCandidates.length;
  const totalHired = allCandidates.filter(c => c.status === 'Selected').length;
  const activeInterviews = allCandidates.filter(c => c.status === 'Appeared' && c.roundIdx > 0).length;
  const selectedJob = jobs.find(j => j.id === funnelJobId) || null;

  return (
    <div className="dash-layout">
      <div className="dash-sidebar">
        <div className="s-logo">Placement<span>Portal</span></div>
        <div className="s-user">
          <div className="s-avatar" style={{background: '#6366f1'}}>{(user.name||'H').charAt(0).toUpperCase()}</div>
          <div className="s-name">{user.name}</div>
          <div className="s-role">Corporate HR</div>
        </div>
        <div className="dash-nav">
          {/* ✅ Restored the full suite of HR Tabs */}
          {[['overview','📊','Dashboard'],
            ['post-job','✍️','Post a Job'],
            ['jobs','🏢','My Job Postings'],
            ['applications','📄','Review Applications'], 
            ['pipeline','🔄','Interview Pipeline']].map(([id,icon,label]) => (
            <a key={id} className={tab===id?'active':''} onClick={() => {setTab(id); if(id!=='pipeline') setFunnelJobId(null);}}>
              <span className="nav-icon">{icon}</span> {label}
            </a>
          ))}
        </div>
        <div className="dash-logout"><button onClick={onLogout}>← Logout</button></div>
      </div>

      <div className="dash-main">
        
        {/* OVERVIEW TAB */}
        {tab === 'overview' && (
          <div>
            <div className="dash-topbar"><div><h1>HR Dashboard</h1><p>Welcome back, {user.name}. Here is your recruitment overview.</p></div><button className="action-btn btn-view" onClick={loadJobs}>🔄 Refresh</button></div>
            <div className="stat-cards">
              <div className="stat-card" style={{borderTop: '4px solid #6366f1'}}><div className="stat-val">{totalJobs}</div><div className="stat-label">Active Job Postings</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #3b82f6'}}><div className="stat-val">{totalApplicants}</div><div className="stat-label">Total Candidates</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #f59e0b'}}><div className="stat-val">{activeInterviews}</div><div className="stat-label">In Pipeline</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #10b981'}}><div className="stat-val">{totalHired}</div><div className="stat-label">Hired Candidates</div></div>
            </div>
            <div className="profile-card">
              <h3>Recent Job Postings</h3>
              {loading ? <p>Loading...</p> : jobs.length === 0 ? <p>No jobs posted yet.</p> : (
                jobs.slice(0, 3).map((j, i) => (
                  <div className="content-item" key={i} style={{ borderLeft: j.status === 'Pending Approval' ? '4px solid #f59e0b' : '4px solid #10b981' }}>
                    <div className="ci-text">
                      <h4>{j.role} @ {j.company}</h4>
                      <p>📅 Posted: {j.date} • Status: <strong style={{color: j.status === 'Pending Approval' ? '#f59e0b' : '#10b981'}}>{j.status}</strong></p>
                    </div>
                    <div className="ci-actions">
                      <button className="action-btn btn-view" onClick={() => loadApplications(j.id)}>View Applicants</button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </div>
        )}

        {/* POST JOB TAB */}
        {tab === 'post-job' && (
          <div>
            <div className="dash-topbar"><div><h1>Post a New Job</h1><p>Submit a job listing for TPO approval.</p></div></div>
            <div className="add-content-form" style={{ padding: '20px', background: '#fff', borderRadius: '10px', boxShadow: '0 2px 10px rgba(0,0,0,0.05)', marginBottom: '30px' }}>
              <h3 style={{ marginBottom: '20px', color: '#333' }}>🚀 Create New Job Posting</h3>
              
              <h5 style={{ borderBottom: '2px solid #eee', paddingBottom: '10px', marginBottom: '15px', color: '#555' }}>1. Basic Information</h5>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px', marginBottom: '25px' }}>
                <input type="text" placeholder="Company Name" value={form.company} onChange={e => setForm(p => ({ ...p, company: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="text" placeholder="Role (e.g. SDE)" value={form.role} onChange={e => setForm(p => ({ ...p, role: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <select value={form.jobType} onChange={e => setForm(p => ({ ...p, jobType: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }}><option value="Full-time">Full-time</option><option value="Internship">Internship</option><option value="Internship + PPO">Internship + PPO</option></select>
                <select value={form.companyType} onChange={e => setForm(p => ({ ...p, companyType: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }}><option value="Product-based">Product-based</option><option value="Service-based">Service-based</option><option value="Startup">Startup</option></select>
                <input type="number" placeholder="CTC (LPA)" step="0.1" value={form.ctc} onChange={e => setForm(p => ({ ...p, ctc: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="number" placeholder="Stipend (per month)" value={form.stipend} onChange={e => setForm(p => ({ ...p, stipend: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="text" placeholder="Location (City)" value={form.location} onChange={e => setForm(p => ({ ...p, location: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
              </div>

              <h5 style={{ borderBottom: '2px solid #eee', paddingBottom: '10px', marginBottom: '15px', color: '#555' }}>2. Drive Details</h5>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px', marginBottom: '25px' }}>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Drive Date</label><input type="date" value={form.driveDate} onChange={e => setForm(p => ({ ...p, driveDate: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Time</label><input type="time" value={form.driveTime} onChange={e => setForm(p => ({ ...p, driveTime: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Mode of Drive</label><select value={form.driveMode} onChange={e => setForm(p => ({ ...p, driveMode: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }}><option value="Online">Online</option><option value="Offline">Offline</option><option value="Hybrid">Hybrid</option></select></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Venue / Link</label><input type="text" placeholder="Venue or Meet Link" value={form.venue} onChange={e => setForm(p => ({ ...p, venue: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
              </div>

              <h5 style={{ borderBottom: '2px solid #eee', paddingBottom: '10px', marginBottom: '15px', color: '#555' }}>3. Eligibility & Filtering</h5>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px', marginBottom: '15px' }}>
                <input type="number" placeholder="Min CGPA (e.g. 7.5)" step="0.1" value={form.minCgpa} onChange={e => setForm(p => ({ ...p, minCgpa: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="number" placeholder="Max Backlogs Allowed" min="0" value={form.maxBacklogs} onChange={e => setForm(p => ({ ...p, maxBacklogs: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="number" placeholder="10th % (Optional)" step="0.1" value={form.tenthPercent} onChange={e => setForm(p => ({ ...p, tenthPercent: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="number" placeholder="12th/Diploma % (Optional)" step="0.1" value={form.twelfthPercent} onChange={e => setForm(p => ({ ...p, twelfthPercent: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <input type="number" placeholder="Allowed Gap Years" min="0" value={form.gapYears} onChange={e => setForm(p => ({ ...p, gapYears: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }} />
                <select value={form.yearAllowed} onChange={e => setForm(p => ({ ...p, yearAllowed: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px' }}><option value="3rd year">3rd year</option><option value="4th year">4th year</option><option value="Both">Both (3rd & 4th)</option></select>
              </div>
              <div style={{ marginBottom: '25px' }}><label style={{ display: 'block', marginBottom: '8px', fontSize: '14px', fontWeight: 'bold' }}>Branches Allowed:</label>
                <div style={{ display: 'flex', gap: '15px', flexWrap: 'wrap' }}>
                  {DEPARTMENTS.map(dept => (
                    <label key={dept} style={{ display: 'flex', alignItems: 'center', gap: '5px', fontSize: '13px', cursor: 'pointer' }}>
                      <input type="checkbox" checked={form.eligibleBranches?.includes(dept)} onChange={(e) => { if(e.target.checked) setForm(p => ({ ...p, eligibleBranches: [...(p.eligibleBranches || []), dept] })); else setForm(p => ({ ...p, eligibleBranches: (p.eligibleBranches || []).filter(d => d !== dept) })); }} /> {dept}
                    </label>
                  ))}
                </div>
              </div>

              <h5 style={{ borderBottom: '2px solid #eee', paddingBottom: '10px', marginBottom: '15px', color: '#555' }}>4. Selection Process & Deadlines</h5>
              <div style={{ display: 'flex', gap: '15px', flexWrap: 'wrap', marginBottom: '25px' }}>
                {PROCESS_ROUNDS.map(round => (
                  <label key={round} style={{ display: 'flex', alignItems: 'center', gap: '5px', fontSize: '13px', cursor: 'pointer', background: '#f5f7fb', padding: '8px 12px', borderRadius: '20px' }}>
                    <input type="checkbox" checked={form.rounds?.includes(round)} onChange={(e) => { if(e.target.checked) setForm(p => ({ ...p, rounds: [...(p.rounds || []), round] })); else setForm(p => ({ ...p, rounds: (p.rounds || []).filter(r => r !== round) })); }} /> {round}
                  </label>
                ))}
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px', marginBottom: '25px' }}>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Registration Deadline</label><input type="date" value={form.registrationDeadline} onChange={e => setForm(p => ({ ...p, registrationDeadline: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Result Date (Expected)</label><input type="date" value={form.resultDate} onChange={e => setForm(p => ({ ...p, resultDate: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>Bond Details</label><input type="text" placeholder="e.g. Yes - 2 Years" value={form.bondDetails} onChange={e => setForm(p => ({ ...p, bondDetails: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
                <div><label style={{fontSize: '12px', color: '#666', display:'block', marginBottom:'5px'}}>JD / Apply Link</label><input type="url" placeholder="https://..." value={form.jdLink} onChange={e => setForm(p => ({ ...p, jdLink: e.target.value }))} style={{ padding: '10px', border: '1px solid #ccc', borderRadius: '5px', width: '100%' }} /></div>
              </div>

              <button onClick={postJob} style={{ width: '100%', padding: '15px', fontSize: '16px', fontWeight: 'bold', background: '#6366f1', color: 'white', border: 'none', borderRadius: '5px', cursor: 'pointer' }}>
                Submit Job for TPO Approval
              </button>
            </div>
          </div>
        )}

        {/* MY JOBS TAB */}
        {tab === 'jobs' && (
          <div>
            <div className="dash-topbar"><div><h1>My Job Postings</h1><p>Manage your active roles and listings.</p></div></div>
            <div className="profile-card">
              {jobs.length === 0 ? <p>No jobs posted yet.</p> : jobs.map((j, i) => (
                <div className="content-item" key={i} style={{ borderLeft: j.status === 'Pending Approval' ? '4px solid #f59e0b' : '4px solid #10b981' }}>
                  <div className="ci-text">
                    <h4>{j.role} @ {j.company}</h4>
                    <p>Status: <strong style={{color: j.status === 'Pending Approval' ? '#f59e0b' : '#10b981'}}>{j.status}</strong> • 👥 {j.candidates.length} Applicants</p>
                  </div>
                  <div className="ci-actions">
                    <button className="action-btn btn-view" style={{marginRight: '8px'}} onClick={() => loadApplications(j.id)}>Review Applicants</button>
                    <button className="action-btn btn-view" onClick={() => { setFunnelJobId(j.id); setTab('pipeline'); }}>Interview Pipeline</button>
                    <button className="action-btn btn-delete" style={{marginLeft: '8px'}} onClick={() => deleteJob(j.id)}>Delete Job</button>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* ✅ RESTORED APPLICATIONS TAB FOR HR */}
        {tab === 'applications' && (
          <div>
            <div className="dash-topbar">
              <div><h1>Review Applications</h1><p>Review student details and resumes before advancing them.</p></div>
              <button className="action-btn btn-view" onClick={() => setTab("jobs")}>← Back to Jobs</button>
            </div>
            {applications.length === 0 ? (
              <div className="profile-card"><div className="empty-state"><div className="e-icon">📄</div><p>No applications found for this job yet.</p></div></div>
            ) : (
              <div className="profile-card">
                <h3>Applicant List</h3>
                <div className="coord-table">
                  <table style={{width: '100%', textAlign: 'left', borderCollapse: 'collapse'}}>
                    <thead>
                      <tr style={{background: '#f8fafc', borderBottom: '2px solid #e2e8f0'}}>
                        <th style={{padding: '12px'}}>Application ID</th>
                        <th style={{padding: '12px'}}>Student Email</th>
                        <th style={{padding: '12px'}}>Stage</th>
                        <th style={{padding: '12px'}}>Status</th>
                        <th style={{padding: '12px'}}>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {applications.map((app, i) => (
                        <tr key={i} style={{borderBottom: '1px solid #e2e8f0'}}>
                          <td style={{padding: '12px', fontWeight: 'bold'}}>#{app.applicationId}</td>
                          <td style={{padding: '12px'}}>{app.studentEmail || `Student ID: ${app.studentId}`}</td>
                          <td style={{padding: '12px'}}>{app.stage}</td>
                          <td style={{padding: '12px'}}><span className={`badge badge-${(app.status||'').toLowerCase()}`}>{app.status}</span></td>
                          <td style={{padding: '12px'}}>
                            <button className="action-btn btn-view">View Resume</button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            )}
            
            <div className="profile-card">
              <h3>Select a different job to review:</h3>
              <div style={{display: 'flex', gap: '10px', flexWrap: 'wrap'}}>
                {jobs.map((d, i) => (
                  <button key={i} className="action-btn btn-view" onClick={() => loadApplications(d.id)}>
                    {d.role} @ {d.company}
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}

        {/* PIPELINE TAB */}
        {tab === 'pipeline' && (
          <div>
            <div className="dash-topbar">
              <div><h1>Candidate Pipeline</h1><p>{selectedJob ? `Managing candidates for ${selectedJob.role}` : 'Select a job.'}</p></div>
              {selectedJob && <button className="action-btn btn-view" onClick={() => { setFunnelJobId(null); setTab("jobs"); }}>← Back</button>}
            </div>
            <div className="profile-card">
              {!selectedJob ? <div className="empty-state"><p>Select a job from "My Job Postings".</p></div> : selectedJob.candidates.length === 0 ? <div className="empty-state"><p>No candidates applied yet.</p></div> : (
                <div className="coord-table">
                  <table>
                    <thead><tr><th>Candidate Name</th><th>Email</th><th>Current Round</th><th>Status</th><th>Actions</th></tr></thead>
                    <tbody>
                      {selectedJob.candidates.map((c, i) => (
                        <tr key={i}>
                          <td>{c.name}</td><td>{c.email}</td><td>Round {c.roundIdx}</td>
                          <td><span className={`badge badge-${c.status.toLowerCase()}`}>{c.status}</span></td>
                          <td>
                            <button className="action-btn btn-verify" style={{marginRight: '8px'}} onClick={() => advanceCandidate(c.id)}>Advance</button>
                            <button className="action-btn btn-delete" onClick={() => rejectCandidate(c.id)}>Reject</button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}