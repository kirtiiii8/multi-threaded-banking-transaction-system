import { useEffect, useState } from "react";
import { beneficiaryAPI } from "./api";

export default function BeneficiaryPanel() {
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [accountNumber, setAccountNumber] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  const loadBeneficiaries = async () => {
    try {
      setError("");
      const response = await beneficiaryAPI.getAll();
      setBeneficiaries(response.data);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load beneficiaries.");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadBeneficiaries();
  }, []);

  const handleAdd = async (e) => {
    e.preventDefault();
    setMessage("");
    setError("");

    if (!accountNumber.trim()) {
      setError("Please enter an account number.");
      return;
    }

    try {
      setSaving(true);
      await beneficiaryAPI.add(accountNumber.trim());
      setAccountNumber("");
      setMessage("Beneficiary added successfully.");
      await loadBeneficiaries();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to add beneficiary.");
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (beneficiary) => {
    setMessage("");
    setError("");

    const newStatus =
      beneficiary.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";

    try {
      await beneficiaryAPI.updateStatus(beneficiary.beneficiaryId, newStatus);
      setMessage("Beneficiary status updated.");
      await loadBeneficiaries();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to update status.");
    }
  };

  const styles = {
    card: {
      background: "#fff",
      border: "1px solid #e5e7eb",
      borderRadius: "12px",
      padding: "20px",
      marginBottom: "20px",
    },
    input: {
      padding: "11px 13px",
      border: "1px solid #d1d5db",
      borderRadius: "8px",
      width: "100%",
      maxWidth: "350px",
      boxSizing: "border-box",
    },
    button: {
      padding: "11px 18px",
      border: "none",
      borderRadius: "8px",
      background: "#1e3a8a",
      color: "#fff",
      cursor: "pointer",
    },
    table: { width: "100%", borderCollapse: "collapse" },
    cell: {
      padding: "13px 10px",
      textAlign: "left",
      borderBottom: "1px solid #e5e7eb",
    },
  };

  return (
    <div>
      <div style={styles.card}>
        <h2 style={{ marginTop: 0 }}>Add Beneficiary</h2>
        <p style={{ color: "#6b7280" }}>
          Enter the account number of an existing active account.
        </p>

        <form onSubmit={handleAdd} style={{ display: "flex", gap: "10px", flexWrap: "wrap" }}>
          <input
            style={styles.input}
            type="text"
            placeholder="Enter account number"
            value={accountNumber}
            onChange={(e) => setAccountNumber(e.target.value)}
          />
          <button style={styles.button} type="submit" disabled={saving}>
            {saving ? "Adding..." : "Add Beneficiary"}
          </button>
        </form>

        {message && <p style={{ color: "green" }}>{message}</p>}
        {error && <p style={{ color: "#dc2626" }}>{error}</p>}
      </div>

      <div style={styles.card}>
        <h2 style={{ marginTop: 0 }}>My Beneficiaries</h2>

        {loading ? (
          <p>Loading beneficiaries...</p>
        ) : beneficiaries.length === 0 ? (
          <p style={{ color: "#6b7280" }}>No beneficiaries added yet.</p>
        ) : (
          <div style={{ overflowX: "auto" }}>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.cell}>Name</th>
                  <th style={styles.cell}>Account Number</th>
                  <th style={styles.cell}>Status</th>
                  <th style={styles.cell}>Action</th>
                </tr>
              </thead>
              <tbody>
                {beneficiaries.map((beneficiary) => (
                  <tr key={beneficiary.beneficiaryId}>
                    <td style={styles.cell}>{beneficiary.name}</td>
                    <td style={styles.cell}>{beneficiary.accountNumber}</td>
                    <td style={styles.cell}>
                      <span style={{
                        color: beneficiary.status === "ACTIVE" ? "#15803d" : "#b91c1c",
                        fontWeight: 600
                      }}>
                        {beneficiary.status}
                      </span>
                    </td>
                    <td style={styles.cell}>
                      <button
                        type="button"
                        style={{
                          ...styles.button,
                          background: beneficiary.status === "ACTIVE" ? "#b91c1c" : "#15803d",
                        }}
                        onClick={() => handleStatusChange(beneficiary)}
                      >
                        {beneficiary.status === "ACTIVE" ? "Deactivate" : "Activate"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}