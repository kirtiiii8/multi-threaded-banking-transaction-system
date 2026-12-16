package com.example.docker_compose_rest_spring_boot.repository;

import com.example.docker_compose_rest_spring_boot.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findAllByCustomerCustomerIdOrderByCreatedAtDesc(Long customerId);

    boolean existsByCustomerCustomerIdAndAccountAccountId(Long customerId, Long accountId);

    Optional<Beneficiary> findByBeneficiaryIdAndCustomerCustomerId(
        Long beneficiaryId, Long customerId
    );
}