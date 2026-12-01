package com.example.docker_compose_rest_spring_boot.security;

public record AuthenticatedUser(
        String username,
        String role,
        Long customerId
) {
}
