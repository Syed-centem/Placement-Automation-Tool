import { Sun, Moon, ArrowRight, ShieldCheck, Sparkles, BarChart3, CalendarCheck2, Kanban, FileSpreadsheet } from "lucide-react";

export default function HomePage({ onGoToInfo, onGoToLogin, onGoToSignup, dark, onToggleTheme }) {
  return (
    <div>
      <header className="top-nav">
        <div className="brand-link" onClick={() => window.scrollTo({ top: 0, behavior: "smooth" })}>
          <div className="brand-mark">P</div>
          <span>PAT Career OS</span>
        </div>

        <nav className="top-nav-links">
          <a onClick={() => onGoToInfo("announcements")}>Circulars</a>
          <a onClick={() => onGoToInfo("companies")}>Recruiters</a>
          <a onClick={() => onGoToInfo("drives")}>Schedules</a>
          <button className="icon-btn" onClick={onToggleTheme} title="Toggle Theme">
            {dark ? <Sun size={17} /> : <Moon size={17} />}
          </button>

          <div className="nav-login-wrap">
            <button className="btn-primary">Sign In ▾</button>
            <div className="login-dropdown">
              <div className="login-dropdown-inner">
                <button onClick={() => onGoToLogin("Student")}>Student Portal <span>→</span></button>
                <button onClick={() => onGoToLogin("TPO")}>TPO Admin <span>→</span></button>
                <button onClick={() => onGoToLogin("HR")}>Recruiter / HR <span>→</span></button>
                <button onClick={() => onGoToLogin("Coordinator")}>Coordinator <span>→</span></button>
                <button onClick={() => onGoToLogin("Admin")}>System Admin <span>→</span></button>
              </div>
            </div>
          </div>
        </nav>
      </header>

      <section className="hero-section">
        <div className="hero-container">
          <div>
            <div className="hero-badge">
              <Sparkles size={14} /> Enterprise Campus Recruitment Operating System
            </div>
            <h1 className="hero-title">
              Where Top Campuses <br />
              <span className="gradient-text">Automate Placements</span> <br />
              End to End.
            </h1>
            <p className="hero-desc">
              Real-time eligibility &amp; auto-freeze rules, drag-and-drop Kanban pipelines, AI ATS resume scoring,
              conflict-free interview scheduling, mock coding readiness, and one-click NAAC/NBA reports.
            </p>
            <div className="hero-cta-row">
              <button className="btn-primary" onClick={() => onGoToLogin("Student")}>
                Launch Student Portal <ArrowRight size={16} />
              </button>
              <button className="btn-secondary" onClick={() => onGoToLogin("TPO")}>
                TPO Command Center
              </button>
              <button className="btn-secondary" onClick={onGoToSignup}>
                Create Account
              </button>
            </div>
          </div>

          <div className="hero-metrics-card">
            <div className="hero-metric">
              <div className="hero-metric-val">100%</div>
              <div className="hero-metric-lbl">Automated Eligibility Rules</div>
            </div>
            <div className="hero-metric">
              <div className="hero-metric-val">8-Stage</div>
              <div className="hero-metric-lbl">Live Kanban Pipeline</div>
            </div>
            <div className="hero-metric">
              <div className="hero-metric-val">0–100</div>
              <div className="hero-metric-lbl">PDFBox AI ATS Scorer</div>
            </div>
            <div className="hero-metric">
              <div className="hero-metric-val">.XLSX / .PDF</div>
              <div className="hero-metric-lbl">One-Click NAAC/NBA Exports</div>
            </div>
          </div>
        </div>
      </section>

      <section className="section-wrap">
        <div className="section-head">
          <h2>Built for Every Placement Stakeholder</h2>
          <p>Explore live circulars, partner companies, and campus recruitment workflows.</p>
        </div>

        <div className="feature-grid">
          <div className="feature-card" onClick={() => onGoToInfo("announcements")}>
            <div className="feature-icon"><Sparkles size={20} /></div>
            <h3>Live Announcements</h3>
            <p>Policy circulars, placement drives, and real-time campus notices.</p>
          </div>
          <div className="feature-card" onClick={() => onGoToInfo("companies")}>
            <div className="feature-icon"><ShieldCheck size={20} /></div>
            <h3>Recruiting Partners</h3>
            <p>Product leaders, FinTech unicorns, and enterprise engineering hubs.</p>
          </div>
          <div className="feature-card" onClick={() => onGoToInfo("drives")}>
            <div className="feature-icon"><CalendarCheck2 size={20} /></div>
            <h3>Drive Schedules</h3>
            <p>Upcoming campus timelines, online assessments, and slot windows.</p>
          </div>
          <div className="feature-card" onClick={() => onGoToInfo("partnerships")}>
            <div className="feature-icon"><Kanban size={20} /></div>
            <h3>Industry MoUs</h3>
            <p>Long-term academic-industry hiring alliances across tech stacks.</p>
          </div>
          <div className="feature-card" onClick={() => onGoToInfo("global")}>
            <div className="feature-icon"><BarChart3 size={20} /></div>
            <h3>Global Footprints</h3>
            <p>Alumni cohorts placed across global engineering centers.</p>
          </div>
          <div className="feature-card" onClick={() => onGoToLogin("HR")}>
            <div className="feature-icon"><FileSpreadsheet size={20} /></div>
            <h3>Recruiter Portal</h3>
            <p>Post jobs, manage Kanban shortlists, schedule slots, and issue offers.</p>
          </div>
        </div>
      </section>
    </div>
  );
}
