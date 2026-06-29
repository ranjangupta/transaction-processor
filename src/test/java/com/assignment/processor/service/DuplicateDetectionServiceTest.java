package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assignment.processor.exception.DuplicateTransactionException;
import com.assignment.processor.support.TestDataFactory;
import org.junit.jupiter.api.Test;

class DuplicateDetectionServiceTest {

    private final IdempotencyService idempotencyService = new IdempotencyService();
    private final DuplicateDetectionService duplicateDetectionService = new DuplicateDetectionService(idempotencyService);

    @Test
    void shouldAllowUniqueTransaction() {
        assertThatCode(() -> duplicateDetectionService.ensureUnique(
                        TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.RECEIVED)))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldRejectDuplicateTransaction() {
        duplicateDetectionService.ensureUnique(
                TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.PROCESSED));

        assertThatThrownBy(() -> duplicateDetectionService.ensureUnique(
                        TestDataFactory.state("TXN-1", "REQ-2", com.assignment.processor.enums.TransactionStatus.RECEIVED)))
                .isInstanceOf(DuplicateTransactionException.class)
                .hasMessageContaining("Duplicate transaction detected");
    }
}
