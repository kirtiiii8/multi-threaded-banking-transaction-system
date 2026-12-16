package com.example.docker_compose_rest_spring_boot.config;

import com.example.docker_compose_rest_spring_boot.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Login endpoints are public.
                .requestMatchers("/api/auth/customer/pin/setup").hasRole("CUSTOMER")
                .requestMatchers("/api/auth/**").permitAll()

                // Customer's own profile and accounts.
                .requestMatchers("/api/customers/me").hasRole("CUSTOMER")
                .requestMatchers("/api/accounts/me", "/api/accounts/me/**").hasRole("CUSTOMER")

                // Admin-only customer/account management.
                .requestMatchers("/api/customers/**").hasRole("ADMIN")
                .requestMatchers("/api/accounts/**").hasRole("ADMIN")

                // Admin-only reports and transaction monitoring.
                .requestMatchers("/api/transactions/failed").hasRole("ADMIN")
                .requestMatchers("/api/transactions/successful").hasRole("ADMIN")
                .requestMatchers("/api/reports/**").hasRole("ADMIN")

                // Only customers can perform money transactions.
                .requestMatchers(HttpMethod.POST,
                    "/api/transactions/deposit",
                    "/api/transactions/withdraw",
                    "/api/transactions/transfer"
                ).hasRole("CUSTOMER")

                // Only customers can manage their own beneficiaries.
                .requestMatchers("/api/beneficiaries/**").hasRole("CUSTOMER")

                // Other authenticated operations.
                .anyRequest().authenticated()
            )
            .addFilterBefore(
                jwtAuthenticationFilter,
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}



