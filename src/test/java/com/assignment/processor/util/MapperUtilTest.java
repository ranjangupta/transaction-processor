package com.assignment.processor.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.model.Summary;
import com.assignment.processor.support.TestDataFactory;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class MapperUtilTest {

    @Test
    void shouldCreateStateAndTransitions() {
        var state = MapperUtil.createState(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.TEN, 1L));

        MapperUtil.transition(state, TransactionStatus.PROCESSING, "processing");

        assertThat(state.getTransaction().getCurrency()).isEqualTo("INR");
        assertThat(state.getTransaction().getStatus()).isEqualTo(TransactionStatus.PROCESSING);
        assertThat(MapperUtil.toProcessingResult(state).getMessage()).contains("PROCESSING");
        assertThat(MapperUtil.storageKey(state.getTransaction())).isEqualTo("TXN-1::REQ-1");
    }

    @Test
    void shouldPreserveProvidedCurrencyAndEventTime() {
        var transaction = TestDataFactory.transaction(
                "TXN-2",
                "REQ-2",
                "ACC-1",
                com.assignment.processor.enums.TransactionType.CREDIT,
                BigDecimal.ONE,
                1L);
        transaction.setCurrency("USD");
        transaction.setEventTime(java.time.OffsetDateTime.now());

        var state = MapperUtil.createState(transaction);
        state.getLifecycle().clear();

        assertThat(state.getTransaction().getCurrency()).isEqualTo("USD");
        assertThat(MapperUtil.toProcessingResult(state).getMessage()).isEmpty();
    }

    @Test
    void shouldFormatSummary() {
        String output = MapperUtil.formatSummary(Summary.builder()
                .received(1)
                .processed(1)
                .duplicate(0)
                .failed(0)
                .retryPending(0)
                .pending(0)
                .totalAmountProcessed(BigDecimal.TEN)
                .build());

        assertThat(output).contains("Total Received : 1");
    }
}
