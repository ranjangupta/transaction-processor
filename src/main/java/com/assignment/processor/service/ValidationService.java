package com.assignment.processor.service;

import com.assignment.processor.exception.ValidationException;
import com.assignment.processor.model.Transaction;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ValidationService {

    public void validateIdentifiers(Transaction transaction) {
        if (!StringUtils.hasText(transaction.getTransactionId())) {
            throw new ValidationException("transactionId must not be blank");
        }
        if (!StringUtils.hasText(transaction.getRequestId())) {
            throw new ValidationException("requestId must not be blank");
        }
        if (!StringUtils.hasText(transaction.getAccountId())) {
            throw new ValidationException("accountId must not be blank");
        }
    }

    public void validateForProcessing(Transaction transaction) {
        validateIdentifiers(transaction);
        if (transaction.getTransactionType() == null) {
            throw new ValidationException("transactionType must be a valid enum value");
        }
        if (transaction.getAmount() == null || transaction.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("amount must be greater than zero");
        }
        if (transaction.getSequenceNumber() == null || transaction.getSequenceNumber() <= 0) {
            throw new ValidationException("sequenceNumber must be greater than zero");
        }
    }
}
