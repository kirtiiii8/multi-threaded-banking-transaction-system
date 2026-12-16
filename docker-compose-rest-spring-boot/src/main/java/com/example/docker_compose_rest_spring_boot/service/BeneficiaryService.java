package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.*;
import com.example.docker_compose_rest_spring_boot.entity.*;
import com.example.docker_compose_rest_spring_boot.repository.*;
import com.example.docker_compose_rest_spring_boot.exception.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;

    public BeneficiaryService(
        BeneficiaryRepository beneficiaryRepository,
        AccountRepository accountRepository,
        CustomerRepository customerRepository
    ) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.accountRepository = accountRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> getAll(Long customerId) {
        return beneficiaryRepository
            .findAllByCustomerCustomerIdOrderByCreatedAtDesc(customerId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public BeneficiaryResponse add(Long customerId, CreateBeneficiaryRequest request) {
        if (request == null || request.accountNumber() == null
                || request.accountNumber().isBlank()) {
            throw new IllegalArgumentException("Please enter an account number.");
        }

        Account account = accountRepository
            .findByAccountNumber(request.accountNumber().trim())
            .orElseThrow(() -> new AccountNotFoundException("Account not found."));

        if (account.getCustomer().getCustomerId().equals(customerId)) {
            throw new IllegalArgumentException("You cannot add your own account as a beneficiary.");
        }

        if (!"ACTIVE".equalsIgnoreCase(account.getStatus())) {
            throw new IllegalArgumentException("Only active accounts can be added as beneficiaries.");
        }

        if (beneficiaryRepository.existsByCustomerCustomerIdAndAccountAccountId(
                customerId, account.getAccountId())) {
            throw new DuplicateTransactionException("This beneficiary already exists.");
        }

        Customer customer = customerRepository.findById(customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setCustomer(customer);
        beneficiary.setAccount(account);
        beneficiary.setStatus("ACTIVE");

        return toResponse(beneficiaryRepository.save(beneficiary));
    }

    @Transactional
    public BeneficiaryResponse updateStatus(
        Long customerId, Long beneficiaryId, UpdateBeneficiaryStatusRequest request
    ) {
        if (request == null || request.status() == null) {
            throw new IllegalArgumentException("Please provide a beneficiary status.");
        }

        String status = request.status().trim().toUpperCase();
        if (!status.equals("ACTIVE") && !status.equals("INACTIVE")) {
            throw new IllegalArgumentException("Status must be ACTIVE or INACTIVE.");
        }

        Beneficiary beneficiary = beneficiaryRepository
            .findByBeneficiaryIdAndCustomerCustomerId(beneficiaryId, customerId)
            .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found."));

        beneficiary.setStatus(status);
        return toResponse(beneficiaryRepository.save(beneficiary));
    }

    private BeneficiaryResponse toResponse(Beneficiary beneficiary) {
        return new BeneficiaryResponse(
            beneficiary.getBeneficiaryId(),
            beneficiary.getAccount().getCustomer().getName(),
            beneficiary.getAccount().getAccountNumber(),
            beneficiary.getStatus(),
            beneficiary.getCreatedAt()
        );
    }
}