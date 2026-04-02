import { useState, useEffect, useRef } from "react";

const DEPARTMENTS = ["CSE", "ISE", "ECE", "EEE", "MECH", "CIVIL", "AIML", "DS"];

// ── APPLIED DRIVES COMPONENT ──────────────────────────────────────────────
function AppliedDrives({ userId, userEmail, reloadTick }) {
  const [applications, setApplications] = useState([]);

  useEffect(() => {
    fetch(`http://localhost:8080/applications/student/${userId}/applied`)
      .then(r => r.json())
      .then(data => setApplications(Array.isArray(data) ? data : []))
      .catch(() => setApplications([])); // Safely fallback to empty array
  }, [userId, reloadTick]); 

  async function deleteApplication(app) {
    if (!window.confirm(`Delete your application to ${app.company}? This cannot be undone.`)) return;
    try {
      const res = await fetch(`http://localhost:8080/applications/${app.applicationId}`, { method: "DELETE" });
      if (!res.ok) throw new Error();
      setApplications(prev => prev.filter(a => a.applicationId !== app.applicationId));
    } catch {
      alert("Failed to delete application.");
    }
  }

  return (
    <div>
      <div className="dash-topbar"><div><h1>Applied Drives</h1><p>Your placement drive applications</p></div></div>
      {applications.length === 0
        ? <div className="profile-card"><div className="empty-state"><div className="e-icon">📋</div><p>You haven't applied to any drives yet.</p></div></div>
        : applications.map((a, i) => (
          <div className="content-item" key={a.applicationId || i} style={{ flexDirection: 'column', gap: 8 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', width: '100%' }}>
              <div>
                <h4 style={{ fontSize: 18, fontWeight: 800, color: '#1a0e06', marginBottom: 6 }}>
                  {a.company}{a.role ? ' — ' + a.role : ''}
                </h4>
                
                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', marginBottom: '8px', fontSize: '13px', fontWeight: 'bold' }}>
                   {a.jobType && <span style={{ color: '#0056b3', background: '#e2eef9', padding: '4px 8px', borderRadius: '4px' }}>💼 {a.jobType}</span>}
                   {a.ctc && <span style={{ color: '#155724', background: '#d4edda', padding: '4px 8px', borderRadius: '4px' }}>💰 {a.ctc} LPA</span>}
                </div>

                <p style={{ fontSize: 13, color: '#6b5a4e', marginBottom: 5 }}>
                  📅 {a.driveDate}{a.driveTime ? '  ⏰ ' + a.driveTime : ''}{a.venue ? '  📍 ' + a.venue : ''}
                </p>
                <p style={{ fontSize: 13, color: '#6b5a4e', marginBottom: 0 }}>
                  {a.minCgpa && <span style={{marginRight: '15px'}}>🎓 Min CGPA: {a.minCgpa}</span>}
                  {a.rounds && <span>🔄 Rounds: {a.rounds}</span>}
                </p>
              </div>
              <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 8 }}>
                <span className={`badge badge-${(a.applicationStatus || "applied").toLowerCase()}`}>{a.applicationStatus || "Applied"}</span>
                <button className="action-btn btn-delete" onClick={() => deleteApplication(a)}>Delete</button>
              </div>
            </div>
          </div>
        ))
      }
    </div>
  );
}

