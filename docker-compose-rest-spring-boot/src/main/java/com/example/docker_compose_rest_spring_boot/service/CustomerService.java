package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.CreateCustomerRequest;
import com.example.docker_compose_rest_spring_boot.dto.CreateCustomerResponse;
import com.example.docker_compose_rest_spring_boot.entity.Account;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.exception.ResourceNotFoundException;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private static final SecureRandom RANDOM = new SecureRandom();

    public CustomerService(
            CustomerRepository customerRepository,
            AccountService accountService,
            PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CreateCustomerResponse createCustomer(CreateCustomerRequest request) {

        String phone = request.phone().trim();
        String name = request.name().trim();
        String email = request.email() == null || request.email().isBlank()
                ? null
                : request.email().trim();

        if (customerRepository.findByPhone(phone).isPresent()) {
            throw new IllegalArgumentException("Mobile number already registered");
        }

        if (email != null && customerRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }

        String activationCode = String.format("%06d", RANDOM.nextInt(1_000_000));
        LocalDateTime expiry = LocalDateTime.now().plusHours(24);

        Customer customer = new Customer();
        customer.setName(name);
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setActivationCodeHash(passwordEncoder.encode(activationCode));
        customer.setActivationCodeExpiresAt(expiry);

        Customer savedCustomer = customerRepository.save(customer);

        // Automatically create the customer's first account.
        Account account = accountService.createAccount(
                savedCustomer.getCustomerId(),
                BigDecimal.ZERO
        );

        return new CreateCustomerResponse(
                savedCustomer.getCustomerId(),
                savedCustomer.getName(),
                savedCustomer.getPhone(),
                account.getAccountNumber(),
                activationCode,
                expiry
        );
    }

    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Customer not found: " + id));
    }
}
