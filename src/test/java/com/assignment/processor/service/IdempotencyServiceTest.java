package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.assignment.processor.support.TestDataFactory;
import org.junit.jupiter.api.Test;

class IdempotencyServiceTest {

    private final IdempotencyService idempotencyService = new IdempotencyService();

    @Test
    void shouldRegisterUniqueTransaction() {
        assertThat(idempotencyService.register(TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.RECEIVED)))
                .isEmpty();
        assertThat(idempotencyService.size()).isEqualTo(2);
    }

    @Test
    void shouldDetectExistingTransactionByTransactionId() {
        idempotencyService.register(TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.PROCESSED));

        assertThat(idempotencyService.register(TestDataFactory.state("TXN-1", "REQ-2", com.assignment.processor.enums.TransactionStatus.RECEIVED)))
                .isPresent();
    }

    @Test
    void shouldDetectExistingTransactionByRequestId() {
        idempotencyService.register(TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.PROCESSED));

        assertThat(idempotencyService.findExisting("TXN-2", "REQ-1")).isPresent();
    }
}
