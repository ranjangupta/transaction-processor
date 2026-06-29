package com.assignment.processor.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class TransactionProcessingException extends RuntimeException {

    private final HttpStatus status;

    public TransactionProcessingException(String message) {
        this(HttpStatus.INTERNAL_SERVER_ERROR, message, null);
    }

    public TransactionProcessingException(String message, Throwable cause) {
        this(HttpStatus.INTERNAL_SERVER_ERROR, message, cause);
    }

    public TransactionProcessingException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public TransactionProcessingException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }
}
