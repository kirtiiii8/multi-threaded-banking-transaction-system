package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.dto.CustomerLoginRequest;
import com.example.docker_compose_rest_spring_boot.dto.LoginRequest;
import com.example.docker_compose_rest_spring_boot.dto.LoginResponse;
import com.example.docker_compose_rest_spring_boot.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/admin")
    public LoginResponse adminLogin(@Valid @RequestBody LoginRequest request) {
        return authService.adminLogin(request);
    }

    @PostMapping("/customer")
    public LoginResponse customerLogin(
            @Valid @RequestBody CustomerLoginRequest request
    ) {
        return authService.customerLogin(request);
    }
}