
package com.example.docker_compose_rest_spring_boot.exception;

public final class FailureDetails {

    private FailureDetails() {}

    public static String category(RuntimeException exception) {
        String message = exception.getMessage() == null
                ? "" : exception.getMessage().toLowerCase();

        if (exception instanceof InsufficientBalanceException)
            return "INSUFFICIENT_BALANCE";

        if (exception instanceof AccountNotFoundException)
            return "ACCOUNT_NOT_FOUND";

        if (exception instanceof DuplicateTransactionException)
            return "DUPLICATE_TRANSACTION";

        if (message.contains("not active"))
            return "ACCOUNT_INACTIVE";

        if (exception instanceof InvalidTransactionException)
            return "INVALID_AMOUNT_OR_REQUEST";

        if (message.contains("lock") || message.contains("deadlock")
                || message.contains("concurrent"))
            return "CONCURRENT_TRANSACTION";

        return "SYSTEM_ERROR";
    }

    public static String customerMessage(String category) {
        return switch (category) {
            case "INSUFFICIENT_BALANCE" ->
                    "Insufficient balance. Please check your available balance.";

            case "ACCOUNT_NOT_FOUND" ->
                    "The selected account could not be found. Please check the account number.";

            case "ACCOUNT_INACTIVE" ->
                    "This account is currently inactive. Please contact your bank.";

            case "DUPLICATE_TRANSACTION" ->
                    "This transaction request has already been processed.";

            case "INVALID_AMOUNT_OR_REQUEST" ->
                    "Please check your transaction details and try again.";

            case "CONCURRENT_TRANSACTION" ->
                    "Your transaction could not be completed right now. Please try again.";

            default ->
                    "We are unable to process your transaction right now. Please try again later.";
        };
    }

    // Converts old database exception names into safe customer messages.
    public static String customerMessageFromStored(
            String errorCategory, String originalReason) {

        String category = errorCategory == null
                ? "" : errorCategory.toLowerCase();

        String reason = originalReason == null
                ? "" : originalReason.toLowerCase();

        if (category.contains("insufficientbalance")
                || category.equals("insufficient_balance"))
            return customerMessage("INSUFFICIENT_BALANCE");

        if (category.contains("accountnotfound")
                || category.equals("account_not_found"))
            return customerMessage("ACCOUNT_NOT_FOUND");

        if (category.contains("duplicate")
                || reason.contains("duplicate transaction"))
            return customerMessage("DUPLICATE_TRANSACTION");

        if (category.contains("cannotacquirelock")
                || category.contains("pessimisticlock")
                || category.contains("lock")
                || reason.contains("lock wait")
                || reason.contains("deadlock"))
            return customerMessage("CONCURRENT_TRANSACTION");

        if (category.contains("invalidtransaction"))
            return customerMessage("INVALID_AMOUNT_OR_REQUEST");

        if (reason.contains("not active"))
            return customerMessage("ACCOUNT_INACTIVE");

        return customerMessage("SYSTEM_ERROR");
    }
}
