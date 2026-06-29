package com.assignment.processor.exception;

import org.springframework.http.HttpStatus;

public class DuplicateTransactionException extends TransactionProcessingException {

    public DuplicateTransactionException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
