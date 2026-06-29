package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.assignment.processor.exception.ValidationException;
import com.assignment.processor.support.TestDataFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ValidationServiceTest {

    private final ValidationService validationService = new ValidationService();

    @Test
    void shouldValidateIdentifiers() {
        assertDoesNotThrow(() -> validationService.validateIdentifiers(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", null, null, 1L)));
    }

    @Test
    void shouldRejectBlankTransactionId() {
        assertThatThrownBy(() -> validationService.validateIdentifiers(
                        TestDataFactory.transaction("", "REQ-1", "ACC-1", null, null, 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("transactionId");
    }

    @Test
    void shouldRejectBlankRequestIdAndAccountId() {
        assertThatThrownBy(() -> validationService.validateIdentifiers(
                        TestDataFactory.transaction("TXN-1", "", "ACC-1", null, null, 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("requestId");

        assertThatThrownBy(() -> validationService.validateIdentifiers(
                        TestDataFactory.transaction("TXN-1", "REQ-1", "", null, null, 1L)))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("accountId");
    }

    @Test
    void shouldRejectInvalidProcessingFields() {
        assertThatThrownBy(() -> validationService.validateForProcessing(
                        TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", null, BigDecimal.ZERO, 0L)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void shouldAcceptValidTransaction() {
        assertDoesNotThrow(() -> validationService.validateForProcessing(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, new BigDecimal("25.00"), 1L)));
    }
}
