package com.example.docker_compose_rest_spring_boot.exception;

public class InvalidTransactionException extends IllegalArgumentException {

    public InvalidTransactionException(String message) {
        super(message);
    }
}
