import { useState } from "react";
import {
  ShieldCheck, UserCircle, ArrowLeft, LogOut,
  Landmark, UserPlus, KeyRound, LockKeyhole
} from "lucide-react";
import AdminPanel from "./AdminPanel";
import CustomerPanel from "./CustomerPanel";
import { authAPI } from "./api";
import "./App.css";

function App() {
  const [portal, setPortal] = useState("");
  const [customerMode, setCustomerMode] = useState("");
  const [stage, setStage] = useState("choice");

  const [role, setRole] = useState(
    localStorage.getItem("bankingRole")?.toLowerCase() || ""
  );

  const [adminId, setAdminId] = useState("");
  const [adminPassword, setAdminPassword] = useState("");

  const [accountNumber, setAccountNumber] = useState("");
  const [activationCode, setActivationCode] = useState("");
  const [customerPassword, setCustomerPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(false);

  const clearMessages = () => {
    setError("");
    setSuccess("");
  };

  const logout = () => {
    localStorage.removeItem("bankingToken");
    localStorage.removeItem("bankingRole");
    localStorage.removeItem("bankingCustomerId");
    setRole("");
    setPortal("");
    setCustomerMode("");
    setStage("choice");
    clearMessages();
  };

  const saveLogin = (data) => {
    localStorage.setItem("bankingToken", data.token);
    localStorage.setItem("bankingRole", data.role);
    if (data.customerId != null) {
      localStorage.setItem("bankingCustomerId", String(data.customerId));
    }
    setRole(data.role.toLowerCase());
  };

  const handleAdminLogin = async (event) => {
    event.preventDefault();
    clearMessages();
    setLoading(true);
    try {
      const response = await authAPI.adminLogin({
        username: adminId.trim(),
        password: adminPassword,
      });
      saveLogin(response.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Admin login failed. Check your credentials."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleCustomerPasswordLogin = async (event) => {
    event.preventDefault();
    clearMessages();
    setLoading(true);
    try {
      const response = await authAPI.customerLogin({
        accountNumber: accountNumber.trim(),
        password: customerPassword,
      });
      saveLogin(response.data);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Login failed. Check your account number and password."
      );
    } finally {
      setLoading(false);
    }
  };
  const handleVerifyActivation = async (event) => {
    event.preventDefault();
    clearMessages();
    setLoading(true);
    try {
      await authAPI.verifyActivation({
        accountNumber: accountNumber.trim(),
        activationCode: activationCode.trim(),
      });
      setStage("password");
      setSuccess("Activation code verified. Create your password.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Invalid or expired activation code."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleActivate = async (event) => {
    event.preventDefault();
    clearMessages();

    if (customerPassword.length < 8) {
      setError("Password must contain at least 8 characters.");
      return;
    }
    if (customerPassword !== confirmPassword) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);
    try {
      await authAPI.activateCustomer({
        accountNumber: accountNumber.trim(),
        activationCode: activationCode.trim(),
        password: customerPassword,
        confirmPassword,
      });
      setStage("existing");
      setCustomerMode("existing");
      setCustomerPassword("");
      setConfirmPassword("");
      setSuccess("Account activated successfully! Login using your account number and password.");
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Account activation failed."
      );
    } finally {
      setLoading(false);
    }
  };

  const backToPortal = () => {
    clearMessages();
    setPortal("");
    setCustomerMode("");
    setStage("choice");
    setAccountNumber("");
    setActivationCode("");
    setCustomerPassword("");
    setConfirmPassword("");
  };

  if (role === "admin" || role === "customer") {
    return (
      <>
        <div style={topBar}>
          <div style={brandSmall}>
            <Landmark size={20} /> BankCore
          </div>
          <button onClick={logout} style={logoutButton}>
            <LogOut size={16} /> Logout
          </button>
        </div>
        {role === "admin" ? <AdminPanel /> : <CustomerPanel />}
      </>
    );
  }

  const pageCard = (content) => (
    <div className="role-screen">
      <div className={portal === "customer" ? "customer-auth-card" : ""} style={cardStyle}>
        {content}
      </div>
    </div>
  );

  const backButton = (handler = backToPortal) => (
    <button type="button" onClick={() => {
      clearMessages();
      handler();
    }} style={backStyle}>
      <ArrowLeft size={17} /> Back
    </button>
  );

  const messages = (
    <>
      {error && <p style={errorStyle}>{error}</p>}
      {success && <p style={successStyle}>{success}</p>}
    </>
  );

  const submitButton = (label) => (
    <button type="submit" disabled={loading} style={primaryButton}>
      {loading ? "Please wait..." : label}
    </button>
  );

  if (portal === "admin") {
    return pageCard(
      <>
        {backButton()}
        <div style={iconCircle}><ShieldCheck size={28} /></div>
        <h1 style={heading}>Admin Login</h1>
        <p style={subheading}>Sign in with your administrator credentials.</p>
        <form onSubmit={handleAdminLogin} style={formStyle}>
          <input
            value={adminId}
            onChange={(e) => setAdminId(e.target.value)}
            placeholder="Admin ID"
            required
            autoComplete="username"
            style={fieldStyle}
          />
          <input
            type="password"
            value={adminPassword}
            onChange={(e) => setAdminPassword(e.target.value)}
            placeholder="Password"
            required
            autoComplete="current-password"
            style={fieldStyle}
          />
          {messages}
          {submitButton("Login as Admin")}
        </form>
      </>
    );
  }

  if (portal === "customer" && !customerMode) {
    return pageCard(
      <>
        {backButton()}
        <div style={iconCircle}><UserCircle size={28} /></div>
        <h1 style={heading}>Customer Portal</h1>
        <p style={subheading}>Welcome to BankCore. Choose an option to continue.</p>
        <div style={{ display: "grid", gap: 14, marginTop: 24 }}>
          <button style={choiceButton} onClick={() => {
            clearMessages();
            setCustomerMode("new");
            setStage("activation");
          }}>
            <UserPlus size={22} />
            <span><b>New Customer</b><small>Activate your newly created bank account</small></span>
          </button>
          <button style={choiceButton} onClick={() => {
            clearMessages();
            setCustomerMode("existing");
            setStage("existing");
          }}>
            <KeyRound size={22} />
            <span><b>Existing Customer</b><small>Login using your account number and password</small></span>
          </button>
        </div>
      </>
    );
  }

  if (portal === "customer" && customerMode === "new" && stage === "activation") {
    return pageCard(
      <>
        {backButton(() => {
          setCustomerMode("");
          setStage("choice");
        })}
        <div style={iconCircle}><UserPlus size={28} /></div>
        <h1 style={heading}>Activate Account</h1>
        <p style={subheading}>Enter the account number and 6-digit activation code shared by your bank.</p>
        <form onSubmit={handleVerifyActivation} style={formStyle}>
          <input value={accountNumber} onChange={(e) => setAccountNumber(e.target.value)} placeholder="Account Number" required style={fieldStyle} />
          <input value={activationCode} onChange={(e) => setActivationCode(e.target.value)} placeholder="6-digit Activation Code" required maxLength={6} style={fieldStyle} />
          {messages}
          {submitButton("Verify Activation Code")}
        </form>
      </>
    );
  }

  if (portal === "customer" && customerMode === "new" && stage === "password") {
    return pageCard(
      <>
        {backButton(() => setStage("activation"))}
        <div style={iconCircle}><LockKeyhole size={28} /></div>
        <h1 style={heading}>Create Password</h1>
        <p style={subheading}>Create a password with at least 8 characters.</p>
        <form onSubmit={handleActivate} style={formStyle}>
          <input type="password" value={customerPassword} onChange={(e) => setCustomerPassword(e.target.value)} placeholder="Create Password" required minLength={8} style={fieldStyle} />
          <input type="password" value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} placeholder="Confirm Password" required minLength={8} style={fieldStyle} />
          {messages}
          {submitButton("Activate My Account")}
        </form>
      </>
    );
  }

  if (portal === "customer" && customerMode === "existing" && stage === "existing") {
    return pageCard(
      <>
        {backButton(() => {
          setCustomerMode("");
          setStage("choice");
        })}
        <div style={iconCircle}><KeyRound size={28} /></div>
        <h1 style={heading}>Existing Customer</h1>
        <p style={subheading}>Login using your account number and password.</p>
        <form onSubmit={handleCustomerPasswordLogin} style={formStyle}>
          <input
            value={accountNumber}
            onChange={(e) => setAccountNumber(e.target.value)}
            placeholder="Account Number"
            required
            style={fieldStyle}
          />
          <input
            type="password"
            value={customerPassword}
            onChange={(e) => setCustomerPassword(e.target.value)}
            placeholder="Password"
            required
            style={fieldStyle}
          />
          {messages}
          {submitButton("Login")}
        </form>
      </>
    );
  }
  return (
    <div className="role-screen">
      <div style={{ ...cardStyle, textAlign: "center", maxWidth: 760 }}>
        <div style={iconCircle}><Landmark size={30} /></div>
        <h1 style={{ ...heading, fontSize: 34 }}>Bank<span style={{ color: "#2563eb" }}>Core</span></h1>
        <p style={subheading}>Secure Banking. Smarter Transactions.</p>
        <h2 style={{ marginTop: 32, color: "#172554" }}>Select your portal</h2>
        <p style={subheading}>Choose how you want to access your account.</p>
        <div style={portalGrid}>
          <button style={portalCard} onClick={() => {
            clearMessages();
            setPortal("admin");
          }}>
            <ShieldCheck size={38} color="#1d4ed8" />
            <h3>Admin Portal</h3>
            <p>Manage customers, accounts, transactions and reports.</p>
            <b>Continue as Admin â†’</b>
          </button>
          <button style={portalCard} onClick={() => {
            clearMessages();
            setPortal("customer");
          }}>
            <UserCircle size={38} color="#1d4ed8" />
            <h3>Customer Portal</h3>
            <p>Access your account, balances and transaction history.</p>
            <b>Continue as Customer â†’</b>
          </button>
        </div>
      </div>
    </div>
  );
}

const cardStyle = {
  width: "min(440px, 92%)",
  margin: "40px auto",
  padding: 30,
  borderRadius: 18,
  background: "white",
  boxShadow: "0 15px 45px rgba(15, 23, 42, .12)",
  boxSizing: "border-box"
};

const heading = { margin: "8px 0", color: "#172554", fontSize: 27 };
const subheading = { color: "#64748b", lineHeight: 1.6, margin: "6px 0 22px" };
const formStyle = { display: "grid", gap: 14, marginTop: 20 };
const fieldStyle = {
  width: "100%", boxSizing: "border-box", padding: "13px 14px",
  border: "1px solid #cbd5e1", borderRadius: 9, fontSize: 15,
  outlineColor: "#2563eb"
};
const primaryButton = {
  padding: 14, border: 0, borderRadius: 9, background: "#1d4ed8",
  color: "white", fontWeight: 700, cursor: "pointer", fontSize: 15
};
const backStyle = {
  border: 0, background: "transparent", cursor: "pointer",
  display: "flex", alignItems: "center", gap: 6, color: "#475569",
  padding: 0, marginBottom: 22
};
const iconCircle = {
  width: 54, height: 54, borderRadius: 16, background: "#eff6ff",
  color: "#1d4ed8", display: "grid", placeItems: "center", marginBottom: 16
};
const errorStyle = { color: "#dc2626", background: "#fef2f2", padding: 10, borderRadius: 8, margin: 0 };
const successStyle = { color: "#15803d", background: "#f0fdf4", padding: 10, borderRadius: 8, margin: 0 };
const choiceButton = {
  display: "flex", alignItems: "center", gap: 16, padding: 18,
  border: "1px solid #dbeafe", borderRadius: 12, background: "#f8fbff",
  color: "#1e3a8a", textAlign: "left", cursor: "pointer"
};
const textButton = {
  border: 0, background: "transparent", color: "#1d4ed8",
  cursor: "pointer", marginTop: 18, padding: 4, fontWeight: 600
};
const portalGrid = {
  display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
  gap: 18, marginTop: 24
};
const portalCard = {
  padding: 24, border: "1px solid #dbeafe", borderRadius: 14,
  background: "#f8fbff", cursor: "pointer", textAlign: "left",
  color: "#1e293b"
};
const topBar = {
  display: "flex", justifyContent: "space-between", alignItems: "center",
  padding: "12px 24px", background: "#101b33", color: "white"
};
const brandSmall = { display: "flex", alignItems: "center", gap: 9, fontWeight: 700 };
const logoutButton = {
  display: "flex", alignItems: "center", gap: 8, padding: "9px 16px",
  borderRadius: 8, border: "1px solid #64748b", background: "transparent",
  color: "white", cursor: "pointer"
};

export default App;
