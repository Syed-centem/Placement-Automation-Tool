import { useState, useEffect } from "react";

export default function AdminDashboard({ user, onLogout }) {
  const [tab, setTab] = useState("overview");
  const [stats, setStats] = useState({ totalStudents: 0, totalTpos: 0, totalCoordinators: 0, activeDrives: 0 });
  const [usersList, setUsersList] = useState([]);
  const [loading, setLoading] = useState(false);
  
  // ✅ NEW: Maintenance Mode State
  const [isMaintenanceMode, setIsMaintenanceMode] = useState(false);

  const loadData = () => {
    if (tab === "overview") {
      fetch("http://localhost:8080/api/admin/stats")
        .then(res => res.json())
        .then(data => setStats(data))
        .catch(err => console.error("Failed to fetch stats:", err));
    }

    if (tab === "users") {
      setLoading(true);
      fetch("http://localhost:8080/api/admin/users")
        .then(res => res.json())
        .then(data => {
          setUsersList(Array.isArray(data) ? data : []);
          setLoading(false);
        })
        .catch(err => {
          console.error("Failed to fetch users:", err);
          setLoading(false);
        });
    }

    // ✅ Load Maintenance status when entering Settings tab
    if (tab === "settings") {
      fetch("http://localhost:8080/api/admin/maintenance")
        .then(res => res.json())
        .then(data => setIsMaintenanceMode(data.maintenanceMode))
        .catch(err => console.error("Failed to fetch maintenance status:", err));
    }
  };

  useEffect(() => {
    loadData();
  }, [tab]);

  const handleDeleteUser = async (userId) => {
    if(window.confirm("Are you sure you want to permanently delete this user? This cannot be undone.")) {
      try {
        const res = await fetch(`http://localhost:8080/api/admin/users/${userId}`, { method: "DELETE" });
        if (res.ok) {
          setUsersList(prev => prev.filter(u => u.id !== userId));
          alert("User deleted successfully.");
          loadData();
        } else {
          alert("Failed to delete user.");
        }
      } catch (error) {
        alert("Cannot connect to server to delete user.");
      }
    }
  };

  // ✅ NEW: Toggle Maintenance Mode Function
  const toggleMaintenance = async () => {
    const newState = !isMaintenanceMode;
    const msg = newState 
      ? "⚠️ WARNING: Enabling Maintenance Mode will immediately lock out all Students, TPOs, and Coordinators. Do you wish to proceed?" 
      : "Disable Maintenance Mode? All users will be able to log in again.";
      
    if (window.confirm(msg)) {
      try {
        const res = await fetch("http://localhost:8080/api/admin/maintenance", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ status: newState })
        });
        const data = await res.json();
        setIsMaintenanceMode(data.maintenanceMode);
        alert(data.maintenanceMode ? "System is now in Maintenance Mode." : "System is back online.");
      } catch (error) {
        alert("Failed to communicate with the server.");
      }
    }
  };

  return (
    <div className="dash-layout">
      {/* SIDEBAR */}
      <div className="dash-sidebar">
        <div className="s-logo">Placement<span>Portal</span></div>
        <div className="s-user">
          <div className="s-avatar" style={{background: '#e11d48'}}>{(user.name || 'A').charAt(0).toUpperCase()}</div>
          <div className="s-name">{user.name}</div>
          <div className="s-role">System Admin</div>
        </div>
        <div className="dash-nav">
          {[['overview', '📊', 'System Overview'], ['users', '👥', 'Manage Users'], ['settings', '⚙️', 'System Settings']].map(([id, icon, label]) => (
            <a key={id} className={tab === id ? 'active' : ''} onClick={() => setTab(id)}>
              <span className="nav-icon">{icon}</span> {label}
            </a>
          ))}
        </div>
        <div className="dash-logout"><button onClick={onLogout}>← Logout</button></div>
      </div>

      {/* MAIN CONTENT */}
      <div className="dash-main">
        {/* OVERVIEW TAB */}
        {tab === 'overview' && (
          <div>
            <div className="dash-topbar">
              <div><h1>Admin Overview</h1><p>Live system-wide placement statistics</p></div>
              <button className="action-btn btn-view" onClick={loadData}>🔄 Refresh Data</button>
            </div>
            
            <div className="stat-cards">
              <div className="stat-card" style={{borderTop: '4px solid #3b82f6'}}><div className="stat-val">{stats.totalStudents}</div><div className="stat-label">Total Students</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #10b981'}}><div className="stat-val">{stats.totalTpos}</div><div className="stat-label">Total TPOs</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #8b5cf6'}}><div className="stat-val">{stats.totalCoordinators}</div><div className="stat-label">Coordinators</div></div>
              <div className="stat-card" style={{borderTop: '4px solid #f59e0b'}}><div className="stat-val">{stats.activeDrives}</div><div className="stat-label">Active Drives</div></div>
            </div>

            <div className="profile-card">
              <h3>System Health & Quick Actions</h3>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '20px', marginTop: '15px' }}>
                <div style={{ background: '#f8fafc', padding: '15px', borderRadius: '8px', border: '1px solid #e2e8f0' }}>
                  <h4 style={{marginBottom: '10px'}}>🚀 System Status</h4>
                  <p style={{fontSize: '14px', color: '#16a34a', fontWeight: 'bold'}}>✅ Connected to MySQL Database</p>
                  <p style={{fontSize: '13px', color: '#64748b'}}>Tracking live real-time metrics.</p>
                </div>
                <div style={{ background: '#f8fafc', padding: '15px', borderRadius: '8px', border: '1px solid #e2e8f0' }}>
                  <h4 style={{marginBottom: '10px'}}>🛠️ Quick Tools</h4>
                  <button className="action-btn btn-view" onClick={() => setTab('users')}>Go to User Management</button>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* USERS TAB */}
        {tab === 'users' && (
          <div>
            <div className="dash-topbar">
              <div><h1>Manage Users</h1><p>View or remove registered system users</p></div>
              <button className="action-btn btn-view" onClick={loadData}>🔄 Refresh List</button>
            </div>
            
            <div className="profile-card">
              <h3>Live Database Users ({usersList.length})</h3>
              {loading ? (
                <p style={{padding: '20px', color: '#666'}}>Loading live user data from MySQL...</p>
              ) : usersList.length === 0 ? (
                <p style={{padding: '20px', color: '#666'}}>No users found in the database.</p>
              ) : (
                <div className="coord-table">
                  <table style={{width: '100%', textAlign: 'left', borderCollapse: 'collapse'}}>
                    <thead>
                      <tr style={{background: '#f1f5f9', borderBottom: '2px solid #cbd5e1'}}>
                        <th style={{padding: '12px'}}>Name</th>
                        <th style={{padding: '12px'}}>Email</th>
                        <th style={{padding: '12px'}}>Role</th>
                        <th style={{padding: '12px'}}>Status</th>
                        <th style={{padding: '12px'}}>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {usersList.map((u) => (
                        <tr key={u.id} style={{borderBottom: '1px solid #e2e8f0'}}>
                          <td style={{padding: '12px', fontWeight: 'bold'}}>{u.name}</td>
                          <td style={{padding: '12px'}}>{u.email}</td>
                          <td style={{padding: '12px'}}><span style={{background: '#e2e8f0', padding: '4px 8px', borderRadius: '4px', fontSize: '12px', fontWeight: 'bold'}}>{u.role}</span></td>
                          <td style={{padding: '12px'}}>
                            <span style={{color: u.status === 'Active' ? '#16a34a' : '#dc2626', fontWeight: 'bold'}}>
                              {u.status}
                            </span>
                          </td>
                          <td style={{padding: '12px'}}>
                            <button 
                              className="action-btn btn-delete" 
                              onClick={() => handleDeleteUser(u.id)} 
                              disabled={u.id === user.id}
                              style={{ opacity: u.id === user.id ? 0.5 : 1, cursor: u.id === user.id ? 'not-allowed' : 'pointer'}}
                            >
                              {u.id === user.id ? "Current User" : "Delete"}
                            </button>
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

        {/* SETTINGS TAB */}
        {tab === 'settings' && (
          <div>
            <div className="dash-topbar"><div><h1>System Settings</h1><p>Configure global platform rules</p></div></div>
            <div className="profile-card">
              <h3>Maintenance Mode</h3>
              <p style={{color: '#64748b', fontSize: '14px', marginBottom: '15px'}}>
                {isMaintenanceMode 
                  ? "⚠️ System is currently LOCKED. Only Admins can access the portal." 
                  : "Enable maintenance mode to temporarily prevent non-admins from logging in."}
              </p>
              
              {/* ✅ NEW: Interactive Toggle Button */}
              <button 
                onClick={toggleMaintenance}
                style={{ 
                  background: isMaintenanceMode ? '#16a34a' : '#dc2626', 
                  color: 'white', 
                  padding: '12px 24px', 
                  border: 'none', 
                  borderRadius: '6px', 
                  cursor: 'pointer',
                  fontWeight: 'bold',
                  fontSize: '14px'
                }}
              >
                {isMaintenanceMode ? "Turn System Back Online" : "Enable Maintenance Mode"}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}