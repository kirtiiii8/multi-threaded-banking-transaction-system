package com.example.docker_compose_rest_spring_boot.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @NotBlank(message = "Customer name is required")
        @Size(max = 100)
        String name,

        @Email(message = "Enter a valid email address")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Mobile number is required")
        @Size(max = 15)
        String phone,

        @NotBlank(message = "Temporary password is required")
        @Size(min = 8, max = 72, message = "Password must contain at least 8 characters")
        String temporaryPassword
) {
}
