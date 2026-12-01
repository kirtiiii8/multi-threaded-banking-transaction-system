
package com.example.docker_compose_rest_spring_boot.repository;

import com.example.docker_compose_rest_spring_boot.entity.CustomerOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CustomerOtpRepository
        extends JpaRepository<CustomerOtp, Long> {

    Optional<CustomerOtp>
    findTopByPhoneAndPurposeAndUsedFalseOrderByCreatedAtDesc(
            String phone, String purpose);
}
