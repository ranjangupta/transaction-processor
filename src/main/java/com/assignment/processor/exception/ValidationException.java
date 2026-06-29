package com.assignment.processor.exception;

import org.springframework.http.HttpStatus;

public class ValidationException extends TransactionProcessingException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
