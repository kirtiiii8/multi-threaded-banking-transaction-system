import axios from "axios";

const api = axios.create({
  baseURL: "http://localhost:8080/api",
  headers: { "Content-Type": "application/json" },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("bankingToken");
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export const authAPI = {
  adminLogin: (data) => api.post("/auth/admin", data),
  customerLogin: (data) => api.post("/auth/customer/password", data),
  verifyActivation: (data) => api.post("/auth/activation/verify", data),
  activateCustomer: (data) => api.post("/auth/activate", data),
  passwordLogin: (data) => api.post("/auth/customer/password", data),
};

export const customerAPI = {
  getAll: () => api.get("/customers"),
  getMe: () => api.get("/customers/me"),
  getById: (id) => api.get(`/customers/${id}`),
  create: (data) => api.post("/customers", data),
};

export const accountAPI = {
  getAll: () => api.get("/accounts"),
  getMe: () => api.get("/accounts/me"),
  getByNumber: (number) => api.get(`/accounts/${number}`),
  create: (customerId, initialBalance) =>
    api.post(`/accounts/${customerId}`, null, {
      params: { initialBalance },
    }),
    updateStatus: (accountId, status) =>
  api.patch(`/accounts/${accountId}/status`, { status }),
};

export const beneficiaryAPI = {
  getAll: () => api.get("/beneficiaries"),
  add: (accountNumber) => api.post("/beneficiaries", { accountNumber }),
  updateStatus: (id, status) =>
    api.patch(`/beneficiaries/${id}/status`, { status }),
};
export const transactionAPI = {
  deposit: (data) => api.post("/transactions/deposit", data),
  withdraw: (data) => api.post("/transactions/withdraw", data),
  transfer: (data) => api.post("/transactions/transfer", data),
  history: (id) => api.get(`/transactions/history/${id}`),
  getFailed: () => api.get("/transactions/failed"),
  getSuccessful: () => api.get("/transactions/successful"),
  getDashboardSummary: () => api.get("/transactions/dashboard-summary"),
};

export const reportsAPI = {
  topAccounts: () => api.get("/reports/top-accounts"),
  failedByReason: () => api.get("/reports/failed-by-reason"),
  dailyAmounts: () => api.get("/reports/daily-amounts"),
  accountsOver: (transactions) =>
    api.get("/reports/accounts-over", { params: { transactions } }),
  customerHistory: (customerId) =>
    api.get(`/reports/customer/${customerId}/history`),
};

export default api;
