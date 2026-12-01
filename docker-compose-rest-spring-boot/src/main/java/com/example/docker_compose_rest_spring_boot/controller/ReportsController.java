package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.service.ReportsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping("/top-accounts")
    public List<Map<String, Object>> topAccounts() {
        return reportsService.getTopAccounts();
    }

    @GetMapping("/failed-by-reason")
    public List<Map<String, Object>> failedByReason() {
        return reportsService.getFailuresByReason();
    }

    @GetMapping("/daily-amounts")
    public List<Map<String, Object>> dailyAmounts() {
        return reportsService.getDailyAmounts();
    }

    @GetMapping("/accounts-over")
    public List<Map<String, Object>> accountsOver(
            @RequestParam(defaultValue = "0") long transactions) {

        if (transactions < 0) {
            throw new IllegalArgumentException(
                    "Transaction threshold cannot be negative");
        }

        return reportsService.getAccountsOverTransactionLimit(transactions);
    }

    @GetMapping("/customer/{customerId}/history")
    public List<Map<String, Object>> customerHistory(
            @PathVariable Long customerId) {

        return reportsService.getCustomerHistory(customerId);
    }
}
