
import { useEffect, useMemo, useState } from "react";
import {
  ArrowDownToLine,
  ArrowUpFromLine,
  ArrowLeftRight,
  CheckCircle,
  AlertCircle,
  Wallet,
  ShieldCheck,
} from "lucide-react";
import { transactionAPI } from "./api";

const money = (value) =>
  `₹${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

function TransactionPanel({
  accounts = [],
  ownAccounts = accounts,
  onSuccess,
  initialType = "Deposit",
  showTabs = false,
}) {
  const [type, setType] = useState(initialType);
  const [accountNumber, setAccountNumber] = useState("");
  const [sourceAccountNumber, setSourceAccountNumber] = useState("");
  const [destinationAccountNumber, setDestinationAccountNumber] = useState("");
  const [amount, setAmount] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [result, setResult] = useState(null);

  useEffect(() => {
    setType(initialType);
    setAccountNumber("");
    setSourceAccountNumber("");
    setDestinationAccountNumber("");
    setAmount("");
    setMessage("");
    setResult(null);
    setSuccess(false);
  }, [initialType]);

  const resetFeedback = () => {
    setMessage("");
    setResult(null);
    setSuccess(false);
  };

  const accountOptions = useMemo(
    () => (ownAccounts || []).filter(
      account => account.status === "ACTIVE"
    ),
    [ownAccounts]
  );

  const findOwnAccount = (number) =>
    (accounts || []).find(
      account =>
        String(account.accountNumber).trim() === String(number).trim()
    );

  const selectedAccount = findOwnAccount(accountNumber);
  const sourceAccount = findOwnAccount(sourceAccountNumber);
  const destinationOwnAccount = findOwnAccount(destinationAccountNumber);

  const numericAmount = Number(amount);
  const validAmount =
    amount !== "" &&
    Number.isFinite(numericAmount) &&
    numericAmount > 0;

  const withdrawalInsufficient =
    type === "Withdrawal" &&
    selectedAccount &&
    validAmount &&
    numericAmount > Number(selectedAccount.balance || 0);

  const transferInsufficient =
    type === "Transfer" &&
    sourceAccount &&
    validAmount &&
    numericAmount > Number(sourceAccount.balance || 0);

  const estimatedDepositBalance =
    selectedAccount && validAmount
      ? Number(selectedAccount.balance || 0) + numericAmount
      : null;

  const estimatedWithdrawalBalance =
    selectedAccount && validAmount
      ? Number(selectedAccount.balance || 0) - numericAmount
      : null;

  const estimatedSourceBalance =
    sourceAccount && validAmount
      ? Number(sourceAccount.balance || 0) - numericAmount
      : null;

  const estimatedDestinationBalance =
    destinationOwnAccount && validAmount
      ? Number(destinationOwnAccount.balance || 0) + numericAmount
      : null;

  const handleSubmit = async (event) => {
    event.preventDefault();
    resetFeedback();

    if (!validAmount) {
      setMessage("Amount must be greater than zero.");
      return;
    }

    if (type === "Transfer") {
      if (!sourceAccountNumber || !destinationAccountNumber.trim()) {
        setMessage("Enter both source and destination account numbers.");
        return;
      }

      if (sourceAccountNumber.trim() === destinationAccountNumber.trim()) {
        setMessage("Source and destination accounts must be different.");
        return;
      }

      if (transferInsufficient) {
        setMessage("Insufficient balance in your source account.");
        return;
      }
    } else if (!accountNumber.trim()) {
      setMessage("Please enter an account number.");
      return;
    }

    if (type === "Withdrawal" && withdrawalInsufficient) {
      setMessage("Insufficient balance. Please enter a smaller amount.");
      return;
    }

    const idempotencyKey = `${type.toUpperCase()}-${crypto.randomUUID()}`;

    const payload = type === "Transfer"
      ? {
          sourceAccountNumber: sourceAccountNumber.trim(),
          destinationAccountNumber: destinationAccountNumber.trim(),
          amount: numericAmount,
          idempotencyKey,
        }
      : {
          accountNumber: accountNumber.trim(),
          amount: numericAmount,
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

      // Keep selected account(s) so refreshed balances remain visible.
      setAmount("");

      // Refresh account balances from backend.
      if (onSuccess) {
        await onSuccess();
      }
    } catch (error) {
      console.error("BANKING TRANSACTION ERROR:", {
        type,
        status: error.response?.status,
        response: error.response?.data,
        message: error.message,
      });

      setSuccess(false);

      const category = error.response?.data?.category;
      const backendMessage =
        error.response?.data?.message ||
        error.response?.data?.error ||
        "";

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

  const title = type === "Withdrawal"
    ? "Withdraw Money"
    : `${type} Money`;

  return (
    <section className="content-card transaction-panel">
      <div className="section-heading">
        <div>
          <h3>{title}</h3>
          <p>Complete your banking operation securely</p>
        </div>

        <div className="transaction-heading-icon">
          {type === "Deposit" && <ArrowDownToLine size={23} />}
          {type === "Withdrawal" && <ArrowUpFromLine size={23} />}
          {type === "Transfer" && <ArrowLeftRight size={23} />}
        </div>
      </div>

      {showTabs && (
        <div className="transaction-tabs">
          <button
            type="button"
            className={type === "Deposit" ? "selected" : ""}
            onClick={() => {
              setType("Deposit");
              setAccountNumber("");
              setAmount("");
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
              setAmount("");
              resetFeedback();
            }}
          >
            <ArrowUpFromLine size={17} /> Withdraw
          </button>

          <button
            type="button"
            className={type === "Transfer" ? "selected" : ""}
            onClick={() => {
              setType("Transfer");
              setSourceAccountNumber("");
              setDestinationAccountNumber("");
              setAmount("");
              resetFeedback();
            }}
          >
            <ArrowLeftRight size={17} /> Transfer
          </button>
        </div>
      )}

      <form className="transaction-form" onSubmit={handleSubmit}>
        {type === "Transfer" ? (
          <>
            <label>Source Account (Your account)</label>
            <select
              required
              value={sourceAccountNumber}
              onChange={e => {
                setSourceAccountNumber(e.target.value);
                resetFeedback();
              }}
            >
              <option value="">Select your source account</option>
              {accountOptions.map(account => (
                <option key={account.accountId} value={account.accountNumber}>
                  {account.accountNumber}
                </option>
              ))}
            </select>

            {sourceAccount && (
              <div className="balance-preview">
                <div className="balance-preview-top">
                  <Wallet size={19} />
                  <span>
                    {success
                      ? "Updated source account balance"
                      : "Your available source balance"}
                  </span>
                </div>

                <h3>{money(sourceAccount.balance)}</h3>

                {validAmount && (
                  <div className="balance-estimate">
                    <span>Estimated balance after transfer</span>
                    <strong>{money(estimatedSourceBalance)}</strong>
                  </div>
                )}
              </div>
            )}

            <label>Destination Account Number</label>
            <input
              type="text"
              required
              value={destinationAccountNumber}
              onChange={e => {
                setDestinationAccountNumber(e.target.value);
                resetFeedback();
              }}
              placeholder="Enter recipient account number"
            />

            {destinationOwnAccount && (
              <div className="balance-preview recipient-preview">
                <div className="balance-preview-top">
                  <Wallet size={19} />
                  <span>
                    {success
                      ? "Updated recipient account balance"
                      : "Your linked recipient account"}
                  </span>
                </div>
                <h3>{money(destinationOwnAccount.balance)}</h3>
                {validAmount && (
                  <div className="balance-estimate">
                    <span>Estimated balance after receiving</span>
                    <strong>{money(estimatedDestinationBalance)}</strong>
                  </div>
                )}
              </div>
            )}

            {destinationAccountNumber.trim() && !destinationOwnAccount && (
              <p className="field-hint">
                Recipient account balance is not displayed for privacy.
              </p>
            )}
          </>
        ) : (
          <>
            <label>
              {type === "Deposit"
                ? "Account Number to Deposit Into"
                : "Your Account"}
            </label>

            {type === "Withdrawal" ? (
              <select
                required
                value={accountNumber}
                onChange={e => {
                  setAccountNumber(e.target.value);
                  resetFeedback();
                }}
              >
                <option value="">Select your account</option>
                {accountOptions.map(account => (
                  <option key={account.accountId} value={account.accountNumber}>
                    {account.accountNumber}
                  </option>
                ))}
              </select>
            ) : (
              <input
                type="text"
                required
                value={accountNumber}
                onChange={e => {
                  setAccountNumber(e.target.value);
                  resetFeedback();
                }}
                placeholder="Enter active account number"
              />
            )}

            {selectedAccount && (
              <div className="balance-preview">
                <div className="balance-preview-top">
                  <Wallet size={19} />
                  <span>
                    {success
                      ? "Updated account balance"
                      : type === "Deposit"
                        ? "Current account balance"
                        : "Your available balance"}
                  </span>
                </div>

                <h3>{money(selectedAccount.balance)}</h3>

                {validAmount && (
                  <div className="balance-estimate">
                    <span>
                      {type === "Deposit"
                        ? "Estimated balance after deposit"
                        : "Estimated remaining balance"}
                    </span>
                    <strong>
                      {money(
                        type === "Deposit"
                          ? estimatedDepositBalance
                          : estimatedWithdrawalBalance
                      )}
                    </strong>
                  </div>
                )}
              </div>
            )}

            {type === "Deposit" && accountNumber.trim() && !selectedAccount && (
              <p className="field-hint">
                Balance preview is available for your linked accounts.
                The account number will still be validated by the bank.
              </p>
            )}
          </>
        )}

        <label>Amount (₹)</label>
        <input
          type="number"
          min="0.01"
          step="0.01"
          placeholder="Enter amount"
          value={amount}
          onChange={e => {
            setAmount(e.target.value);
            resetFeedback();
          }}
          required
        />

        {(withdrawalInsufficient || transferInsufficient) && (
          <div className="balance-warning">
            <AlertCircle size={17} />
            Amount exceeds your available balance.
          </div>
        )}

        <button
          className="submit-transaction"
          type="submit"
          disabled={
            loading ||
            (type !== "Deposit" && accountOptions.length === 0) ||
            withdrawalInsufficient ||
            transferInsufficient
          }
        >
          {loading ? "Processing..." : `Confirm ${type}`}
        </button>
      </form>

      {type !== "Deposit" && accountOptions.length === 0 && (
        <p className="transaction-message error">
          <AlertCircle size={17} /> No active accounts available.
        </p>
      )}

      <div className="secure-note">
        <ShieldCheck size={16} />
        Your transaction is processed securely.
      </div>

      {message && (
        <div className={`transaction-message ${success ? "success" : "error"}`}>
          {success ? <CheckCircle size={18} /> : <AlertCircle size={18} />}
          <span>{message}</span>
        </div>
      )}

      {result && (
        <div className="transaction-result">
          <strong>Transaction Details</strong>
          <p>
            Transaction ID: {result.transactionId || result.id || "Not available"}
          </p>
          <p>Type: {result.transactionType || result.type || type}</p>
          <p>Amount: {money(result.amount ?? numericAmount)}</p>
          <p>Status: {result.status || "SUCCESS"}</p>
        </div>
      )}
    </section>
  );
}

export default TransactionPanel;
