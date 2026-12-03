import { useEffect, useState } from "react";
import {
  Wallet,
  RefreshCw,
  History,
  UserCircle,
  LayoutDashboard,
  ArrowDownToLine,
  ArrowUpFromLine,
  ArrowLeftRight,
} from "lucide-react";

import { customerAPI, accountAPI, transactionAPI } from "./api";
import TransactionPanel from "./TransactionPanel";
import "./App.css";

const getList = (data) =>
  Array.isArray(data) ? data :
  Array.isArray(data?.value) ? data.value :
  Array.isArray(data?.data) ? data.data : [];

const getObject = (data) => data?.value ?? data?.data ?? data;

const money = (value) =>
  `₹${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

const date = (value) =>
  value ? new Date(value).toLocaleString("en-IN") : "—";

function CustomerPanel() {
  const [customer, setCustomer] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [selectedAccountId, setSelectedAccountId] = useState("");
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [error, setError] = useState("");
  const [activeSection, setActiveSection] = useState("Dashboard");

  const loadData = async () => {
    setLoading(true);
    setError("");

    try {
      const [customerResponse, accountResponse] = await Promise.all([
        customerAPI.getMe(),
        accountAPI.getMe(),
      ]);

      setCustomer(getObject(customerResponse.data));
      setAccounts(getList(accountResponse.data));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load your information. Please login again."
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const totalBalance = accounts.reduce(
    (sum, account) => sum + Number(account.balance || 0),
    0
  );

  const loadHistory = async (accountId) => {
    setSelectedAccountId(accountId);
    setHistory([]);
    setError("");

    if (!accountId) return;

    setHistoryLoading(true);

    try {
      const response = await transactionAPI.history(accountId);
      setHistory(getList(response.data));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        "Unable to load transaction history."
      );
    } finally {
      setHistoryLoading(false);
    }
  };

  const menuItems = [
    { name: "Dashboard", icon: LayoutDashboard },
    { name: "Deposit", icon: ArrowDownToLine },
    { name: "Transfer", icon: ArrowLeftRight },
    { name: "Withdraw", icon: ArrowUpFromLine },
    { name: "Transaction History", icon: History },
  ];

  const pageTitles = {
    Dashboard: "Customer Dashboard",
    Deposit: "Deposit Money",
    Transfer: "Transfer Money",
    Withdraw: "Withdraw Money",
    "Transaction History": "Transaction History",
  };

  if (loading) {
    return <div className="app-loading">Loading customer panel...</div>;
  }

  return (
    <div className="app">
      <aside className="sidebar">
        <h2>Bank<span>Core</span></h2>
        <p className="menu-label">CUSTOMER PORTAL</p>

        {menuItems.map(({ name, icon: Icon }) => (
          <button
            key={name}
            type="button"
            className={`nav-item ${activeSection === name ? "active" : ""}`}
            onClick={() => {
              setActiveSection(name);
              setError("");
            }}
          >
            <Icon size={18} />
            {name}
          </button>
        ))}

        <div className="sidebar-footer">
          <button
            type="button"
            className="nav-item"
            onClick={loadData}
          >
            <RefreshCw size={18} /> Refresh Data
          </button>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div>
            <h2>{pageTitles[activeSection]}</h2>
            <p>
              {customer
                ? `Welcome, ${customer.name}`
                : "Welcome to your personal banking portal"}
            </p>
          </div>

          <button className="secondary-button" onClick={loadData}>
            <RefreshCw size={16} /> Refresh
          </button>
        </header>

        {error && <div className="alert error">{error}</div>}

        {activeSection === "Dashboard" && customer && (
          <>
            <section className="content-card">
              <div className="section-heading">
                <div>
                  <h3>My Profile</h3>
                  <p>Your registered customer information</p>
                </div>
                <UserCircle size={22} />
              </div>

              <div className="customer-welcome">
                <h3>Hello, {customer.name}</h3>
                <p>{customer.email || "Email not available"}</p>
                <p>Mobile: {customer.phone || "Not available"}</p>
                <p>Customer ID: {customer.customerId}</p>
              </div>
            </section>

            <section className="stats-grid">
              <div className="stat-card">
                <div className="stat-icon blue"><Wallet /></div>
                <p>My Total Balance</p>
                <h2>{money(totalBalance)}</h2>
                <span>Across your accounts</span>
              </div>

              <div className="stat-card">
                <div className="stat-icon green"><Wallet /></div>
                <p>My Accounts</p>
                <h2>{accounts.length}</h2>
                <span>
                  {accounts.filter(a => a.status === "ACTIVE").length} active accounts
                </span>
              </div>
            </section>

            <section className="content-card">
              <div className="section-heading">
                <div>
                  <h3>My Accounts</h3>
                  <p>Your account numbers, balances and status</p>
                </div>
              </div>

              <div className="table-wrapper">
                <table>
                  <thead>
                    <tr>
                      <th>Account Number</th>
                      <th>Available Balance</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {accounts.map(account => (
                      <tr key={account.accountId}>
                        <td>{account.accountNumber}</td>
                        <td>{money(account.balance)}</td>
                        <td>{account.status}</td>
                      </tr>
                    ))}

                    {accounts.length === 0 && (
                      <tr>
                        <td colSpan="3">No accounts found for your profile.</td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </section>
          </>
        )}

        {["Deposit", "Transfer", "Withdraw"].includes(activeSection) && (
          <TransactionPanel
            key={activeSection}
            initialType={
              activeSection === "Withdraw" ? "Withdrawal" : activeSection
            }
            accounts={accounts}
            ownAccounts={accounts}
            onSuccess={loadData}
            showTabs={false}
          />
        )}

        {activeSection === "Transaction History" && (
          <section className="content-card">
            <div className="section-heading">
              <div>
                <h3>My Transaction History</h3>
                <p>Choose one of your accounts to view its transactions</p>
              </div>
              <History size={22} />
            </div>

            <select
              value={selectedAccountId}
              onChange={e => loadHistory(e.target.value)}
            >
              <option value="">Select your account</option>
              {accounts.map(account => (
                <option key={account.accountId} value={account.accountId}>
                  {account.accountNumber}
                </option>
              ))}
            </select>

            {historyLoading && <p>Loading transaction history...</p>}

            {!historyLoading && selectedAccountId && (
              <div className="table-wrapper">
                <table>
                  <thead>
                    <tr>
                      <th>Transaction ID</th>
                      <th>Type</th>
                      <th>Amount</th>
                      <th>Status</th>
                      <th>Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    {history.map((item, index) => (
                      <tr key={item.transactionId || item.id || index}>
                        <td>{item.transactionId || item.id || "—"}</td>
                        <td>{item.transactionType || item.type || "—"}</td>
                        <td>{money(item.amount)}</td>
                        <td>{item.status || "—"}</td>
                        <td>
                          {date(
                            item.createdAt ||
                            item.transactionDate ||
                            item.timestamp
                          )}
                        </td>
                      </tr>
                    ))}

                    {history.length === 0 && (
                      <tr>
                        <td colSpan="5">
                          No transactions found for this account.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        )}
      </main>
    </div>
  );
}

export default CustomerPanel;
