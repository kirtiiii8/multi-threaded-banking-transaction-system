package com.example.docker_compose_rest_spring_boot.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Username or mobile number is required")
        String username,

        @NotBlank(message = "Password is required")
        String password
) {
}
