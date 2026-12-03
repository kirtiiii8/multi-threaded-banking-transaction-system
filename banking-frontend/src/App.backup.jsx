import { useEffect, useState } from "react";
import {
  LayoutDashboard, Users, Wallet, ArrowLeftRight,
  FileText, AlertTriangle, RefreshCw, Plus, Search,
  X, ArrowLeft, Building2
} from "lucide-react";
import { customerAPI, accountAPI, transactionAPI } from "./api";
import TransactionPanel from "./TransactionPanel";
import "./App.css";

const getList = (data) =>
  Array.isArray(data) ? data : Array.isArray(data?.value) ? data.value : [];

function App() {
  const [active, setActive] = useState("Dashboard");
  const [customers, setCustomers] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [failed, setFailed] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [showCustomerForm, setShowCustomerForm] = useState(false);
  const [showAccountForm, setShowAccountForm] = useState(false);
  const [notice, setNotice] = useState("");
  const [customerForm, setCustomerForm] = useState({ name: "", email: "", phone: "" });
  const [accountForm, setAccountForm] = useState({ customerId: "", initialBalance: "0" });

  const loadData = async () => {
    setLoading(true);
    setError("");
    try {
      const [c, a] = await Promise.all([
        customerAPI.getAll(),
        accountAPI.getAll()
      ]);
      setCustomers(getList(c.data));
      setAccounts(getList(a.data));
    } catch (e) {
      setError("Could not load data. Make sure the Spring Boot backend is running.");
    }

    try {
      const f = await transactionAPI.getFailed();
      setFailed(getList(f.data));
    } catch {
      setFailed([]);
    }
    setLoading(false);
  };

  useEffect(() => { loadData(); }, []);

  const notify = (message) => {
    setNotice(message);
    setTimeout(() => setNotice(""), 3500);
  };

  const createCustomer = async (e) => {
    e.preventDefault();
    try {
      await customerAPI.create(customerForm);
      setCustomerForm({ name: "", email: "", phone: "" });
      setShowCustomerForm(false);
      await loadData();
      notify("Customer created successfully.");
    } catch (err) {
      notify(err.response?.data?.message || "Could not create customer.");
    }
  };

  const createAccount = async (e) => {
    e.preventDefault();
    try {
      await accountAPI.create(Number(accountForm.customerId), Number(accountForm.initialBalance));
      setAccountForm({ customerId: "", initialBalance: "0" });
      setShowAccountForm(false);
      await loadData();
      notify("Account created successfully.");
    } catch (err) {
      notify(err.response?.data?.message || "Could not create account.");
    }
  };

  const filteredCustomers = customers.filter((c) =>
    [c.name, c.email, c.phone, c.customerId].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const filteredAccounts = accounts.filter((a) =>
    [a.accountNumber, a.accountId, a.status, a.customer?.name].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const filteredFailed = failed.filter((f) =>
    [f.transactionId, f.errorCategory, f.reason].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const navItems = [
    { name: "Dashboard", icon: LayoutDashboard },
    { name: "Customers", icon: Users },
    { name: "Accounts", icon: Wallet },
    { name: "Transactions", icon: ArrowLeftRight },
    { name: "Failed Transactions", icon: AlertTriangle },
    { name: "Reports", icon: FileText }
  ];

  const activeAccounts = accounts.filter((a) => a.status === "ACTIVE");
  const totalBalance = accounts.reduce((sum, a) => sum + Number(a.balance || 0), 0);

  const pageTitle = selectedCustomer && active === "Customers"
    ? "Customer Details"
    : active;

  return (
    <div className="app">
      <aside className="sidebar">
        <h2>Bank<span>Core</span></h2>
        <p className="menu-label">MAIN MENU</p>
        {navItems.map(({ name, icon: Icon }) => (
          <button
            key={name}
            className={`nav-item ${active === name ? "active" : ""}`}
            onClick={() => { setActive(name); setSelectedCustomer(null); setSearch(""); }}
          >
            <Icon size={19} /> <span>{name}</span>
          </button>
        ))}
        <div className="sidebar-bottom"><Building2 size={18} /> Banking Management System</div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div>
            <h2>{pageTitle}</h2>
            <p>Banking Management / {pageTitle}</p>
          </div>
          <div className="profile">
            <button className="icon-button" onClick={loadData} title="Refresh">
              <RefreshCw size={18} />
            </button>
            <span>Administrator</span>
          </div>
        </header>

        {notice && <div className="notice">{notice}</div>}
        {error && <div className="error-banner">{error}</div>}

        {loading ? (
          <div className="content-card empty-state">Loading banking data...</div>
        ) : (
          <>
            {active === "Dashboard" && (
              <>
                <section className="welcome">
                  <h1>Welcome to BankCore</h1>
                  <p>Monitor customers, accounts and banking operations from one place.</p>
                </section>
                <section className="stats">
                  <div className="stat-card"><div className="stat-icon purple"><Users /></div><p>Total Customers</p><h2>{customers.length}</h2><span>Registered customers</span></div>
                  <div className="stat-card"><div className="stat-icon blue"><Wallet /></div><p>Total Accounts</p><h2>{accounts.length}</h2><span>{activeAccounts.length} active accounts</span></div>
                  <div className="stat-card"><div className="stat-icon green"><Building2 /></div><p>Total Balance</p><h2>₹{totalBalance.toLocaleString("en-IN", { maximumFractionDigits: 2 })}</h2><span>Across all accounts</span></div>
                  <div className="stat-card"><div className="stat-icon orange"><AlertTriangle /></div><p>Failed Transactions</p><h2>{failed.length}</h2><span>Recorded failure entries</span></div>
                </section>
                <section className="content-card">
                  <div className="section-heading"><div><h3>Recent Customers</h3><p>Latest registered customers</p></div><button className="secondary-button" onClick={() => setActive("Customers")}>View all</button></div>
                  <DataTable headers={["Customer ID", "Name", "Email", "Phone"]} rows={customers.slice(-5).reverse().map(c => [c.customerId, c.name, c.email, c.phone])} />
                </section>
              </>
            )}

            {active === "Customers" && (
              <section className="content-card">
                {selectedCustomer ? (
                  <>
                    <button className="secondary-button" onClick={() => setSelectedCustomer(null)}><ArrowLeft size={16} /> Back to Customers</button>
                    <h3 className="detail-title">{selectedCustomer.name}</h3>
                    <p>Customer ID: {selectedCustomer.customerId}</p>
                    <p>Email: {selectedCustomer.email || "—"} | Phone: {selectedCustomer.phone || "—"}</p>
                    <h3 className="detail-title">Linked Accounts</h3>
                    <DataTable headers={["Account Number", "Account ID", "Balance", "Status"]} rows={accounts.filter(a => String(a.customer?.customerId) === String(selectedCustomer.customerId)).map(a => [a.accountNumber, a.accountId, `₹${a.balance}`, a.status])} />
                  </>
                ) : (
                  <>
                    <div className="section-heading">
                      <div><h3>Customer Directory</h3><p>Manage registered bank customers</p></div>
                      <button className="primary-button" onClick={() => setShowCustomerForm(!showCustomerForm)}><Plus size={17} /> Add Customer</button>
                    </div>
                    {showCustomerForm && <form className="form-grid" onSubmit={createCustomer}>
                      <input required placeholder="Customer name" value={customerForm.name} onChange={e => setCustomerForm({...customerForm, name:e.target.value})} />
                      <input type="email" placeholder="Email address" value={customerForm.email} onChange={e => setCustomerForm({...customerForm, email:e.target.value})} />
                      <input placeholder="Phone number" value={customerForm.phone} onChange={e => setCustomerForm({...customerForm, phone:e.target.value})} />
                      <button className="primary-button" type="submit">Save Customer</button>
                    </form>}
                    <SearchBar value={search} onChange={setSearch} />
                    <DataTable headers={["Customer ID", "Name", "Email", "Phone", "Details"]} rows={filteredCustomers.map(c => [c.customerId, c.name, c.email, c.phone, <button className="text-button" onClick={() => setSelectedCustomer(c)}>View details</button>])} />
                  </>
                )}
              </section>
            )}

            {active === "Accounts" && (
              <section className="content-card">
                <div className="section-heading"><div><h3>Account Directory</h3><p>View and create customer accounts</p></div><button className="primary-button" onClick={() => setShowAccountForm(!showAccountForm)}><Plus size={17} /> Add Account</button></div>
                {showAccountForm && <form className="form-grid" onSubmit={createAccount}>
                  <select required value={accountForm.customerId} onChange={e => setAccountForm({...accountForm, customerId:e.target.value})}>
                    <option value="">Select existing customer</option>
                    {customers.map(c => <option key={c.customerId} value={c.customerId}>{c.name} (ID: {c.customerId})</option>)}
                  </select>
                  <input required type="number" min="0" step="0.01" placeholder="Initial balance" value={accountForm.initialBalance} onChange={e => setAccountForm({...accountForm, initialBalance:e.target.value})} />
                  <button className="primary-button" type="submit">Create Account</button>
                </form>}
                <SearchBar value={search} onChange={setSearch} />
                <DataTable headers={["Account Number", "Account ID", "Customer", "Balance", "Status"]} rows={filteredAccounts.map(a => [a.accountNumber, a.accountId, a.customer?.name || a.customer?.customerId || "—", `₹${a.balance}`, a.status])} />
              </section>
            )}

            {active === "Transactions" && (
              <section className="content-card">
                <div className="section-heading"><div><h3>Banking Transactions</h3><p>Deposit, withdraw and transfer funds</p></div></div>
                <TransactionPanel accounts={accounts} onSuccess={loadData} />
              </section>
            )}

            {active === "Failed Transactions" && (
              <section className="content-card">
                <div className="section-heading"><div><h3>Failed Transactions</h3><p>Review unsuccessful transaction attempts</p></div></div>
                <SearchBar value={search} onChange={setSearch} />
                <DataTable headers={["Failure ID", "Transaction ID", "Error Category", "Reason", "Failed At"]} rows={filteredFailed.map(f => [f.failureId, f.transactionId, f.errorCategory, f.reason, f.failedAt ? new Date(f.failedAt).toLocaleString() : "—"])} />
                {failed.length === 0 && <p className="helper-text">No failed transaction records were returned by the backend.</p>}
              </section>
            )}

            {active === "Reports" && (
              <section className="stats">
                <div className="stat-card"><p>Total Customers</p><h2>{customers.length}</h2></div>
                <div className="stat-card"><p>Total Accounts</p><h2>{accounts.length}</h2></div>
                <div className="stat-card"><p>Active Accounts</p><h2>{activeAccounts.length}</h2></div>
                <div className="stat-card"><p>Failed Records</p><h2>{failed.length}</h2></div>
                <div className="content-card"><h3>Account Balance Summary</h3><h2>₹{totalBalance.toLocaleString("en-IN", { maximumFractionDigits: 2 })}</h2><p className="helper-text">Combined balance of accounts returned by the backend.</p></div>
              </section>
            )}
          </>
        )}
      </main>
    </div>
  );
}

function SearchBar({ value, onChange }) {
  return <div className="search-wrap"><Search size={17} /><input placeholder="Search records..." value={value} onChange={e => onChange(e.target.value)} />{value && <button onClick={() => onChange("")}><X size={16}/></button>}</div>;
}

function DataTable({ headers, rows }) {
  return <div className="table-wrap"><table><thead><tr>{headers.map((h, i) => <th key={i}>{h}</th>)}</tr></thead><tbody>
    {rows.length ? rows.map((row, i) => <tr key={i}>{row.map((cell, j) => <td key={j}>{cell ?? "—"}</td>)}</tr>) : <tr><td colSpan={headers.length} className="empty-cell">No records found.</td></tr>}
  </tbody></table></div>;
}

export default App;
