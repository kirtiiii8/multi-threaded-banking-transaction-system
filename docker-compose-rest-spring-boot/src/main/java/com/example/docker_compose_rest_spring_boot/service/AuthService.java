package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.LoginRequest;
import com.example.docker_compose_rest_spring_boot.dto.LoginResponse;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${BANKING_ADMIN_ID}")
    private String adminId;

    @Value("${BANKING_ADMIN_PASSWORD}")
    private String adminPassword;

    public AuthService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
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

        String token = jwtService.generateToken(
                adminId,
                "ADMIN",
                null
        );

        return new LoginResponse(token, "ADMIN", adminId, null);
    }

    public LoginResponse customerLogin(LoginRequest request) {
        Customer customer = customerRepository.findByPhone(request.username())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid mobile number or password"
                ));

        String passwordHash = customer.getPasswordHash();

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account password has not been set yet. Please contact the bank administrator."
            );
        }

        if (!passwordEncoder.matches(request.password(), passwordHash)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid mobile number or password"
            );
        }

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
