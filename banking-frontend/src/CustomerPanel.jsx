
import { useEffect, useState } from "react";
import {
  Wallet,
  RefreshCw,
  History,
  LayoutDashboard,
  ArrowDownToLine,
  ArrowUpFromLine,
  ArrowLeftRight,
  UserRound,
  ChevronRight,
  ShieldCheck,
  Users,
} from "lucide-react";

import { customerAPI, accountAPI, transactionAPI } from "./api";
import TransactionPanel from "./TransactionPanel";
import BeneficiaryPanel from "./BeneficiaryPanel";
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

const getGreeting = () => {
  const hour = new Date().getHours();
  if (hour < 12) return "Good morning";
  if (hour < 17) return "Good afternoon";
  return "Good evening";
};

function CustomerPanel() {
  const [customer, setCustomer] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [selectedAccountId, setSelectedAccountId] = useState("");
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");
  const [activeSection, setActiveSection] = useState("Dashboard");

  // Dashboard only fetches customer and account data.
  // Transaction history loads only when the customer selects an account.
  const loadData = async (showLoader = true) => {
    if (showLoader) setLoading(true);
    else setRefreshing(true);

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
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const totalBalance = accounts.reduce(
    (sum, account) => sum + Number(account.balance || 0),
    0
  );

  const activeAccounts = accounts.filter(
    account => account.status === "ACTIVE"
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
    { name: "Beneficiaries", icon: Users },
  ];

  const pageTitles = {
    Dashboard: "Customer Dashboard",
    Deposit: "Deposit Money",
    Transfer: "Transfer Money",
    Withdraw: "Withdraw Money",
    "Transaction History": "Transaction History",
    Beneficiaries: "Manage Beneficiaries",
  };

  const firstName = customer?.name?.trim()?.split(/\s+/)[0] || "Customer";
  const avatarLetter = firstName.charAt(0).toUpperCase();

  const openSection = (section) => {
    setActiveSection(section);
    setError("");
  };

  if (loading) {
    return (
      <div className="app-loading">
        <RefreshCw className="loading-icon" size={25} />
        <p>Loading your banking dashboard...</p>
      </div>
    );
  }

  return (
    <div className="app">
      <aside className="sidebar">
        <h2>Bank<span>Core</span></h2>
        <p className="menu-label">CUSTOMER PORTAL</p>

        <nav className="customer-navigation">
          {menuItems.map(({ name, icon: Icon }) => (
            <button
              key={name}
              type="button"
              className={`nav-item ${activeSection === name ? "active" : ""}`}
              onClick={() => openSection(name)}
            >
              <Icon size={18} />
              <span>{name}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="sidebar-user-avatar">{avatarLetter}</div>
          <div className="sidebar-user-info">
            <strong>{firstName}</strong>
            <span>Customer Account</span>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar customer-topbar">
          <div>
            <p className="topbar-eyebrow">BANKCORE / CUSTOMER PORTAL</p>
            <h2>{pageTitles[activeSection]}</h2>
            <p>
              {activeSection === "Dashboard"
                ? `${getGreeting()}, ${firstName}! Here's your account overview.`
                : `Welcome back, ${firstName}.`}
            </p>
          </div>

          <div className="customer-topbar-actions">
            <button
              type="button"
              className="secondary-button"
              onClick={() => loadData(false)}
              disabled={refreshing}
            >
              <RefreshCw size={16} />
              {refreshing ? "Refreshing..." : "Refresh"}
            </button>

            <div className="customer-avatar" title={customer?.name || "Customer"}>
              {avatarLetter}
            </div>
          </div>
        </header>

        {error && <div className="alert error">{error}</div>}

        {activeSection === "Dashboard" && (
          <>
            <section className="customer-hero">
              <div className="customer-hero-content">
                <span className="customer-hero-label">
                  <ShieldCheck size={15} /> YOUR BANKING OVERVIEW
                </span>
                <h2>Welcome back, {firstName}!</h2>
                <p>Manage your money, accounts and transactions in one place.</p>
              </div>
              <div className="customer-hero-avatar">{avatarLetter}</div>
            </section>

            <section className="stats-grid customer-stats">
              <div className="stat-card customer-balance-card">
                <div className="stat-icon blue"><Wallet /></div>
                <p>Total Available Balance</p>
                <h2>{money(totalBalance)}</h2>
                <span>Across all your accounts</span>
              </div>

              <div className="stat-card">
                <div className="stat-icon green"><Wallet /></div>
                <p>My Accounts</p>
                <h2>{accounts.length}</h2>
                <span>{activeAccounts.length} active accounts</span>
              </div>
            </section>

            <section className="content-card">
              <div className="section-heading">
                <div>
                  <h3>My Profile</h3>
                  <p>Your registered customer information</p>
                </div>
                <UserRound size={22} />
              </div>

              <div className="customer-profile-grid">
                <div className="customer-profile-avatar">{avatarLetter}</div>
                <div className="customer-profile-details">
                  <h3>{customer?.name || "Customer"}</h3>
                  <p>{customer?.email || "Email not available"}</p>
                  <p>Mobile: {customer?.phone || "Not available"}</p>
                  <p>Customer ID: {customer?.customerId || "Not available"}</p>
                </div>
              </div>
            </section>

            <section className="content-card">
              <div className="section-heading">
                <div>
                  <h3>My Accounts</h3>
                  <p>Your account numbers, balances and status</p>
                </div>
                <Wallet size={22} />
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
                        <td>
                          <span
                            className={`account-status ${
                              account.status === "ACTIVE"
                                ? "status-active"
                                : "status-inactive"
                            }`}
                          >
                            {account.status}
                          </span>
                        </td>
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

            <section className="content-card">
              <div className="section-heading">
                <div>
                  <h3>Transaction History</h3>
                  <p>View deposits, withdrawals and transfers by account</p>
                </div>
                <History size={22} />
              </div>

              <p>
                Open Transaction History from the sidebar to view your
                account-wise transaction records.
              </p>

              <button
                type="button"
                className="text-action-button"
                onClick={() => openSection("Transaction History")}
              >
                View transaction history <ChevronRight size={16} />
              </button>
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
            onSuccess={() => loadData(false)}
            showTabs={false}
          />
        )}

        {activeSection === "Beneficiaries" && <BeneficiaryPanel />}

        {activeSection === "Transaction History" && (
          <section className="content-card">
            <div className="section-heading">
              <div>
                <h3>My Transaction History</h3>
                <p>Choose one of your accounts to view its transactions</p>
              </div>
              <History size={22} />
            </div>

            <label className="history-account-label">Select Account</label>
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
