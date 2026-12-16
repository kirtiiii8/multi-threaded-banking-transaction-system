
import { useEffect, useState } from "react";
import {
  LayoutDashboard, Users, Wallet, ArrowLeftRight,
  FileText, AlertTriangle, RefreshCw, Plus, Search,
  X, ArrowLeft, Building2, BarChart3
} from "lucide-react";

import {
  customerAPI, accountAPI, transactionAPI, reportsAPI
} from "./api";

import "./App.css";

const getList = (data) =>
  Array.isArray(data)
    ? data
    : Array.isArray(data?.value)
      ? data.value
      : [];

const formatMoney = (value) =>
  `\u20B9${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;

const formatDate = (value) =>
  value ? new Date(value).toLocaleString("en-IN") : "\u2014";

function AdminPanel() {
  const [active, setActive] = useState("Dashboard");

  const [customers, setCustomers] = useState([]);
  const [accounts, setAccounts] = useState([]);
  const [failed, setFailed] = useState([]);
  const [successful, setSuccessful] = useState([]);
  const [successfulCount, setSuccessfulCount] = useState(0);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");

  const [selectedCustomer, setSelectedCustomer] = useState(null);
  const [createdCustomer, setCreatedCustomer] = useState(null);
  const [showCustomerForm, setShowCustomerForm] = useState(false);
  const [showAccountForm, setShowAccountForm] = useState(false);
  const [notice, setNotice] = useState("");

  const [customerForm, setCustomerForm] = useState({
    name: "",
    email: "",
    phone: ""
  });

  const [accountForm, setAccountForm] = useState({
    customerId: "",
    initialBalance: "0"
  });

  const [updatingAccountId, setUpdatingAccountId] = useState(null);

  const [failedLoaded, setFailedLoaded] = useState(false);
  const [failedLoading, setFailedLoading] = useState(false);

  const [reportData, setReportData] = useState({
    topAccounts: [],
    failedByReason: [],
    dailyAmounts: [],
    accountsOver: [],
    customerHistory: []
  });

  const [reportsLoading, setReportsLoading] = useState(false);
  const [reportsError, setReportsError] = useState("");
  const [loadedReports, setLoadedReports] = useState([]);
  const [openReport, setOpenReport] = useState(null);
  const [threshold, setThreshold] = useState("5");
  const [historyCustomerId, setHistoryCustomerId] = useState("");
  const [historyLoading, setHistoryLoading] = useState(false);

  const notify = (message) => {
    setNotice(message);
    window.setTimeout(() => setNotice(""), 3500);
  };
  const copyCustomerDetail = async (value, label) => {
    try {
      await navigator.clipboard.writeText(String(value ?? ""));
      notify(label + " copied.");
    } catch {
      notify("Copy is unavailable in this browser.");
    }
  };

  // Initial dashboard load: customers, accounts and only latest 10 transactions.
  const loadData = async () => {
    setLoading(true);
    setError("");

    try {
      const [
        customerResponse,
        accountResponse,
        summaryResponse
      ] = await Promise.all([
        customerAPI.getAll(),
        accountAPI.getAll(),
        transactionAPI.getDashboardSummary()
      ]);

      setCustomers(getList(customerResponse.data));
      setAccounts(getList(accountResponse.data));

      const summary = summaryResponse.data || {};

      setSuccessful(getList(summary.transactions));
      setSuccessfulCount(Number(summary.totalCount || 0));

    } catch (err) {
      console.error("Admin dashboard fetch failed:", err);

      setError(
        err.response?.data?.message ||
        "Could not load banking data. Make sure the backend is running."
      );
    } finally {
      setLoading(false);
    }
  };

  // Failed transactions load only when the section is opened.
  const loadFailedTransactions = async (forceRefresh = false) => {
    if (failedLoaded && !forceRefresh) return;

    setFailedLoading(true);

    try {
      const response = await transactionAPI.getFailed();

      setFailed(getList(response.data));
      setFailedLoaded(true);

    } catch (err) {
      console.error("Failed transactions fetch failed:", err);

      notify(
        err.response?.data?.message ||
        "Could not load failed transactions."
      );
    } finally {
      setFailedLoading(false);
    }
  };

  // Refresh the data relevant to the currently selected section.
  const handleRefresh = () => {
    if (active === "Failed Transactions") {
      loadFailedTransactions(true);
    } else {
      loadData();
    }
  };

  // Admin-only account status update.
  const updateAccountStatus = async (account) => {
    const newStatus =
      account.status?.toUpperCase() === "ACTIVE"
        ? "INACTIVE"
        : "ACTIVE";

    const confirmed = window.confirm(
      `Are you sure you want to mark ${account.accountNumber} as ${newStatus}?`
    );

    if (!confirmed) return;

    setUpdatingAccountId(account.accountId);

    try {
      await accountAPI.updateStatus(account.accountId, newStatus);

      setAccounts(previous =>
        previous.map(item =>
          item.accountId === account.accountId
            ? { ...item, status: newStatus }
            : item
        )
      );

      notify(
        `${account.accountNumber} status changed to ${newStatus}.`
      );

    } catch (err) {
      console.error("Account status update failed:", err);

      notify(
        err.response?.data?.message ||
        "Could not update account status."
      );
    } finally {
      setUpdatingAccountId(null);
    }
  };

  const toggleReport = (reportName) => {
    if (openReport === reportName) {
      setOpenReport(null);
      return;
    }

    setOpenReport(reportName);

    if (!loadedReports.includes(reportName)) {
      loadSingleReport(reportName);
    }
  };
  // Load an individual report only when requested.
  const loadSingleReport = async (reportName) => {
    if (reportName === "accountsOver") {
      if (threshold === "" || Number(threshold) < 0) {
        setReportsError("Enter a valid transaction threshold.");
        return;
      }
    }

    setReportsLoading(true);
    setReportsError("");

    try {
      let response;

      switch (reportName) {
        case "topAccounts":
          response = await reportsAPI.topAccounts();
          break;

        case "failedByReason":
          response = await reportsAPI.failedByReason();
          break;

        case "dailyAmounts":
          response = await reportsAPI.dailyAmounts();
          break;

        case "accountsOver":
          response = await reportsAPI.accountsOver(Number(threshold));
          break;

        default:
          return;
      }

      setReportData(previous => ({
        ...previous,
        [reportName]: getList(response.data)
      }));

      setLoadedReports(previous =>
        previous.includes(reportName)
          ? previous
          : [...previous, reportName]
      );

    } catch (err) {
      console.error(`${reportName} report failed:`, err);

      setReportsError(
        err.response?.data?.message ||
        `Could not load ${reportName} report.`
      );
    } finally {
      setReportsLoading(false);
    }
  };

  // Generate All without overlapping loading-state updates.
  const loadAllReports = async () => {
    if (threshold === "" || Number(threshold) < 0) {
      setReportsError("Enter a valid transaction threshold.");
      return;
    }

    setReportsLoading(true);
    setReportsError("");

    try {
      const [
        topAccountsResponse,
        failedReasonResponse,
        dailyAmountsResponse,
        accountsOverResponse
      ] = await Promise.all([
        reportsAPI.topAccounts(),
        reportsAPI.failedByReason(),
        reportsAPI.dailyAmounts(),
        reportsAPI.accountsOver(Number(threshold))
      ]);

      setReportData(previous => ({
        ...previous,
        topAccounts: getList(topAccountsResponse.data),
        failedByReason: getList(failedReasonResponse.data),
        dailyAmounts: getList(dailyAmountsResponse.data),
        accountsOver: getList(accountsOverResponse.data)
      }));

      setLoadedReports([
        "topAccounts",
        "failedByReason",
        "dailyAmounts",
        "accountsOver"
      ]);
      setOpenReport("topAccounts");

    } catch (err) {
      console.error("Generate all reports failed:", err);

      setReportsError(
        err.response?.data?.message ||
        "Could not generate all reports."
      );
    } finally {
      setReportsLoading(false);
    }
  };

  const loadCustomerHistory = async (customerId) => {
    setHistoryCustomerId(customerId);

    if (!customerId) {
      setReportData(previous => ({
        ...previous,
        customerHistory: []
      }));
      return;
    }

    setOpenReport("customerHistory");
    setHistoryLoading(true);
    setReportsError("");

    try {
      const response = await reportsAPI.customerHistory(customerId);

      setReportData(previous => ({
        ...previous,
        customerHistory: getList(response.data)
      }));

    } catch (err) {
      console.error("Customer history fetch failed:", err);

      setReportData(previous => ({
        ...previous,
        customerHistory: []
      }));

      setReportsError("Could not load customer transaction history.");

    } finally {
      setHistoryLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const createCustomer = async (e) => {
    e.preventDefault();

    try {
      const response = await customerAPI.create(customerForm);
      const result = response.data ?? response;

      setCreatedCustomer({
        name: result.name || customerForm.name,
        accountNumber: result.accountNumber,
        activationCode: result.activationCode,
        activationExpiresAt: result.activationExpiresAt
      });

      setCustomerForm({
        name: "",
        email: "",
        phone: ""
      });

      setShowCustomerForm(true);
      await loadData();
      notify("Customer and primary account created successfully.");

    } catch (err) {
      notify(
        err.response?.data?.message ||
        "Could not create customer."
      );
    }
  };

  const createAccount = async (e) => {
    e.preventDefault();

    try {
      await accountAPI.create(
        Number(accountForm.customerId),
        Number(accountForm.initialBalance)
      );

      setAccountForm({
        customerId: "",
        initialBalance: "0"
      });

      setShowAccountForm(false);

      await loadData();

      notify("Account created successfully.");

    } catch (err) {
      notify(
        err.response?.data?.message ||
        "Could not create account."
      );
    }
  };

  const filteredCustomers = customers.filter((c) =>
    [c.name, c.email, c.phone, c.customerId].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const filteredAccounts = accounts.filter((a) =>
    [
      a.accountNumber,
      a.accountId,
      a.status,
      a.customer?.name
    ].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const visibleFailed = failed.filter((f) =>
    String(f.reason ?? f.customerMessage ?? "").trim().length > 0
  );

  const filteredFailed = visibleFailed.filter((f) =>
    [
      f.transactionId,
      f.reason,
      f.customerMessage,
      f.errorCategory
    ].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const filteredSuccessful = successful.filter((t) =>
    [
      t.transactionId,
      t.transactionType,
      t.status,
      t.sourceAccount?.accountNumber,
      t.destinationAccount?.accountNumber
    ].some((v) =>
      String(v ?? "").toLowerCase().includes(search.toLowerCase())
    )
  );

  const navItems = [
    { name: "Dashboard", icon: LayoutDashboard },
    { name: "Customers", icon: Users },
    { name: "Accounts", icon: Wallet },
    { name: "Failed Transactions", icon: AlertTriangle },
    { name: "Reports", icon: FileText }
  ];

  const activeAccounts = accounts.filter(
    (a) => a.status?.toUpperCase() === "ACTIVE"
  );

  const inactiveAccounts = accounts.length - activeAccounts.length;

  const pageTitle =
    selectedCustomer && active === "Customers"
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
            onClick={() => {
              setActive(name);
              setSelectedCustomer(null);
              setSearch("");

              if (name === "Failed Transactions") {
                loadFailedTransactions();
              }
            }}
          >
            <Icon size={19} />
            <span>{name}</span>
          </button>
        ))}

        <div className="sidebar-bottom">
          <Building2 size={18} />
          Banking Management System
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div>
            <h2>{pageTitle}</h2>
            <p>Banking Management / {pageTitle}</p>
          </div>

          <div className="profile">
            <button
              className="icon-button"
              onClick={handleRefresh}
              title="Refresh"
            >
              <RefreshCw size={18} />
            </button>

            <span>Administrator</span>
          </div>
        </header>

        {notice && <div className="notice">{notice}</div>}
        {error && <div className="error-banner">{error}</div>}

        {loading ? (
          <div className="content-card empty-state">
            Loading banking data...
          </div>
        ) : (
          <>
            {/* DASHBOARD */}
            {active === "Dashboard" && (
              <>
                <section className="welcome">
                  <h1>Welcome to BankCore</h1>
                  <p>
                    Monitor customers, accounts and banking operations from one place.
                  </p>
                </section>

                <section className="stats">
                  <div className="stat-card">
                    <div className="stat-icon purple">
                      <Users />
                    </div>
                    <p>Total Customers</p>
                    <h2>{customers.length.toLocaleString("en-IN")}</h2>
                    <span>Registered customers</span>
                  </div>

                  <div className="stat-card">
                    <div className="stat-icon blue">
                      <Wallet />
                    </div>
                    <p>Total Accounts</p>
                    <h2>{accounts.length.toLocaleString("en-IN")}</h2>
                    <span>
                      {activeAccounts.length} active Â· {inactiveAccounts} inactive
                    </span>
                  </div>

                  <div className="stat-card">
                    <div className="stat-icon green">
                      <ArrowLeftRight />
                    </div>
                    <p>Successful Transactions</p>
                    <h2>{successfulCount.toLocaleString("en-IN")}</h2>
                    <span>Successfully completed transactions</span>
                  </div>

                  <div className="stat-card">
                    <div className="stat-icon orange">
                      <AlertTriangle />
                    </div>
                    <p>Failed Transactions</p>
                    <h2>
                      {failedLoaded
                        ? visibleFailed.length.toLocaleString("en-IN")
                        : "\u2014"}
                    </h2>
                    <span>
                      {failedLoaded
                        ? "Entries with recorded failure reasons"
                        : "Open Failed Transactions to load"}
                    </span>
                  </div>
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>Recent Customers</h3>
                      <p>Latest registered customers</p>
                    </div>

                    <button
                      className="secondary-button"
                      onClick={() => setActive("Customers")}
                    >
                      View all
                    </button>
                  </div>

                  <DataTable
                    headers={[
                      "Customer ID",
                      "Name",
                      "Email",
                      "Phone"
                    ]}
                    rows={customers.slice(-5).reverse().map(c => [
                      c.customerId,
                      c.name,
                      c.email,
                      c.phone
                    ])}
                  />
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>Recent Successful Transactions</h3>
                      <p>Latest 10 successful transactions</p>
                    </div>

                    <span className="helper-text">
                      Total: {successfulCount.toLocaleString("en-IN")}
                    </span>
                  </div>

                  <DataTable
                    headers={[
                      "Transaction ID",
                      "Type",
                      "Amount",
                      "Source Account",
                      "Destination Account",
                      "Date",
                      "Status"
                    ]}
                    rows={successful.slice(0, 10).map(t => [
                      t.transactionId,
                      t.transactionType,
                      formatMoney(t.amount),
                      t.sourceAccount?.accountNumber || "\u2014",
                      t.destinationAccount?.accountNumber || "\u2014",
                      formatDate(t.createdAt),
                      <StatusBadge status={t.status} />
                    ])}
                  />
                </section>
              </>
            )}

            {/* CUSTOMERS */}
            {active === "Customers" && (
              <section className="content-card">
                {selectedCustomer ? (
                  <>
                    <button
                      className="secondary-button"
                      onClick={() => setSelectedCustomer(null)}
                    >
                      <ArrowLeft size={16} />
                      Back to Customers
                    </button>

                    <h3 className="detail-title">
                      {selectedCustomer.name}
                    </h3>

                    <p>Customer ID: {selectedCustomer.customerId}</p>

                    <p>
                      Email: {selectedCustomer.email || "\u2014"} |
                      Phone: {selectedCustomer.phone || "\u2014"}
                    </p>

                    <h3 className="detail-title">Linked Accounts</h3>

                    <DataTable
                      headers={[
                        "Account Number",
                        "Account ID",
                        "Balance",
                        "Status"
                      ]}
                      rows={accounts
                        .filter(a =>
                          String(a.customer?.customerId) ===
                          String(selectedCustomer.customerId)
                        )
                        .map(a => [
                          a.accountNumber,
                          a.accountId,
                          formatMoney(a.balance),
                          <StatusBadge status={a.status} />
                        ])}
                    />
                  </>
                ) : (
                  <>
                    <div className="section-heading">
                      <div>
                        <h3>Customer Directory</h3>
                        <p>Manage registered bank customers</p>
                      </div>

                      <button
                        className="primary-button"
                        onClick={() =>
                          setShowCustomerForm(!showCustomerForm)
                        }
                      >
                        <Plus size={17} />
                        Add Customer
                      </button>
                    </div>

                    {showCustomerForm && (
                      <>
                        {createdCustomer && (
                          <div style={{
                            position: "relative",
                            margin: "18px 0",
                            padding: "22px",
                            border: "1px solid #86efac",
                            borderRadius: "12px",
                            background: "#f0fdf4"
                          }}>
                            <button
                              type="button"
                              title="Close activation details"
                              onClick={() => setCreatedCustomer(null)}
                              style={{
                                position: "absolute",
                                top: "10px",
                                right: "12px",
                                border: 0,
                                background: "transparent",
                                fontSize: "25px",
                                cursor: "pointer",
                                color: "#334155"
                              }}
                            >
                              Ã—
                            </button>

                            <h3 style={{ marginTop: 0, paddingRight: "30px", color: "#166534" }}>
                              Customer created successfully
                            </h3>
                            <p><strong>Customer:</strong> {createdCustomer.name}</p>

                            <div style={{ marginBottom: "12px" }}>
                              <strong>Account Number:</strong>
                              <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", alignItems: "center", marginTop: "5px" }}>
                                <code>{createdCustomer.accountNumber}</code>
                                <button type="button" className="text-button" onClick={() => copyCustomerDetail(createdCustomer.accountNumber, "Account number")}>
                                  Copy
                                </button>
                              </div>
                            </div>

                            <div style={{ marginBottom: "12px" }}>
                              <strong>Activation Code:</strong>
                              <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", alignItems: "center", marginTop: "5px" }}>
                                <code style={{ fontSize: "18px", letterSpacing: "2px" }}>{createdCustomer.activationCode}</code>
                                <button type="button" className="text-button" onClick={() => copyCustomerDetail(createdCustomer.activationCode, "Activation code")}>
                                  Copy
                                </button>
                              </div>
                            </div>

                            <p style={{ marginBottom: "6px" }}>
                              <strong>Valid until:</strong>{" "}
                              {createdCustomer.activationExpiresAt
                                ? new Date(createdCustomer.activationExpiresAt).toLocaleString("en-IN")
                                : "24 hours from creation"}
                            </p>
                            <p style={{ marginBottom: 0, color: "#166534" }}>
                              Activation code is valid for 24 hours. Share the account number and activation code with the customer.
                            </p>
                          </div>
                        )}

                      <form
                        className="form-grid"
                        onSubmit={createCustomer}
                      >
                        <input
                          required
                          placeholder="Customer name"
                          value={customerForm.name}
                          onChange={e => setCustomerForm({
                            ...customerForm,
                            name: e.target.value
                          })}
                        />

                        <input
                          type="email"
                          placeholder="Email address"
                          value={customerForm.email}
                          onChange={e => setCustomerForm({
                            ...customerForm,
                            email: e.target.value
                          })}
                        />

                        <input
                          placeholder="Phone number"
                          value={customerForm.phone}
                          onChange={e => setCustomerForm({
                            ...customerForm,
                            phone: e.target.value
                          })}
                        />

                        <button className="primary-button" type="submit">
                          Save Customer
                        </button>
                      </form>
                      </>
                    )}

                    <SearchBar value={search} onChange={setSearch} />

                    <DataTable
                      headers={[
                        "Customer ID",
                        "Name",
                        "Email",
                        "Phone",
                        "Details"
                      ]}
                      rows={filteredCustomers.map(c => [
                        c.customerId,
                        c.name,
                        c.email,
                        c.phone,
                        <button
                          className="text-button"
                          onClick={() => setSelectedCustomer(c)}
                        >
                          View details
                        </button>
                      ])}
                    />
                  </>
                )}
              </section>
            )}

            {/* ACCOUNTS */}
            {active === "Accounts" && (
              <section className="content-card">
                <div className="section-heading">
                  <div>
                    <h3>Account Directory</h3>
                    <p>View, create and manage customer accounts</p>
                  </div>

                  <button
                    className="primary-button"
                    onClick={() => setShowAccountForm(!showAccountForm)}
                  >
                    <Plus size={17} />
                    Add Account
                  </button>
                </div>

                {showAccountForm && (
                  <form className="form-grid" onSubmit={createAccount}>
                    <select
                      required
                      value={accountForm.customerId}
                      onChange={e => setAccountForm({
                        ...accountForm,
                        customerId: e.target.value
                      })}
                    >
                      <option value="">Select existing customer</option>

                      {customers.map(c => (
                        <option key={c.customerId} value={c.customerId}>
                          {c.name} (ID: {c.customerId})
                        </option>
                      ))}
                    </select>

                    <input
                      required
                      type="number"
                      min="0"
                      step="0.01"
                      placeholder="Initial balance"
                      value={accountForm.initialBalance}
                      onChange={e => setAccountForm({
                        ...accountForm,
                        initialBalance: e.target.value
                      })}
                    />

                    <button className="primary-button" type="submit">
                      Create Account
                    </button>
                  </form>
                )}

                <SearchBar value={search} onChange={setSearch} />

                <DataTable
                  headers={[
                    "Account Number",
                    "Account ID",
                    "Customer",
                    "Balance",
                    "Status",
                    "Action"
                  ]}
                  rows={filteredAccounts.map(a => [
                    a.accountNumber,
                    a.accountId,
                    a.customer?.name || a.customer?.customerId || "\u2014",
                    formatMoney(a.balance),
                    <StatusBadge status={a.status} />,
                    <button
                      className="secondary-button"
                      disabled={updatingAccountId === a.accountId}
                      onClick={() => updateAccountStatus(a)}
                    >
                      {updatingAccountId === a.accountId
                        ? "Updating..."
                        : a.status?.toUpperCase() === "ACTIVE"
                          ? "Deactivate"
                          : "Activate"}
                    </button>
                  ])}
                />
              </section>
            )}

            {/* FAILED TRANSACTIONS */}
            {active === "Failed Transactions" && (
              <section className="content-card">
                <div className="section-heading">
                  <div>
                    <h3>Failed Transactions</h3>
                    <p>Review unsuccessful transaction attempts</p>
                  </div>
                </div>

                {failedLoading && (
                  <p className="helper-text">
                    Loading failed transactions...
                  </p>
                )}

                {!failedLoading && (
                  <>
                    <SearchBar
                      value={search}
                      onChange={setSearch}
                    />

                    <DataTable
                      headers={[
                        "Failure ID",
                        "Transaction ID",
                        "Reason",
                        "Failed At"
                      ]}
                      rows={filteredFailed.map(f => [
                        f.failureId || "\u2014",
                        f.transactionId || "\u2014",
                        f.reason || f.customerMessage,
                        formatDate(f.failedAt)
                      ])}
                    />

                    {failedLoaded && visibleFailed.length === 0 && (
                      <p className="helper-text">
                        No complete failed transaction records were returned by the backend.
                      </p>
                    )}
                  </>
                )}
              </section>
            )}

            {/* REPORTS */}
            {active === "Reports" && (
              <div className="reports-page">
                <div className="section-heading">
                  <div>
                    <h3><BarChart3 size={20} /> Banking Reports</h3>
                    <p>
                      Generate individual reports only when required
                    </p>
                  </div>

                  <button
                    className="secondary-button"
                    onClick={loadAllReports}
                    disabled={reportsLoading}
                  >
                    <RefreshCw size={16} />
                    {reportsLoading ? "Loading..." : "Generate All"}
                  </button>
                </div>

                {reportsError && (
                  <div className="error-banner">{reportsError}</div>
                )}

                {reportsLoading && (
                  <p className="helper-text">
                    <span className="report-loading-spinner" /> Loading selected report...
                  </p>
                )}

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>1. Top 10 Accounts by Transaction Volume</h3>
                      <p>Accounts ranked by successful transactions</p>
                    </div>

                    <button
                      className="primary-button"
                      onClick={() => toggleReport("topAccounts")}
                      disabled={reportsLoading}
                    >
                      {openReport === "topAccounts" ? "Close" : "Generate"}
                    </button>
                  </div>

                  {loadedReports.includes("topAccounts") && openReport === "topAccounts" && (
                    <DataTable
                      headers={[
                        "Rank",
                        "Account Number",
                        "Customer",
                        "Transaction Count"
                      ]}
                      rows={reportData.topAccounts.map((r, i) => [
                        i + 1,
                        r.accountNumber,
                        r.customerName,
                        r.transactionCount
                      ])}
                    />
                  )}
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>2. Failed Transactions by Reason</h3>
                      <p>Failure count grouped by recorded reason</p>
                    </div>

                    <button
                      className="primary-button"
                      onClick={() => toggleReport("failedByReason")}
                      disabled={reportsLoading}
                    >
                      Generate
                    </button>
                  </div>

                  {loadedReports.includes("failedByReason") && openReport === "failedByReason" && (
                    <DataTable
                      headers={[
                        "Failure Category",
                        "Failure Reason",
                        "Failure Count"
                      ]}
                      rows={reportData.failedByReason
  .filter(r => {
    const category = String(r.errorCategory ?? "");
    const reason = String(r.reason ?? "");
    const technicalError = `${category} ${reason}`;

    return (
      reason.trim() &&
      !/CannotAcquireLockException|DuplicateTransactionException|Lock wait timeout exceeded|try restarting transaction/i.test(technicalError)
    );
  })
  .reduce((acc, r) => {
    const category = String(r.errorCategory ?? "");
    const isInsufficient =
      /^insufficientbalanceexception$/i.test(category.trim()) ||
      /^insufficient_balance$/i.test(category.trim());

    const displayCategory = isInsufficient
      ? "INSUFFICIENT_BALANCE"
      : (category || "Other");

    const displayReason = isInsufficient
      ? "Insufficient balance. Please check your available balance."
      : r.reason;

    const existing = acc.find(
      item =>
        item.errorCategory === displayCategory &&
        item.reason === displayReason
    );

    if (existing) {
      existing.failureCount += Number(r.failureCount) || 0;
    } else {
      acc.push({
        errorCategory: displayCategory,
        reason: displayReason,
        failureCount: Number(r.failureCount) || 0
      });
    }

    return acc;
  }, [])
  .map(r => [
    r.errorCategory,
    r.reason,
    r.failureCount
  ])}
                    />
                  )}
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>3. Daily Transaction Amount by Type</h3>
                      <p>Successful transaction totals grouped by date and type</p>
                    </div>

                    <button
                      className="primary-button"
                      onClick={() => toggleReport("dailyAmounts")}
                      disabled={reportsLoading}
                    >
                      Generate
                    </button>
                  </div>

                  {loadedReports.includes("dailyAmounts") && openReport === "dailyAmounts" && (
                    <DataTable
                      headers={[
                        "Date",
                        "Transaction Type",
                        "Transaction Count",
                        "Total Amount"
                      ]}
                      rows={reportData.dailyAmounts.map(r => [
                        r.transactionDate
                          ? new Date(r.transactionDate).toLocaleDateString("en-IN")
                          : "\u2014",
                        r.transactionType,
                        r.transactionCount,
                        formatMoney(r.totalAmount)
                      ])}
                    />
                  )}
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>4. Accounts with More Than N Transactions</h3>
                      <p>Choose a transaction threshold to filter accounts</p>
                    </div>
                  </div>

                  <div className="form-grid">
                    <input
                      type="number"
                      min="0"
                      value={threshold}
                      onChange={e => setThreshold(e.target.value)}
                      placeholder="Enter transaction threshold"
                    />

                    <button
                      className="primary-button"
                      onClick={() => toggleReport("accountsOver")}
                      disabled={
                        reportsLoading ||
                        threshold === "" ||
                        Number(threshold) < 0
                      }
                    >
                      Generate Report
                    </button>
                  </div>

                  {loadedReports.includes("accountsOver") && openReport === "accountsOver" && (
                    <DataTable
                      headers={[
                        "Account Number",
                        "Customer",
                        "Transaction Count"
                      ]}
                      rows={reportData.accountsOver.map(r => [
                        r.accountNumber,
                        r.customerName,
                        r.transactionCount
                      ])}
                    />
                  )}
                </section>

                <section className="content-card">
                  <div className="section-heading">
                    <div>
                      <h3>5. Complete Customer Transaction History</h3>
                      <p>View transactions associated with a customer's accounts</p>
                    </div>
                  </div>

                  <div className="form-grid">
                    <select
                      value={historyCustomerId}
                      onChange={e => loadCustomerHistory(e.target.value)}
                    >
                      <option value="">Select a customer</option>

                      {customers.map(c => (
                        <option key={c.customerId} value={c.customerId}>
                          {c.name} (ID: {c.customerId})
                        </option>
                      ))}
                    </select>
                  </div>

                  {historyLoading && (
                    <p className="helper-text">
                      <span className="report-loading-spinner" /> Loading customer history...
                    </p>
                  )}

                  {historyCustomerId && !historyLoading && openReport === "customerHistory" && (
                    <DataTable
                      headers={[
                        "Transaction ID",
                        "Type",
                        "Amount",
                        "Status",
                        "Source Account",
                        "Destination Account",
                        "Date"
                      ]}
                      rows={reportData.customerHistory.map(r => [
                        r.transactionId,
                        r.transactionType,
                        formatMoney(r.amount),
                        <StatusBadge status={r.status} />,
                        r.sourceAccount,
                        r.destinationAccount,
                        formatDate(r.createdAt)
                      ])}
                    />
                  )}
                </section>
              </div>
            )}
          </>
        )}
      </main>
    </div>
  );
}

function StatusBadge({ status }) {
  const normalized = String(status || "").toUpperCase();

  return (
    <span className={`status-badge ${normalized.toLowerCase()}`}>
      {normalized || "UNKNOWN"}
    </span>
  );
}

function SearchBar({ value, onChange }) {
  return (
    <div className="search-wrap">
      <Search size={17} />

      <input
        placeholder="Search records..."
        value={value}
        onChange={e => onChange(e.target.value)}
      />

      {value && (
        <button
          type="button"
          onClick={() => onChange("")}
        >
          <X size={16} />
        </button>
      )}
    </div>
  );
}

function DataTable({ headers, rows }) {
  const [page, setPage] = useState(1);
  const pageSize = 10;
  const totalPages = Math.max(1, Math.ceil(rows.length / pageSize));
  const visibleRows = rows.slice((page - 1) * pageSize, page * pageSize);

  useEffect(() => {
    setPage(1);
  }, [rows.length]);

  return (
    <>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {headers.map((h, i) => (
                <th key={i}>{h}</th>
              ))}
            </tr>
          </thead>

          <tbody>
            {visibleRows.length ? (
              visibleRows.map((row, i) => (
                <tr key={(page - 1) * pageSize + i}>
                  {row.map((cell, j) => (
                    <td key={j}>{cell ?? "\u2014"}</td>
                  ))}
                </tr>
              ))
            ) : (
              <tr>
                <td colSpan={headers.length} className="empty-cell">
                  No records found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {rows.length > pageSize && (
        <div className="report-pagination">
          <span>
            Showing {(page - 1) * pageSize + 1}–{Math.min(page * pageSize, rows.length)} of {rows.length}
          </span>
          <div>
            <button disabled={page === 1} onClick={() => setPage(p => p - 1)}>
              Previous
            </button>
            <span>Page {page} of {totalPages}</span>
            <button disabled={page === totalPages} onClick={() => setPage(p => p + 1)}>
              Next
            </button>
          </div>
        </div>
      )}
    </>
  );
}

export default AdminPanel;


