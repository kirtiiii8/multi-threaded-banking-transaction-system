package com.example.docker_compose_rest_spring_boot.dto;

import java.time.LocalDateTime;

public record BeneficiaryResponse(
    Long beneficiaryId,
    String name,
    String accountNumber,
    String status,
    LocalDateTime createdAt
) {}