// ── AVAILABLE DRIVES COMPONENT ────────────────────────────────────────────
function AvailableDrives({ userId, userName, userEmail, onApplicationSuccess }) {
  const [drives, setDrives] = useState([]);
  const [applying, setApplying] = useState(null); 
  const [appData, setAppData] = useState(null);   
  const [reloadTick, setReloadTick] = useState(0);

  useEffect(() => {
    fetch(`http://localhost:8080/applications/student/${userId}/available`)
      .then(r => r.json())
      .then(data => setDrives(Array.isArray(data) ? data : []))
      .catch(() => setDrives([])); // Safely fallback to empty array
  }, [userId, reloadTick]);

  function openApply(drive) {
    fetch(`http://localhost:8080/api/student/profile/${userId}`)
      .then(r => r.json())
      .then(d => {
        setAppData({
          name: d.name || userName || '', email: d.email || userEmail || '', phone: d.phone || '',
          linkedin: d.linkedin || '', address: d.address || '', gradYear: d.gradYear || '',
          cgpa: d.cgpa || '', department: d.department || '', college: d.college || '',
          degreeName: d.degreeName || '', specialization: d.specialization || '', yearDegree: d.yearDegree || '',
          softSkills: d.softSkills || '', techSkills: d.techSkills || ''
        });
        setApplying(drive);
      })
      .catch(() => alert("Failed to load profile. Please complete your profile first."));
  }

  function f(field) { 
    return { 
      value: appData[field] || '', // Safe fallback prevents React uncontrolled warnings
      onChange: e => setAppData(p => ({ ...p, [field]: e.target.value })) 
    }; 
  }

  async function submitApplication() {
    try {
      const res = await fetch("http://localhost:8080/applications", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ studentId: userId, driveId: applying.id, stage: 'Applied', status: 'Pending' })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.message || "Failed to submit application.");
      alert(`Application submitted to ${applying.company}! Good luck!`);
      
      setApplying(null);
      setAppData(null);
      setReloadTick(prev => prev + 1);
      if (onApplicationSuccess) onApplicationSuccess(); 
      
    } catch (error) { alert(error.message || "Failed to submit application. Please try again."); }
  }

  if (applying && appData) {
    return (
      <div>
        <div className="dash-topbar">
          <div>
            <h1>Apply — {applying.company}{applying.role ? ' (' + applying.role + ')' : ''}</h1>
            <p>Review and edit your details for this application. Changes here won't affect your saved profile.</p>
          </div>
          <button className="action-btn btn-view" style={{ padding:'10px 20px', fontSize:13 }} onClick={() => setApplying(null)}>← Back</button>
        </div>

        <div className="profile-card" style={{ background: '#f8fafc', borderLeft: '4px solid #2c3e50' }}>
          <h3 style={{ borderBottom: '1px solid #e2e8f0', paddingBottom: '10px', marginBottom: '15px' }}>Job & Drive Details</h3>
          <div style={{ display:'grid', gridTemplateColumns: '1fr 1fr', gap: '15px', fontSize: '14px', color:'#334155' }}>
            <div><strong>🏢 Type:</strong> {applying.companyType || 'N/A'}</div>
            <div><strong>💼 Role:</strong> {applying.jobType || 'N/A'}</div>
            <div><strong>💰 CTC:</strong> {applying.ctc ? applying.ctc + ' LPA' : 'N/A'} {applying.stipend ? `(Stipend: ₹${applying.stipend}/mo)` : ''}</div>
            <div><strong>📍 Location:</strong> {applying.location || 'N/A'}</div>
            <div><strong>📅 Date:</strong> {applying.driveDate || 'N/A'} {applying.driveTime ? `at ${applying.driveTime}` : ''}</div>
            <div><strong>💻 Mode:</strong> {applying.driveMode || 'N/A'} {applying.venue ? `(${applying.venue})` : ''}</div>
            <div><strong>🎓 Min CGPA:</strong> {applying.minCgpa || 'No Limit'}</div>
            <div><strong>📝 Rounds:</strong> {applying.rounds || 'N/A'}</div>
            <div><strong>⏳ Deadline:</strong> <span style={{color: '#e11d48', fontWeight: 'bold'}}>{applying.registrationDeadline || 'N/A'}</span></div>
            <div><strong>📜 Bond:</strong> {applying.bondDetails || 'None'}</div>
          </div>
          {applying.jdLink && (
            <div style={{ marginTop: '15px', paddingTop: '10px', borderTop: '1px dashed #cbd5e1' }}>
              <a href={applying.jdLink} target="_blank" rel="noreferrer" style={{ color: '#2563eb', textDecoration: 'none', fontWeight: 'bold' }}>🔗 View Detailed Job Description</a>
            </div>
          )}
        </div>

        <div className="profile-card">
          <h3>Personal Information</h3>
          <div className="form-grid">
            <div className="form-field"><label>Full Name</label><input type="text" {...f('name')} /></div>
            <div className="form-field"><label>Email</label><input type="text" {...f('email')} /></div>
            <div className="form-field"><label>Phone</label><input type="text" {...f('phone')} placeholder="+91 XXXXX XXXXX" /></div>
            <div className="form-field"><label>LinkedIn</label><input type="text" {...f('linkedin')} placeholder="linkedin.com/in/yourname" /></div>
            <div className="form-field"><label>Year of Graduation</label><input type="text" {...f('gradYear')} placeholder="e.g. 2025" /></div>
            <div className="form-field full"><label>Address</label><textarea {...f('address')} placeholder="Your address" /></div>
          </div>
        </div>

        <div className="profile-card">
          <h3>Academic Details</h3>
          <div className="form-grid three">
            <div className="form-field"><label>CGPA</label><input type="text" {...f('cgpa')} placeholder="e.g. 8.5" /></div>
            <div className="form-field">
              <label>Department</label>
              <input type="text" value={appData.department || ''} readOnly style={{ backgroundColor: '#e9ecef', color: '#6c757d', cursor: 'not-allowed' }} title="Your department is locked for this application based on your profile." />
            </div>
            <div className="form-field"><label>College</label><input type="text" {...f('college')} placeholder="College name" /></div>
            <div className="form-field"><label>Degree</label><input type="text" {...f('degreeName')} placeholder="e.g. B.Tech" /></div>
            <div className="form-field"><label>Specialization</label><input type="text" {...f('specialization')} placeholder="e.g. Computer Science" /></div>
            <div className="form-field"><label>Year of Passing</label><input type="text" {...f('yearDegree')} placeholder="e.g. 2025" /></div>
          </div>
        </div>

        <div className="profile-card">
          <h3>Skills</h3>
          <div className="form-grid">
            <div className="form-field"><label>Soft Skills</label><input type="text" {...f('softSkills')} placeholder="e.g. Communication, Leadership" /></div>
            <div className="form-field"><label>Technical Skills</label><input type="text" {...f('techSkills')} placeholder="e.g. Java, React, MySQL" /></div>
          </div>
        </div>

        <div style={{ textAlign:'center', marginBottom: 40 }}>
          <button className="save-btn" style={{ padding:'14px 48px', fontSize:16 }} onClick={submitApplication}>
            Submit Application to {applying.company}
          </button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div className="dash-topbar">
        <div><h1>Available Drives</h1><p>Placement drives open for students</p></div>
        <button className="action-btn btn-view" onClick={() => setReloadTick(prev => prev + 1)}>Refresh</button>
      </div>
      {drives.length === 0
        ? <div className="profile-card"><div className="empty-state"><div className="e-icon">🏢</div><p>No drives available right now.</p></div></div>
        : drives.map(d => (
          <div className="content-item" key={d.id} style={{ flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', width: '100%' }}>
              <div>
                <h4 style={{ fontSize: 18, fontWeight: 800, color: '#1a0e06', marginBottom: 6 }}>
                  {d.company}{d.role ? ' — ' + d.role : ''}
                </h4>
                
                <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginBottom: '10px', fontSize: '12px', fontWeight: 'bold' }}>
                  {d.jobType && <span style={{ background: '#f0f4f8', color: '#0056b3', padding: '4px 8px', borderRadius: '6px' }}>💼 {d.jobType}</span>}
                  {d.ctc && <span style={{ background: '#e6f4ea', color: '#155724', padding: '4px 8px', borderRadius: '6px' }}>💰 {d.ctc} LPA</span>}
                  {d.driveMode && <span style={{ background: '#fef5e5', color: '#856404', padding: '4px 8px', borderRadius: '6px' }}>💻 Mode: {d.driveMode}</span>}
                  {d.registrationDeadline && <span style={{ background: '#fce8e6', color: '#c5221f', padding: '4px 8px', borderRadius: '6px' }}>⏳ Deadline: {d.registrationDeadline}</span>}
                </div>

                <p style={{ fontSize: 13, color: '#6b5a4e', marginBottom: 3 }}>
                  📅 Date: {d.driveDate}{d.driveTime ? '  ⏰ ' + d.driveTime : ''}{d.venue ? '  📍 ' + d.venue : ''}
                </p>
                <p style={{ fontSize: 13, color: '#6b5a4e', marginBottom: 0 }}>
                  {d.minCgpa && <span style={{marginRight: '15px'}}>🎓 Min CGPA: {d.minCgpa}</span>}
                  {d.eligibleBranches && <span style={{marginRight: '15px'}}>📚 Branches: {d.eligibleBranches}</span>}
                </p>
              </div>
              <button className="save-btn" style={{ marginTop: 0, padding: '10px 24px', fontSize: 14 }} onClick={() => openApply(d)}>View & Apply</button>
            </div>
          </div>
        ))
      }
    </div>
  );
}

