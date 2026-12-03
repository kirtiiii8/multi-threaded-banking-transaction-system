package com.example.docker_compose_rest_spring_boot.dto;
import jakarta.validation.constraints.NotBlank;
public record ActivateCustomerRequest(
    @NotBlank String accountNumber,
    @NotBlank String activationCode,
    @NotBlank String password,
    @NotBlank String confirmPassword
) {}