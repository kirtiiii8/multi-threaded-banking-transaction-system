package com.example.docker_compose_rest_spring_boot.dto;

public record LoginResponse(
        String token,
        String role,
        String username,
        Long customerId
) {
}
