package com.example.docker_compose_rest_spring_boot;

import com.example.docker_compose_rest_spring_boot.exception.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private void verifyResponse(
            ResponseEntity<Map<String, String>> response,
            HttpStatus expectedStatus) {

        assertEquals(expectedStatus, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(expectedStatus.getReasonPhrase(),
                response.getBody().get("status"));
        assertNotNull(response.getBody().get("category"));
        assertNotNull(response.getBody().get("message"));
    }

    @Test
    void shouldReturn400ForInsufficientBalance() {
        var response = handler.handleInsufficientBalance(
                new InsufficientBalanceException("Insufficient balance"));

        verifyResponse(response, HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturn404ForAccountNotFound() {
        var response = handler.handleAccountNotFound(
                new AccountNotFoundException("Account not found"));

        verifyResponse(response, HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturn404ForResourceNotFound() {
        var response = handler.handleNotFound(
                new ResourceNotFoundException("Resource not found"));

        verifyResponse(response, HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturn409ForDuplicateTransaction() {
        var response = handler.handleDuplicateTransaction(
                new DuplicateTransactionException("Duplicate transaction"));

        verifyResponse(response, HttpStatus.CONFLICT);
    }

    @Test
    void shouldReturn400ForInvalidTransaction() {
        var response = handler.handleInvalidTransaction(
                new InvalidTransactionException("Invalid transaction"));

        verifyResponse(response, HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturn400ForIllegalArgument() {
        var response = handler.handleIllegalArgument(
                new IllegalArgumentException("Invalid argument"));

        verifyResponse(response, HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturn500ForUnexpectedException() {
        var response = handler.handleGeneral(
                new RuntimeException("Unexpected error"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Internal Server Error", response.getBody().get("status"));
        assertEquals("SYSTEM_ERROR", response.getBody().get("category"));
        assertNotNull(response.getBody().get("message"));
    }
}
