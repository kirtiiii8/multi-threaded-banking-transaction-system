package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.security.AuthenticatedUser;
import com.example.docker_compose_rest_spring_boot.service.BeneficiaryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @GetMapping
    public List<BeneficiaryResponse> getAll(
        @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return beneficiaryService.getAll(user.customerId());
    }

    @PostMapping
    public BeneficiaryResponse add(
        @AuthenticationPrincipal AuthenticatedUser user,
        @RequestBody CreateBeneficiaryRequest request
    ) {
        return beneficiaryService.add(user.customerId(), request);
    }

    @PatchMapping("/{id}/status")
    public BeneficiaryResponse updateStatus(
        @AuthenticationPrincipal AuthenticatedUser user,
        @PathVariable Long id,
        @RequestBody UpdateBeneficiaryStatusRequest request
    ) {
        return beneficiaryService.updateStatus(user.customerId(), id, request);
    }
}