package com.example.docker_compose_rest_spring_boot.service;

import com.example.docker_compose_rest_spring_boot.dto.CreateCustomerRequest;
import com.example.docker_compose_rest_spring_boot.entity.Customer;
import com.example.docker_compose_rest_spring_boot.exception.ResourceNotFoundException;
import com.example.docker_compose_rest_spring_boot.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public Customer createCustomer(CreateCustomerRequest request) {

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

        Customer customer = new Customer();
        customer.setName(name);
        customer.setPhone(phone);
        customer.setEmail(email);

        return customerRepository.save(customer);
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