import { useState } from "react";
import { Sun, Moon, ArrowLeft, ShieldCheck } from "lucide-react";
import { apiJson } from "../services/api";
import { useToast } from "../context/ToastContext";

const DEMO_ACCOUNTS = [
  { label: "Student Demo", email: "student@pat.edu", pass: "Student@123", role: "STUDENT" },
  { label: "TPO Admin Demo", email: "tpo@pat.edu", pass: "Tpo@123", role: "TPO" },
  { label: "HR / Recruiter Demo", email: "hr@pat.edu", pass: "Hr@123", role: "HR" },
  { label: "System Admin Demo", email: "admin@pat.edu", pass: "Admin@123", role: "ADMIN" },
];

export default function LoginPage({ role, onGoHome, onGoSignup, onLoginSuccess, dark, onToggleTheme }) {
  const toast = useToast();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const [showForgot, setShowForgot] = useState(false);
  const [forgotStep, setForgotStep] = useState(1);
  const [forgotEmail, setForgotEmail] = useState("");
  const [forgotOtp, setForgotOtp] = useState("");
  const [forgotPassword, setForgotPassword] = useState("");

  async function performLogin(loginEmail, loginPassword, expectedRole) {
    setError("");
    setLoading(true);
    try {
      const maint = await apiJson("/api/admin/maintenance").catch(() => ({ maintenanceMode: false }));
      if (maint.maintenanceMode && (expectedRole || role).toUpperCase() !== "ADMIN") {
        setError("System is under maintenance. Only System Admins can sign in right now.");
        return;
      }

      const data = await apiJson("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: loginEmail, password: loginPassword }),
      });

      toast.success(`Signed in as ${data.fullName} (${data.role})`);
      onLoginSuccess(data);
    } catch (err) {
      setError(err.message || "Invalid email or password.");
    } finally {
      setLoading(false);
    }
  }

  async function handleSendOtp() {
    setError("");
    try {
      await apiJson("/api/auth/forgot-password", {
        method: "POST",
        body: JSON.stringify({ email: forgotEmail }),
      });
      toast.success("OTP sent to your email (check server console if SMTP is unconfigured).");
      setForgotStep(2);
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleResetPassword() {
    setError("");
    try {
      await apiJson("/api/auth/reset-password", {
        method: "POST",
        body: JSON.stringify({ email: forgotEmail, otp: forgotOtp, newPassword: forgotPassword }),
      });
      toast.success("Password reset successful! You can now sign in.");
      setShowForgot(false);
      setForgotStep(1);
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="auth-split">
      <div className="auth-pane">
        <div className="toolbar-row" style={{ marginBottom: 28 }}>
          <button className="btn-secondary" onClick={onGoHome}>
            <ArrowLeft size={14} /> Home
          </button>
          <button className="icon-btn" onClick={onToggleTheme} title="Toggle Theme">
            {dark ? <Sun size={16} /> : <Moon size={16} />}
          </button>
        </div>

        <div style={{ marginBottom: 22 }}>
          <span className="pill pill-indigo">{role} Portal</span>
          <h1 style={{ fontSize: 28, fontWeight: 800, marginTop: 10, letterSpacing: "-0.02em" }}>
            {showForgot ? "Reset Password" : "Welcome back"}
          </h1>
          <p className="muted-text">
            {showForgot
              ? "Verify your email OTP to set a new password."
              : "Sign in to access your PAT Career OS workspace."}
          </p>
        </div>

        {showForgot ? (
          <div className="stack-md">
            {forgotStep === 1 ? (
              <>
                <div className="field-group">
                  <label>Registered Email</label>
                  <input className="input" type="email" value={forgotEmail} onChange={(e) => setForgotEmail(e.target.value)} placeholder="student@pat.edu" />
                </div>
                {error && <div className="pill pill-danger">{error}</div>}
                <button className="btn-primary" onClick={handleSendOtp}>Send Reset OTP</button>
              </>
            ) : (
              <>
                <div className="field-group">
                  <label>6-Digit OTP</label>
                  <input className="input" type="text" value={forgotOtp} onChange={(e) => setForgotOtp(e.target.value)} placeholder="123456" />
                </div>
                <div className="field-group">
                  <label>New Password</label>
                  <input className="input" type="password" value={forgotPassword} onChange={(e) => setForgotPassword(e.target.value)} placeholder="Minimum 6 characters" />
                </div>
                {error && <div className="pill pill-danger">{error}</div>}
                <button className="btn-primary" onClick={handleResetPassword}>Confirm Password Reset</button>
              </>
            )}
            <button className="text-btn" onClick={() => { setShowForgot(false); setError(""); }}>← Back to Sign In</button>
          </div>
        ) : (
          <form
            className="stack-md"
            onSubmit={(e) => {
              e.preventDefault();
              performLogin(email, password);
            }}
          >
            <div className="field-group">
              <label>Email Address</label>
              <input
                className="input"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@pat.edu"
              />
            </div>

            <div className="field-group">
              <div className="toolbar-row">
                <label>Password</label>
                <button type="button" className="text-btn" onClick={() => { setShowForgot(true); setError(""); }}>
                  Forgot password?
                </button>
              </div>
              <input
                className="input"
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
              />
            </div>

            {error && <div className="pill pill-danger" style={{ padding: "8px 12px", borderRadius: 8 }}>{error}</div>}

            <button className="btn-primary" type="submit" disabled={loading} style={{ width: "100%", padding: "11px 16px" }}>
              {loading ? "Signing in..." : `Sign In`}
            </button>

            <div style={{ textAlign: "center", fontSize: 13 }} className="muted-text">
              New to PAT Career OS? <a onClick={onGoSignup}>Create an account</a>
            </div>

            <div style={{ borderTop: "1px solid var(--border)", paddingTop: 16, marginTop: 6 }}>
              <div className="muted-text" style={{ fontSize: 12, fontWeight: 700, marginBottom: 6 }}>
                ⚡ Quick One-Click Demo Accounts
              </div>
              <div className="demo-grid">
                {DEMO_ACCOUNTS.map((d) => (
                  <button
                    key={d.email}
                    type="button"
                    className="demo-chip"
                    onClick={() => {
                      setEmail(d.email);
                      setPassword(d.pass);
                      performLogin(d.email, d.pass, d.role);
                    }}
                  >
                    <div>{d.label}</div>
                    <div style={{ fontSize: 11, opacity: 0.75 }}>{d.email}</div>
                  </button>
                ))}
              </div>
            </div>
          </form>
        )}
      </div>

      <div className="auth-visual">
        <div className="auth-visual-card">
          <div className="hero-badge" style={{ marginBottom: 14 }}>
            <ShieldCheck size={14} /> Stateless JWT + 3-Tier RBAC Security
          </div>
          <h2>Smart Campus Placements, Engineered for Speed.</h2>
          <p>
            Automated eligibility filtering, live round-by-round Kanban tracking, PDFBox ATS resume scoring,
            and conflict-free interview booking in one unified SaaS workspace.
          </p>
        </div>
      </div>
    </div>
  );
}
