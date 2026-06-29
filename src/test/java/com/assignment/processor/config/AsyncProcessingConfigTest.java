package com.assignment.processor.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AsyncProcessingConfigTest {

    @Test
    void shouldCreateExecutorAndDefaultProperties() {
        AsyncProcessingConfig config = new AsyncProcessingConfig();
        TransactionProcessingProperties properties = new TransactionProcessingProperties();

        assertThat(config.transactionTaskExecutor()).isNotNull();
        assertThat(properties.getInput().getType()).isEqualTo(com.assignment.processor.enums.InputSourceType.JSON);
        assertThat(properties.getRetry().getMaxRetries()).isEqualTo(3);
        assertThat(properties.getScheduler().getFixedDelayMs()).isEqualTo(5000);
    }
}
