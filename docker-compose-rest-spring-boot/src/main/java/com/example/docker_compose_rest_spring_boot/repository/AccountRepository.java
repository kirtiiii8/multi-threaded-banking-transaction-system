package com.example.docker_compose_rest_spring_boot.repository;

import com.example.docker_compose_rest_spring_boot.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findAllByCustomerCustomerId(Long customerId);

    boolean existsByAccountIdAndCustomerCustomerId(
            Long accountId, Long customerId);

    boolean existsByAccountNumberAndCustomerCustomerId(
            String accountNumber, Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountId = :id")
    Optional<Account> findByIdWithLock(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber = :number")
    Optional<Account> findByAccountNumberWithLock(
            @Param("number") String accountNumber);
}