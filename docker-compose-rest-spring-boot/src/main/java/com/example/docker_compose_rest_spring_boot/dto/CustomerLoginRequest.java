package com.example.docker_compose_rest_spring_boot.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerLoginRequest(
        @NotBlank(message = "Customer name is required")
        String name,

        @NotBlank(message = "Mobile number is required")
        String phone
) {
}
