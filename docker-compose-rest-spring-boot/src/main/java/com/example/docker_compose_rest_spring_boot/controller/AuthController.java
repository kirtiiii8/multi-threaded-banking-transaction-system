package com.example.docker_compose_rest_spring_boot.controller;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.security.AuthenticatedUser;
import com.example.docker_compose_rest_spring_boot.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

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

    @PostMapping("/activation/verify")
    public Map<String, Boolean> verifyActivation(
            @Valid @RequestBody ActivationRequest request) {
        return Map.of("verified", authService.verifyActivation(request));
    }

    @PostMapping("/activate")
    public Map<String, String> activate(
            @Valid @RequestBody ActivateCustomerRequest request) {
        authService.activateCustomer(request);
        return Map.of("message", "Account activated. You can now login using your account number and password.");
    }

    @PostMapping("/customer/password")
    public LoginResponse passwordLogin(
            @Valid @RequestBody CustomerPasswordLoginRequest request) {
        return authService.passwordLogin(request);
    }

    @PostMapping("/customer")
    public LoginResponse customerLogin(
            @Valid @RequestBody CustomerLoginRequest request) {
        return authService.customerLogin(request);
    }

    @PostMapping("/customer/pin/setup")
    public Map<String, String> setPin(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody SetPinRequest request) {
        authService.setPin(user.customerId(), request);
        return Map.of("message", "PIN configured successfully.");
    }
}