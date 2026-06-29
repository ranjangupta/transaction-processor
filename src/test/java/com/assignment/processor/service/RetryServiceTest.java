package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.exception.RetryableException;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.support.TestDataFactory;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class RetryServiceTest {

    private final TransactionProcessingProperties properties = new TransactionProcessingProperties();
    private final RetryService retryService = new RetryService(properties);

    @Test
    void shouldRetryAndSucceed() {
        AtomicInteger attempts = new AtomicInteger();
        var state = TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.PROCESSING);

        retryService.execute(state, () -> {
            if (attempts.getAndIncrement() == 0) {
                throw new RetryableException("temporary");
            }
        });

        assertThat(state.getTransaction().getRetryCount()).isEqualTo(1);
        assertThat(state.getLifecycle()).anyMatch(entry -> entry.contains("RETRY_PENDING"));
    }

    @Test
    void shouldFailAfterMaxRetries() {
        var state = TestDataFactory.state("TXN-1", "REQ-1", com.assignment.processor.enums.TransactionStatus.PROCESSING);

        assertThatThrownBy(() -> retryService.execute(state, () -> {
                    throw new RetryableException("always failing");
                }))
                .isInstanceOf(TransactionProcessingException.class)
                .hasMessageContaining("max retries");

        assertThat(state.getTransaction().getRetryCount()).isEqualTo(3);
    }
}
