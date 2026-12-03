package com.example.docker_compose_rest_spring_boot.dto;

import java.time.LocalDateTime;

public record CreateCustomerResponse(
        Long customerId,
        String name,
        String phone,
        String accountNumber,
        String activationCode,
        LocalDateTime activationExpiresAt
) {}
