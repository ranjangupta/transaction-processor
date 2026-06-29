package com.assignment.processor.support;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.enums.TransactionType;
import com.assignment.processor.model.Summary;
import com.assignment.processor.model.Transaction;
import com.assignment.processor.util.MapperUtil;
import java.math.BigDecimal;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static Transaction transaction(
            String transactionId,
            String requestId,
            String accountId,
            TransactionType transactionType,
            BigDecimal amount,
            long sequenceNumber) {
        return Transaction.builder()
                .transactionId(transactionId)
                .requestId(requestId)
                .accountId(accountId)
                .transactionType(transactionType)
                .amount(amount)
                .currency("INR")
                .sequenceNumber(sequenceNumber)
                .build();
    }

    public static TransactionState state(String transactionId, String requestId, TransactionStatus status) {
        Transaction transaction = transaction(
                transactionId,
                requestId,
                "ACC-1",
                TransactionType.CREDIT,
                BigDecimal.TEN,
                1L);
        TransactionState state = MapperUtil.createState(transaction);
        MapperUtil.transition(state, status, "status updated");
        return state;
    }

    public static Summary summary() {
        return Summary.builder()
                .received(5)
                .processed(2)
                .duplicate(1)
                .failed(1)
                .retryPending(0)
                .pending(1)
                .totalAmountProcessed(new BigDecimal("150.00"))
                .build();
    }
}
