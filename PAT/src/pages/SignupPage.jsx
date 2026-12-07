import { useState } from "react";
import { ArrowLeft, Sun, Moon, MailCheck } from "lucide-react";
import { apiJson } from "../services/api";
import { useToast } from "../context/ToastContext";

export default function SignupPage({ onGoHome, onGoLogin, dark, onToggleTheme }) {
  const toast = useToast();
  const [step, setStep] = useState(1);
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [role, setRole] = useState("STUDENT");
  const [otp, setOtp] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSignup(e) {
    e.preventDefault();
    setError("");
    if (!name.trim() || !email.trim() || password.length < 6) {
      setError("Please fill all required fields (password min 6 characters).");
      return;
    }
    setLoading(true);
    try {
      const data = await apiJson("/api/auth/signup", {
        method: "POST",
        body: JSON.stringify({ fullName: name, email, password, phoneNumber, role }),
      });
      toast.success(data.message || "OTP sent to your email!");
      setStep(2);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleVerifyOtp(e) {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      await apiJson("/api/auth/verify-otp", {
        method: "POST",
        body: JSON.stringify({ email, otp }),
      });
      toast.success("Email verified! You can now sign in.");
      onGoLogin(role);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleResend() {
    setError("");
    try {
      const res = await apiJson("/api/auth/resend-otp", {
        method: "POST",
        body: JSON.stringify({ email }),
      });
      toast.info(res.message || "New OTP sent");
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
          <button className="icon-btn" onClick={onToggleTheme}>
            {dark ? <Sun size={16} /> : <Moon size={16} />}
          </button>
        </div>

        {step === 2 ? (
          <form className="stack-md" onSubmit={handleVerifyOtp}>
            <div className="stat-icon" style={{ width: 48, height: 48 }}>
              <MailCheck size={24} />
            </div>
            <h1 style={{ fontSize: 26, fontWeight: 800 }}>Verify Your Email</h1>
            <p className="muted-text">
              Enter the 6-digit OTP sent to <strong>{email}</strong> (or check backend logs if SMTP is off).
            </p>
            <div className="field-group">
              <label>6-Digit OTP</label>
              <input
                className="input mono"
                style={{ fontSize: 22, letterSpacing: 6, textAlign: "center" }}
                maxLength={6}
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, ""))}
                placeholder="000000"
              />
            </div>
            {error && <div className="pill pill-danger">{error}</div>}
            <button className="btn-primary" type="submit" disabled={loading}>
              {loading ? "Verifying..." : "Verify & Activate Account"}
            </button>
            <div className="toolbar-row">
              <button type="button" className="text-btn" onClick={handleResend}>Resend OTP</button>
              <button type="button" className="text-btn" onClick={() => setStep(1)}>← Change Email</button>
            </div>
          </form>
        ) : (
          <form className="stack-md" onSubmit={handleSignup}>
            <div>
              <span className="pill pill-indigo">Create Account</span>
              <h1 style={{ fontSize: 26, fontWeight: 800, marginTop: 10 }}>Join PAT Career OS</h1>
              <p className="muted-text">Register as a Student, TPO, Recruiter, or Coordinator.</p>
            </div>

            <div className="field-group">
              <label>Full Name</label>
              <input className="input" value={name} onChange={(e) => setName(e.target.value)} placeholder="Aarav Sharma" required />
            </div>
            <div className="field-group">
              <label>Email Address</label>
              <input className="input" type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="name@college.edu" required />
            </div>
            <div className="field-group">
              <label>Phone Number</label>
              <input className="input" value={phoneNumber} onChange={(e) => setPhoneNumber(e.target.value)} placeholder="+91 98765 43210" />
            </div>
            <div className="field-group">
              <label>Password</label>
              <input className="input" type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Min 6 characters" required />
            </div>
            <div className="field-group">
              <label>Role</label>
              <select className="select-input" value={role} onChange={(e) => setRole(e.target.value)}>
                <option value="STUDENT">Student</option>
                <option value="HR">Recruiter / Company HR</option>
                <option value="TPO">TPO / Placement Admin</option>
                <option value="COORDINATOR">Placement Coordinator</option>
              </select>
            </div>

            {error && <div className="pill pill-danger">{error}</div>}

            <button className="btn-primary" type="submit" disabled={loading}>
              {loading ? "Creating Account..." : "Create Account & Send OTP"}
            </button>

            <div style={{ textAlign: "center", fontSize: 13 }} className="muted-text">
              Already registered? <a onClick={() => onGoLogin(role)}>Sign in</a>
            </div>
          </form>
        )}
      </div>

      <div className="auth-visual">
        <div className="auth-visual-card">
          <h2>One Unified Placement Platform</h2>
          <p>
            Students get AI ATS feedback, mock coding readiness tests, and one-click drive applications.
            TPOs and Recruiters get visual Kanban pipelines and instant NAAC/NBA analytics.
          </p>
        </div>
      </div>
    </div>
  );
}