// ── MAIN DASHBOARD COMPONENT ──────────────────────────────────────────────
export default function StudentDashboard({ user, onLogout }) {
  const [tab, setTab] = useState("overview");
  
  // ADD THIS LINE:
  const fileInputRef = useRef(null); 
  
  // Profile State (with resumeUrl added)
  const [profile, setProfile] = useState({ phone:'', linkedin:'', address:'', gradYear:'', cgpa:'', department:'', college:'', school10:'', score10:'', year10:'', school12:'', score12:'', year12:'', degreeName:'', specialization:'', yearDegree:'', aadharNumber:'', resumeUrl:'' });
  
  const [softSkills, setSoftSkills] = useState([]);
  const [techSkills, setTechSkills] = useState([]);
  const [softInput, setSoftInput] = useState("");
  const [techInput, setTechInput] = useState("");
  
  const [overviewApps, setOverviewApps] = useState([]);
  const [reloadTick, setReloadTick] = useState(0);

  // Resume Upload States
  const [resumeFile, setResumeFile] = useState(null);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    if (!user || !user.userId) return;

    // Load student profile
    fetch(`http://localhost:8080/api/student/profile/${user.userId}`)
      .then(r => r.json())
      .then(d => {
        if (!d.userId) return;
        setProfile({ phone:d.phone||'', linkedin:d.linkedin||'', address:d.address||'', gradYear:d.gradYear||'', cgpa:d.cgpa||'', department:d.department||'', college:d.college||'', school10:d.school10||'', score10:d.score10||'', year10:d.year10||'', school12:d.school12||'', score12:d.score12||'', year12:d.year12||'', degreeName:d.degreeName||'', specialization:d.specialization||'', yearDegree:d.yearDegree||'', aadharNumber:d.aadharNumber||'', resumeUrl:d.resumeUrl||'' });
        if (d.softSkills) setSoftSkills(d.softSkills.split(",").filter(Boolean));
        if (d.techSkills) setTechSkills(d.techSkills.split(",").filter(Boolean));
      }).catch(() => {});

    // Load applied drives for Overview dashboard stats
    fetch(`http://localhost:8080/applications/student/${user.userId}/applied`)
      .then(r => r.json())
      .then(data => setOverviewApps(Array.isArray(data) ? data : []))
      .catch(() => setOverviewApps([]));
  }, [user?.userId, reloadTick]);
  
  async function saveProfile() {
    const body = { userId: user.userId, ...profile, softSkills: softSkills.join(","), techSkills: techSkills.join(",") };
    try {
      const res = await fetch("http://localhost:8080/api/student/profile", { method:"POST", headers:{"Content-Type":"application/json"}, body: JSON.stringify(body) });
      if (res.ok) alert("Profile saved successfully!");
      else alert("Failed to save profile.");
    } catch { alert("Cannot connect to server."); }
  }

