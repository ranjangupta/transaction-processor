package com.assignment.processor.service;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.exception.DuplicateTransactionException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DuplicateDetectionService {

    private final IdempotencyService idempotencyService;

    public void ensureUnique(TransactionState state) {
        idempotencyService.register(state).ifPresent(existing -> {
            throw new DuplicateTransactionException(
                    "Duplicate transaction detected for transactionId=%s, requestId=%s. Existing status=%s"
                            .formatted(
                                    existing.getTransaction().getTransactionId(),
                                    existing.getTransaction().getRequestId(),
                                    existing.getTransaction().getStatus()));
        });
    }
}
