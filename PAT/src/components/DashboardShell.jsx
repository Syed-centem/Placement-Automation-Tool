import { useState, useEffect } from "react";
import { Menu, X, Command, Sun, Moon, LogOut } from "lucide-react";
import NotificationBell from "./NotificationBell";
import CommandPalette from "./CommandPalette";

export default function DashboardShell({
  user,
  roleLabel,
  accentColor = "#6366f1",
  navItems = [],
  activeTab,
  onTabChange,
  onLogout,
  dark,
  onToggleTheme,
  commandExtras = [],
  children,
}) {
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [cmdOpen, setCmdOpen] = useState(false);

  useEffect(() => {
    function handleKey(e) {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setCmdOpen((o) => !o);
      }
    }
    window.addEventListener("keydown", handleKey);
    return () => window.removeEventListener("keydown", handleKey);
  }, []);

  const commandItems = [
    ...navItems.map((n) => ({
      id: `nav-${n.id}`,
      label: n.label,
      group: "Navigation",
      icon: n.icon,
      action: () => onTabChange(n.id),
    })),
    ...commandExtras,
  ];

  return (
    <div className="app-shell">
      {drawerOpen && <div className="mobile-backdrop" onClick={() => setDrawerOpen(false)} />}

      <aside className={`sidebar ${drawerOpen ? "sidebar-open" : ""}`}>
        <div className="sidebar-brand">
          <div className="brand-mark" style={{ background: accentColor }}>
            P
          </div>
          <div>
            <div className="brand-title">PAT Career OS</div>
            <div className="brand-sub">Campus Recruitment</div>
          </div>
          <button className="mobile-close" onClick={() => setDrawerOpen(false)}>
            <X size={18} />
          </button>
        </div>

        <div className="sidebar-user">
          <div className="user-avatar" style={{ background: accentColor }}>
            {(user?.name || user?.fullName || "U").charAt(0).toUpperCase()}
          </div>
          <div className="user-meta">
            <div className="user-name">{user?.name || user?.fullName}</div>
            <div className="user-role-pill">{roleLabel}</div>
          </div>
        </div>

        <nav className="sidebar-nav">
          {navItems.map((item) => (
            <button
              key={item.id}
              className={`nav-item ${activeTab === item.id ? "active" : ""}`}
              onClick={() => {
                onTabChange(item.id);
                setDrawerOpen(false);
              }}
            >
              <span className="nav-icon">{item.icon}</span>
              <span className="nav-label">{item.label}</span>
              {item.badge != null && item.badge > 0 && (
                <span className="nav-badge">{item.badge}</span>
              )}
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button className="nav-item logout-item" onClick={onLogout}>
            <LogOut size={16} />
            <span>Sign Out</span>
          </button>
        </div>
      </aside>

      <div className="shell-main">
        <header className="topbar">
          <div className="topbar-left">
            <button className="icon-btn mobile-menu-btn" onClick={() => setDrawerOpen(true)}>
              <Menu size={20} />
            </button>
            <button className="cmd-trigger" onClick={() => setCmdOpen(true)}>
              <Command size={14} />
              <span>Search drives, tabs, actions...</span>
              <kbd>Ctrl K</kbd>
            </button>
          </div>

          <div className="topbar-right">
            <NotificationBell />
            <button
              className="icon-btn"
              onClick={onToggleTheme}
              title={dark ? "Switch to Light Mode" : "Switch to Dark Mode"}
            >
              {dark ? <Sun size={18} /> : <Moon size={18} />}
            </button>
          </div>
        </header>

        <main className="shell-content">{children}</main>
      </div>

      <CommandPalette
        open={cmdOpen}
        onClose={(val) => setCmdOpen(typeof val === "boolean" ? val : false)}
        items={commandItems}
        onToggleTheme={onToggleTheme}
        dark={dark}
        onLogout={onLogout}
      />
    </div>
  );
}
