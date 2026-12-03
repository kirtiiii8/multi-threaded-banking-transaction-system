package com.example.docker_compose_rest_spring_boot.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "customer")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "customer_id")
    private Long customerId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(unique = true, length = 150)
    private String email;

    @Column(unique = true, length = 15)
    private String phone;

    @JsonIgnore
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @JsonIgnore
    @Column(name = "activation_code_hash", length = 255)
    private String activationCodeHash;

    @JsonIgnore
    @Column(name = "activation_code_expires_at")
    private LocalDateTime activationCodeExpiresAt;

    @JsonIgnore
    @Column(name = "pin_hash", length = 255)
    private String pinHash;

    public Customer() {}

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @JsonIgnore
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    @JsonIgnore
    public String getActivationCodeHash() { return activationCodeHash; }
    public void setActivationCodeHash(String activationCodeHash) {
        this.activationCodeHash = activationCodeHash;
    }

    @JsonIgnore
    public LocalDateTime getActivationCodeExpiresAt() { return activationCodeExpiresAt; }
    public void setActivationCodeExpiresAt(LocalDateTime activationCodeExpiresAt) {
        this.activationCodeExpiresAt = activationCodeExpiresAt;
    }

    @JsonIgnore
    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }

    @JsonIgnore
    public boolean isActivated() {
        return passwordHash != null && !passwordHash.isBlank();
    }
}
