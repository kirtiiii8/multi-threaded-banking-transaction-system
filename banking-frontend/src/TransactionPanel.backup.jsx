import { useState } from "react";
import {
  ArrowDownToLine,
  ArrowUpFromLine,
  ArrowLeftRight,
  CheckCircle,
  AlertCircle,
} from "lucide-react";
import { transactionAPI } from "./api";

function TransactionPanel({ accounts = [], ownAccounts = accounts, onSuccess }) {
  const [type, setType] = useState("Deposit");
  const [accountNumber, setAccountNumber] = useState("");
  const [sourceAccountNumber, setSourceAccountNumber] = useState("");
  const [destinationAccountNumber, setDestinationAccountNumber] = useState("");
  const [amount, setAmount] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [result, setResult] = useState(null);

  const resetFeedback = () => {
    setMessage("");
    setResult(null);
    setSuccess(false);
  };

  const accountOptions = (ownAccounts || []).filter(
    account => account.status === "ACTIVE"
  );

  const handleSubmit = async (event) => {
    event.preventDefault();
    resetFeedback();

    if (!amount || !Number.isFinite(Number(amount)) || Number(amount) <= 0) {
      setMessage("Amount must be greater than zero.");
      return;
    }

    if (type === "Transfer") {
      if (!sourceAccountNumber || !destinationAccountNumber.trim()) {
        setMessage("Enter both source and destination account numbers.");
        return;
      }

      if (sourceAccountNumber === destinationAccountNumber.trim()) {
        setMessage("Source and destination accounts must be different.");
        return;
      }
    } else if (!accountNumber.trim()) {
      setMessage("Please enter an account number.");
      return;
    }

    const idempotencyKey = `${type.toUpperCase()}-${crypto.randomUUID()}`;

    const payload = type === "Transfer"
      ? {
          sourceAccountNumber,
          destinationAccountNumber: destinationAccountNumber.trim(),
          amount: Number(amount),
          idempotencyKey,
        }
      : {
          accountNumber: accountNumber.trim(),
          amount: Number(amount),
          idempotencyKey,
        };

    try {
      setLoading(true);

      let response;

      if (type === "Deposit") {
        response = await transactionAPI.deposit(payload);
      } else if (type === "Withdrawal") {
        response = await transactionAPI.withdraw(payload);
      } else {
        response = await transactionAPI.transfer(payload);
      }

      setSuccess(true);
      setMessage(`${type} completed successfully.`);
      setResult(response.data);
      setAmount("");
      setAccountNumber("");
      setSourceAccountNumber("");
      setDestinationAccountNumber("");

      if (onSuccess) {
        await onSuccess();
      }
    } catch (error) {
      setSuccess(false);

      const category = error.response?.data?.category;
      const backendMessage = error.response?.data?.message || "";

      const customerMessages = {
        INSUFFICIENT_BALANCE:
          "Insufficient balance. Please check your available balance.",
        ACCOUNT_NOT_FOUND:
          "The entered account number could not be found.",
        ACCOUNT_INACTIVE:
          "This account is inactive. Please contact your bank.",
        DUPLICATE_TRANSACTION:
          "This transaction has already been processed.",
        INVALID_AMOUNT_OR_REQUEST:
          "Please enter valid transaction details.",
        CONCURRENT_TRANSACTION:
          "Your transaction is temporarily delayed. Please try again.",
        DATABASE_ERROR:
          "We are unable to process your transaction right now. Please try again later.",
        SYSTEM_ERROR:
          "Something went wrong. Please try again later.",
      };

      const isTechnicalError =
        /exception|sql|hibernate|database|jdbc|lock|deadlock|constraint|stack trace/i.test(
          backendMessage
        );

      setMessage(
        customerMessages[category] ||
          (!isTechnicalError && backendMessage
            ? backendMessage
            : "Your transaction could not be completed. Please try again.")
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="content-card transaction-panel">
      <div className="section-heading">
        <div>
          <h3>Banking Operations</h3>
          <p>Deposit, withdraw or transfer funds securely</p>
        </div>
        <ArrowLeftRight size={22} />
      </div>

      <div className="transaction-tabs">
        <button
          type="button"
          className={type === "Deposit" ? "selected" : ""}
          onClick={() => {
            setType("Deposit");
            setAccountNumber("");
            resetFeedback();
          }}
        >
          <ArrowDownToLine size={17} /> Deposit
        </button>

        <button
          type="button"
          className={type === "Withdrawal" ? "selected" : ""}
          onClick={() => {
            setType("Withdrawal");
            setAccountNumber("");
            resetFeedback();
          }}
        >
          <ArrowUpFromLine size={17} /> Withdrawal
        </button>

        <button
          type="button"
          className={type === "Transfer" ? "selected" : ""}
          onClick={() => {
            setType("Transfer");
            setSourceAccountNumber("");
            setDestinationAccountNumber("");
            resetFeedback();
          }}
        >
          <ArrowLeftRight size={17} /> Transfer
        </button>
      </div>

      <form className="transaction-form" onSubmit={handleSubmit}>
        {type === "Transfer" ? (
          <>
            <label>Source Account (Your account)</label>
            <select
              required
              value={sourceAccountNumber}
              onChange={e => setSourceAccountNumber(e.target.value)}
            >
              <option value="">Select your source account</option>
              {accountOptions.map(account => (
                <option key={account.accountId} value={account.accountNumber}>
                  {account.accountNumber}
                </option>
              ))}
            </select>

            <label>Destination Account Number</label>
            <input
              type="text"
              required
              value={destinationAccountNumber}
              onChange={e => setDestinationAccountNumber(e.target.value)}
              placeholder="Enter recipient account number"
            />
          </>
        ) : type === "Deposit" ? (
          <>
            <label>Account Number to Deposit Into</label>
            <input
              type="text"
              required
              value={accountNumber}
              onChange={e => setAccountNumber(e.target.value)}
              placeholder="Enter any active account number"
            />
          </>
        ) : (
          <>
            <label>Your Account</label>
            <select
              required
              value={accountNumber}
              onChange={e => setAccountNumber(e.target.value)}
            >
              <option value="">Select your account</option>
              {accountOptions.map(account => (
                <option key={account.accountId} value={account.accountNumber}>
                  {account.accountNumber}
                </option>
              ))}
            </select>
          </>
        )}

        <label>Amount (₹)</label>
        <input
          type="number"
          min="0.01"
          step="0.01"
          placeholder="Enter amount"
          value={amount}
          onChange={e => setAmount(e.target.value)}
          required
        />

        <button
          className="submit-transaction"
          type="submit"
          disabled={loading || (type !== "Deposit" && accountOptions.length === 0)}
        >
          {loading ? "Processing..." : `Confirm ${type}`}
        </button>
      </form>

      {type !== "Deposit" && accountOptions.length === 0 && (
        <p className="transaction-message error">
          <AlertCircle size={17} /> No active accounts available.
        </p>
      )}

      {message && (
        <div className={`transaction-message ${success ? "success" : "error"}`}>
          {success ? <CheckCircle size={18} /> : <AlertCircle size={18} />}
          <span>{message}</span>
        </div>
      )}

      {result && (
        <div className="transaction-result">
          <strong>Transaction Details</strong>
          <p>Transaction ID: {result.transactionId || result.id || "Not available"}</p>
          <p>Type: {result.transactionType || result.type || type}</p>
          <p>
            Amount: ₹{Number(result.amount ?? amount).toLocaleString("en-IN")}
          </p>
          <p>Status: {result.status || "SUCCESS"}</p>
        </div>
      )}
    </section>
  );
}

export default TransactionPanel;
