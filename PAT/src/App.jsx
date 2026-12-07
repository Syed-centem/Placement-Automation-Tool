import { useState, useEffect } from "react";
import { BrowserRouter, Routes, Route, Navigate, useNavigate, useParams } from "react-router-dom";
import "./App.css";
import { ToastProvider } from "./context/ToastContext";
import { getStoredUser, saveStoredUser } from "./services/api";
import HomePage from "./pages/HomePage";
import InfoPage from "./pages/InfoPage";
import LoginPage from "./pages/LoginPage";
import SignupPage from "./pages/SignupPage";
import StudentDashboard from "./pages/StudentDashboard";
import CoordinatorDashboard from "./pages/CoordinatorDashboard";
import TpoDashboard from "./pages/TpoDashboard";
import AdminDashboard from "./pages/AdminDashboard";
import HrDashboard from "./pages/HrDashboard";

function normalizeUser(rawUser) {
  if (!rawUser) return null;
  const userId = rawUser.userId ?? rawUser.id ?? null;
  const name = rawUser.name ?? rawUser.fullName ?? "";
  return {
    ...rawUser,
    id: rawUser.id ?? userId,
    userId,
    name,
    fullName: rawUser.fullName ?? name,
  };
}

function Protected({ user, allowedRoles, children }) {
  if (!user) return <Navigate to="/login" replace />;
  if (allowedRoles && !allowedRoles.includes(user.role)) return <Navigate to="/" replace />;
  return children;
}

function HomePageWrapper({ dark, onToggleTheme }) {
  const navigate = useNavigate();
  return (
    <HomePage
      dark={dark}
      onToggleTheme={onToggleTheme}
      onGoToInfo={(key) => navigate(`/info/${key}`)}
      onGoToLogin={(role) => navigate(`/login?role=${role}`)}
      onGoToSignup={() => navigate("/signup")}
    />
  );
}

function InfoPageWrapper({ dark, onToggleTheme }) {
  const { key } = useParams();
  const navigate = useNavigate();
  return <InfoPage infoKey={key} dark={dark} onToggleTheme={onToggleTheme} onGoHome={() => navigate("/")} />;
}

function LoginPageWrapper({ onLoginSuccess, dark, onToggleTheme }) {
  const navigate = useNavigate();
  const params = new URLSearchParams(window.location.search);
  const rawRole = params.get("role") || "Student";
  let role = rawRole.charAt(0).toUpperCase() + rawRole.slice(1).toLowerCase();
  if (rawRole.toUpperCase() === "TPO") role = "TPO";
  if (rawRole.toUpperCase() === "HR") role = "HR";
  if (rawRole.toUpperCase() === "RECRUITER") role = "RECRUITER";

  return (
    <LoginPage
      role={role}
      dark={dark}
      onToggleTheme={onToggleTheme}
      onGoHome={() => navigate("/")}
      onGoSignup={() => navigate("/signup")}
      onLoginSuccess={(data) => {
        onLoginSuccess(data);
        if (data.role === "STUDENT") navigate("/student");
        else if (data.role === "COORDINATOR") navigate("/coordinator");
        else if (data.role === "TPO") navigate("/tpo");
        else if (data.role === "ADMIN") navigate("/admin");
        else if (data.role === "HR" || data.role === "RECRUITER") navigate("/hr");
        else navigate("/");
      }}
    />
  );
}

function SignupPageWrapper({ dark, onToggleTheme }) {
  const navigate = useNavigate();
  return (
    <SignupPage
      dark={dark}
      onToggleTheme={onToggleTheme}
      onGoHome={() => navigate("/")}
      onGoLogin={(registeredRole) => {
        if (registeredRole) navigate(`/login?role=${registeredRole}`);
        else navigate("/login");
      }}
    />
  );
}

export default function App() {
  const [user, setUser] = useState(() => normalizeUser(getStoredUser()));
  const [dark, setDark] = useState(() => {
    const saved = localStorage.getItem("pat_theme");
    return saved ? saved === "dark" : true;
  });

  useEffect(() => {
    document.documentElement.setAttribute("data-theme", dark ? "dark" : "light");
    localStorage.setItem("pat_theme", dark ? "dark" : "light");
  }, [dark]);

  function handleLoginSuccess(data) {
    const normalized = normalizeUser(data);
    setUser(normalized);
    saveStoredUser(normalized);
  }

  function handleLogout() {
    setUser(null);
    saveStoredUser(null);
  }

  const toggleTheme = () => setDark((d) => !d);

  return (
    <ToastProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<HomePageWrapper dark={dark} onToggleTheme={toggleTheme} />} />
          <Route path="/info/:key" element={<InfoPageWrapper dark={dark} onToggleTheme={toggleTheme} />} />
          <Route path="/login" element={<LoginPageWrapper onLoginSuccess={handleLoginSuccess} dark={dark} onToggleTheme={toggleTheme} />} />
          <Route path="/signup" element={<SignupPageWrapper dark={dark} onToggleTheme={toggleTheme} />} />
          <Route
            path="/student"
            element={
              <Protected user={user} allowedRoles={["STUDENT"]}>
                <StudentDashboard user={user} onLogout={handleLogout} dark={dark} onToggleTheme={toggleTheme} />
              </Protected>
            }
          />
          <Route
            path="/coordinator"
            element={
              <Protected user={user} allowedRoles={["COORDINATOR"]}>
                <CoordinatorDashboard user={user} onLogout={handleLogout} dark={dark} onToggleTheme={toggleTheme} />
              </Protected>
            }
          />
          <Route
            path="/tpo"
            element={
              <Protected user={user} allowedRoles={["TPO", "ADMIN"]}>
                <TpoDashboard user={user} onLogout={handleLogout} dark={dark} onToggleTheme={toggleTheme} />
              </Protected>
            }
          />
          <Route
            path="/admin"
            element={
              <Protected user={user} allowedRoles={["ADMIN"]}>
                <AdminDashboard user={user} onLogout={handleLogout} dark={dark} onToggleTheme={toggleTheme} />
              </Protected>
            }
          />
          <Route
            path="/hr"
            element={
              <Protected user={user} allowedRoles={["HR", "RECRUITER"]}>
                <HrDashboard user={user} onLogout={handleLogout} dark={dark} onToggleTheme={toggleTheme} />
              </Protected>
            }
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </ToastProvider>
  );
}
