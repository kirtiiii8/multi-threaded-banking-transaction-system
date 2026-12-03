package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.repository.AccountRepository;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import com.example.docker_compose_rest_spring_boot.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    @Value("${BANKING_ADMIN_ID}")
    private String adminId;

    @Value("${BANKING_ADMIN_PASSWORD}")
    private String adminPassword;

    public AuthService(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse adminLogin(LoginRequest request) {
        if (!adminId.equals(request.username())
                || !adminPassword.equals(request.password())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Invalid admin ID or password");
        }
        String token = jwtService.generateToken(adminId, "ADMIN", null);
        return new LoginResponse(token, "ADMIN", adminId, null);
    }

    private Account getAccount(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid account number"));
        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "This account is not active");
        }
        return account;
    }

    private void checkActivationCode(Customer customer, String code) {
        if (customer.getActivationCodeHash() == null
                || customer.getActivationCodeExpiresAt() == null
                || LocalDateTime.now().isAfter(customer.getActivationCodeExpiresAt())
                || !passwordEncoder.matches(code, customer.getActivationCodeHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or expired activation code");
        }
        if (customer.getPasswordHash() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Customer is already activated");
        }
    }

    @Transactional(readOnly = true)
    public boolean verifyActivation(ActivationRequest request) {
        Account account = getAccount(request.accountNumber());
        checkActivationCode(account.getCustomer(), request.activationCode());
        return true;
    }

    @Transactional
    public void activateCustomer(ActivateCustomerRequest request) {
        Account account = getAccount(request.accountNumber());
        Customer customer = account.getCustomer();
        checkActivationCode(customer, request.activationCode());

        if (request.password().length() < 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Password must be at least 8 characters");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Passwords do not match");
        }

        customer.setPasswordHash(passwordEncoder.encode(request.password()));
        customer.setActivationCodeHash(null);
        customer.setActivationCodeExpiresAt(null);
        customerRepository.save(customer);
    }

    @Transactional(readOnly = true)
    public LoginResponse passwordLogin(CustomerPasswordLoginRequest request) {
        Customer customer = getAccount(request.accountNumber()).getCustomer();

        if (customer.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), customer.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid account number or password");
        }

        return customerLoginResponse(customer, request.accountNumber());
    }

    public LoginResponse customerLogin(CustomerLoginRequest request) {
        Customer customer = getAccount(request.accountNumber()).getCustomer();

        if (customer.getPasswordHash() == null || customer.getPinHash() == null
                || !passwordEncoder.matches(request.pin(), customer.getPinHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Invalid account number or PIN");
        }
        return customerLoginResponse(customer, request.accountNumber());
    }

    private LoginResponse customerLoginResponse(Customer customer, String accountNumber) {
        String token = jwtService.generateToken(
                accountNumber, "CUSTOMER", customer.getCustomerId());
        return new LoginResponse(
                token, "CUSTOMER", accountNumber, customer.getCustomerId());
    }

    @Transactional
    public void setPin(Long customerId, SetPinRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        if (customer.getPasswordHash() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Activate your account first");
        }
        if (customer.getPinHash() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "PIN has already been configured");
        }
        if (!request.pin().matches("\\d{4,6}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "PIN must contain 4 to 6 digits");
        }
        if (!request.pin().equals(request.confirmPin())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "PINs do not match");
        }

        customer.setPinHash(passwordEncoder.encode(request.pin()));
        customerRepository.save(customer);
    }
}