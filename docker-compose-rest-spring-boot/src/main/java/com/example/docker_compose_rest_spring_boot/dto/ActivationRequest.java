package com.example.docker_compose_rest_spring_boot.dto;
import jakarta.validation.constraints.NotBlank;
public record ActivationRequest(
    @NotBlank String accountNumber,
    @NotBlank String activationCode
) {}