async function handleResumeUpload() {
    // 1. Safely grab the file directly from the React Ref
    const fileList = fileInputRef.current?.files;

    if (!fileList || fileList.length === 0) {
      alert("Please click 'Choose File' to select a PDF or Word document first.");
      return;
    }

    const actualFile = fileList;
    setUploading(true);
    
    // 2. Create FormData
    const formData = new FormData();
    formData.append("file", actualFile);

    console.log("✅ Ready to send file:", actualFile.name, "| Size:", actualFile.size);

    try {
      const res = await fetch(`http://localhost:8080/api/student/profile/${user.userId}/resume`, {
        method: "POST",
        body: formData 
      });

      let responseData;
      const contentType = res.headers.get("content-type");
      if (contentType && contentType.indexOf("application/json") !== -1) {
        responseData = await res.json();
      } else {
        responseData = { message: await res.text() };
      }

      if (res.ok) {
        alert("Resume uploaded successfully! HRs can now view it.");
        fileInputRef.current.value = ""; // Clear the input visually
        setProfile(prev => ({ ...prev, resumeUrl: responseData.resumeUrl }));
      } else {
        console.error("❌ Backend rejected the file:", responseData);
        alert(`Upload Failed: ${responseData.message}`);
      }
    } catch (err) {
      console.error("❌ Network error:", err);
      alert("Network Error: Could not reach the server.");
    } finally {
      setUploading(false);
    }
  }
  function p(field) { 
    return { 
      value: profile[field] || '', // Safe fallback prevents React warnings
      onChange: e => setProfile(prev => ({ ...prev, [field]: e.target.value })) 
    }; 
  }

  // Prevents crash if user object is temporarily missing
  if (!user) return <div>Loading...</div>;

  return (
    <div className="dash-layout">
      <div className="dash-sidebar">
        <div className="s-logo">Placement<span>Portal</span></div>
        <div className="s-user">
          <div className="s-avatar">{(user.name||'S').charAt(0).toUpperCase()}</div>
          <div className="s-name">{user.name}</div>
          <div className="s-role">Student</div>
        </div>
        <div className="dash-nav">
          {[['overview','🏠','Overview'],['profile','👤','My Profile & Resume'],['academic','🎓','Academic Records'],['identification','🪪','Identification'],['skills','💡','Skills & Certificates'],['drives','📋','Applied Drives'],['available','🏢','Available Drives']].map(([id,icon,label]) => (
            <a key={id} className={tab===id?'active':''} onClick={() => setTab(id)}><span className="nav-icon">{icon}</span> {label}</a>
          ))}
        </div>
        <div className="dash-logout"><button onClick={onLogout}>← Logout</button></div>
      </div>

      <div className="dash-main">
        {tab === 'overview' && (
          <div>
            <div className="dash-topbar"><div><h1>Welcome back, {user.name?.split(' ') || 'Student'}</h1><p>Here's your placement activity summary</p></div></div>
            
            <div className="stat-cards">
              <div className="stat-card"><div className="stat-val">{overviewApps.length}</div><div className="stat-label">Drives Applied</div></div>
              <div className="stat-card"><div className="stat-val">{overviewApps.filter(a => a.stage && a.stage !== 'Applied').length}</div><div className="stat-label">Interviews Scheduled</div></div>
              <div className="stat-card"><div className="stat-val">{overviewApps.filter(a => a.applicationStatus === 'Selected').length}</div><div className="stat-label">Offers Received</div></div>
              <div className="stat-card"><div className="stat-val">{overviewApps.filter(a => a.applicationStatus === 'Pending').length}</div><div className="stat-label">Feedback Pending</div></div>
            </div>

            <div className="profile-card">
              <h3>Recent Activity</h3>
              {overviewApps.length === 0 ? (
                <div className="empty-state"><div className="e-icon">📭</div><p>No recent applications yet. Go to "Available Drives" to start applying!</p></div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '15px', marginTop: '15px' }}>
                  {overviewApps.slice(0, 4).map((app, i) => (
                    <div key={i} style={{ display: 'flex', justifyContent: 'space-between', paddingBottom: '12px', borderBottom: '1px solid #eee' }}>
                      <div>
                        <strong>You applied for {app.company}</strong>
                        <div style={{ fontSize: '12px', color: '#666', marginTop: '4px' }}>{app.role || 'Placement Drive'}</div>
                      </div>
                      <span className={`badge badge-${(app.applicationStatus || "applied").toLowerCase()}`}>
                        {app.applicationStatus || "Applied"}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}

        {tab === 'profile' && (
          <div>
            <div className="dash-topbar"><div><h1>My Profile & Resume</h1><p>Personal contact information and your CV</p></div></div>
            
            {/* RESUME UPLOAD SECTION */}
            <div className="profile-card">
              <h3>Resume / CV</h3>
              <p style={{color: '#64748b', fontSize: '14px', marginBottom: '15px'}}>Upload your latest resume in PDF or DOC/DOCX format. HRs will view this when reviewing your application.</p>
              
              {profile.resumeUrl ? (
                <div style={{marginBottom: '15px', padding: '12px', background: '#ecfdf5', color: '#065f46', borderRadius: '5px', border: '1px solid #10b981'}}>
                  ✅ <strong>Resume Uploaded</strong> (HRs can view your active resume)
                  {/* ✅ Added link to view the PDF */}
                  {profile.resumeUrl !== 'uploaded' && (
                    <a href={`http://localhost:8080${profile.resumeUrl}`} target="_blank" rel="noreferrer" style={{marginLeft: '15px', color: '#1a73e8', textDecoration: 'underline'}}>
                      View Current Resume
                    </a>
                  )}
                </div>
              ) : (
                <div style={{marginBottom: '15px', padding: '12px', background: '#fef2f2', color: '#991b1b', borderRadius: '5px', border: '1px solid #ef4444'}}>
                  ⚠️ <strong>No Resume Found.</strong> Please upload a resume below so HRs can shortlist you.
                </div>
              )}

              <div style={{display: 'flex', alignItems: 'center', gap: '15px', background: '#f8fafc', padding: '15px', borderRadius: '8px', border: '1px dashed #cbd5e1'}}>
                <input 
  type="file" 
  accept=".pdf,.doc,.docx" 
  ref={fileInputRef} 
  style={{ flex: 1, padding: '8px', background: 'white', borderRadius: '5px' }}
/>
                <button 
  className="save-btn"
  onClick={handleResumeUpload} 
  disabled={uploading} // ✅ Removed the !resumeFile check
  style={{ 
    margin: 0, 
    padding: '10px 20px',
    opacity: uploading ? 0.6 : 1, 
    cursor: uploading ? 'not-allowed' : 'pointer' 
  }}
>
  {uploading ? 'Uploading...' : 'Upload Resume'}
</button>
              </div>
            </div>

            <div className="profile-card">
              <h3>Personal Information</h3>
              <div className="form-grid">
                <div className="form-field"><label>Full Name</label><input type="text" value={user.name || ''} readOnly /></div>
                <div className="form-field"><label>Email</label><input type="text" value={user.email || ''} readOnly /></div>
                <div className="form-field"><label>Phone Number</label><input type="text" {...p('phone')} placeholder="+91 XXXXX XXXXX" /></div>
                <div className="form-field"><label>LinkedIn Profile</label><input type="text" {...p('linkedin')} placeholder="linkedin.com/in/yourname" /></div>
                <div className="form-field"><label>Year of Graduation</label>
                  <select {...p('gradYear')}>
                    <option value="">Select year</option>
                    {['2024','2025','2026','2027','2028'].map(y => <option key={y}>{y}</option>)}
                  </select>
                </div>
                <div className="form-field full"><label>Address</label><textarea {...p('address')} placeholder="Your full address"></textarea></div>
              </div>
              <button className="save-btn" onClick={saveProfile}>Save Profile</button>
            </div>
          </div>
        )}

        {tab === 'academic' && (
          <div>
            <div className="dash-topbar"><div><h1>Academic Records</h1><p>Your educational qualifications</p></div></div>
            <div className="profile-card">
              <h3>CGPA / Percentage</h3>
              <div className="form-grid three">
                <div className="form-field"><label>Current CGPA</label><input type="text" {...p('cgpa')} placeholder="e.g. 8.5" /></div>
                <div className="form-field">
                  <label>Department</label>
                  <select {...p('department')}>
                    <option value="">Select Department</option>
                    {DEPARTMENTS.map(d => <option key={d} value={d}>{d}</option>)}
                  </select>
                </div>
                <div className="form-field"><label>College Name</label><input type="text" {...p('college')} placeholder="Your college name" /></div>
              </div>
            </div>
            <div className="profile-card">
              <h3>10th Standard</h3>
              <div className="form-grid">
                <div className="form-field"><label>School Name</label><input type="text" {...p('school10')} placeholder="School name" /></div>
                <div className="form-field"><label>Percentage / CGPA</label><input type="text" {...p('score10')} placeholder="e.g. 92%" /></div>
                <div className="form-field"><label>Year of Passing</label><input type="text" {...p('year10')} placeholder="e.g. 2019" /></div>
              </div>
            </div>
            <div className="profile-card">
              <h3>12th Standard</h3>
              <div className="form-grid">
                <div className="form-field"><label>School / College Name</label><input type="text" {...p('school12')} placeholder="School/College name" /></div>
                <div className="form-field"><label>Percentage / CGPA</label><input type="text" {...p('score12')} placeholder="e.g. 88%" /></div>
                <div className="form-field"><label>Year of Passing</label><input type="text" {...p('year12')} placeholder="e.g. 2021" /></div>
              </div>
            </div>
            <div className="profile-card">
              <h3>Degree</h3>
              <div className="form-grid">
                <div className="form-field"><label>Degree Name</label><input type="text" {...p('degreeName')} placeholder="e.g. B.Tech" /></div>
                <div className="form-field"><label>Specialization</label><input type="text" {...p('specialization')} placeholder="e.g. Computer Science" /></div>
                <div className="form-field"><label>Year of Passing</label><input type="text" {...p('yearDegree')} placeholder="e.g. 2025" /></div>
              </div>
            </div>
            <button className="save-btn" onClick={saveProfile}>Save Academic Records</button>
          </div>
        )}

        {tab === 'identification' && (
          <div>
            <div className="dash-topbar"><div><h1>Identification</h1><p>Your identity documents</p></div></div>
            <div className="profile-card">
              <h3>Aadhaar Details</h3>
              <div className="form-grid">
                <div className="form-field"><label>Aadhaar Number</label><input type="text" {...p('aadharNumber')} placeholder="XXXX XXXX XXXX" maxLength={14} /></div>
              </div>
              <button className="save-btn" onClick={saveProfile}>Save Identification</button>
            </div>
          </div>
        )}

        {tab === 'skills' && (
          <div>
            <div className="dash-topbar"><div><h1>Skills & Certificates</h1><p>Your technical and soft skills</p></div></div>
            <div className="profile-card">
              <h3>Soft Skills</h3>
              <div className="skills-wrap">
                {softSkills.map((s,i) => <div key={i} className="skill-tag">{s} <span className="remove" onClick={() => setSoftSkills(prev => prev.filter((_,j)=>j!==i))}>×</span></div>)}
              </div>
              <div className="skill-add-row">
                <input type="text" value={softInput} onChange={e => setSoftInput(e.target.value)} placeholder="e.g. Communication, Leadership..." />
                <button onClick={() => { if(softInput.trim()){ setSoftSkills(prev => [...prev, softInput.trim()]); setSoftInput(""); } }}>Add</button>
              </div>
            </div>
            <div className="profile-card">
              <h3>Technical Skills</h3>
              <div className="skills-wrap">
                {techSkills.map((s,i) => <div key={i} className="skill-tag">{s} <span className="remove" onClick={() => setTechSkills(prev => prev.filter((_,j)=>j!==i))}>×</span></div>)}
              </div>
              <div className="skill-add-row">
                <input type="text" value={techInput} onChange={e => setTechInput(e.target.value)} placeholder="e.g. Java, React, MySQL..." />
                <button onClick={() => { if(techInput.trim()){ setTechSkills(prev => [...prev, techInput.trim()]); setTechInput(""); } }}>Add</button>
              </div>
            </div>
            <button className="save-btn" onClick={saveProfile}>Save Skills</button>
          </div>
        )}

        {tab === 'drives' && <AppliedDrives userId={user.userId} userEmail={user.email} reloadTick={reloadTick} />}
        {tab === 'available' && <AvailableDrives userId={user.userId} userName={user.name} userEmail={user.email} onApplicationSuccess={() => setReloadTick(p => p + 1)} />}
      </div>
    </div>
  );
}