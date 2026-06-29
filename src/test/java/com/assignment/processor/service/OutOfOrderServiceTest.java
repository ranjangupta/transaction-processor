package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.assignment.processor.support.TestDataFactory;
import org.junit.jupiter.api.Test;

class OutOfOrderServiceTest {

    private final OutOfOrderService outOfOrderService = new OutOfOrderService();

    @Test
    void shouldEvaluateExpectedSequenceAsReady() {
        assertThat(outOfOrderService.evaluate(
                        TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, java.math.BigDecimal.ONE, 1L)))
                .isEqualTo(OutOfOrderService.SequenceDecision.READY);
    }

    @Test
    void shouldKeepFutureSequencePendingAndReleaseWhenExpectedAdvances() {
        var futureState = com.assignment.processor.util.MapperUtil.createState(
                TestDataFactory.transaction("TXN-2", "REQ-2", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, java.math.BigDecimal.ONE, 2L));

        assertThat(outOfOrderService.evaluate(futureState.getTransaction()))
                .isEqualTo(OutOfOrderService.SequenceDecision.FUTURE);

        outOfOrderService.addPending(futureState);
        outOfOrderService.advanceSequence(TestDataFactory.transaction(
                "TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, java.math.BigDecimal.ONE, 1L));

        assertThat(outOfOrderService.pollReadyPending("ACC-1")).contains(futureState);
    }

    @Test
    void shouldMarkPastSequenceAsStale() {
        outOfOrderService.advanceSequence(TestDataFactory.transaction(
                "TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, java.math.BigDecimal.ONE, 1L));

        assertThat(outOfOrderService.evaluate(
                        TestDataFactory.transaction("TXN-0", "REQ-0", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, java.math.BigDecimal.ONE, 1L)))
                .isEqualTo(OutOfOrderService.SequenceDecision.STALE);
    }
}
