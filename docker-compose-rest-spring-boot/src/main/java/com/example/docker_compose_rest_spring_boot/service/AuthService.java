package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.CustomerLoginRequest;
import com.example.docker_compose_rest_spring_boot.dto.LoginRequest;
import com.example.docker_compose_rest_spring_boot.dto.LoginResponse;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final CustomerRepository customerRepository;
    private final JwtService jwtService;

    @Value("${BANKING_ADMIN_ID}")
    private String adminId;

    @Value("${BANKING_ADMIN_PASSWORD}")
    private String adminPassword;

    public AuthService(
            CustomerRepository customerRepository,
            JwtService jwtService
    ) {
        this.customerRepository = customerRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse adminLogin(LoginRequest request) {
        if (!adminId.equals(request.username())
                || !adminPassword.equals(request.password())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid admin ID or password"
            );
        }

        String token = jwtService.generateToken(adminId, "ADMIN", null);

        return new LoginResponse(token, "ADMIN", adminId, null);
    }

    public LoginResponse customerLogin(CustomerLoginRequest request) {
        String phone = request.phone().trim();
        String name = request.name().trim();

        Customer customer = customerRepository
                .findByPhoneAndNameIgnoreCase(phone, name)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Customer name or mobile number does not match"
                ));

        String token = jwtService.generateToken(
                customer.getPhone(),
                "CUSTOMER",
                customer.getCustomerId()
        );

        return new LoginResponse(
                token,
                "CUSTOMER",
                customer.getPhone(),
                customer.getCustomerId()
        );
    }
}