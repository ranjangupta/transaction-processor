package com.assignment.processor.util;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.model.ProcessingResult;
import com.assignment.processor.model.Summary;
import com.assignment.processor.model.Transaction;
import java.time.OffsetDateTime;

public final class MapperUtil {

    private MapperUtil() {
    }

    public static TransactionState createState(Transaction transaction) {
        if (transaction.getCurrency() == null || transaction.getCurrency().isBlank()) {
            transaction.setCurrency(Constants.DEFAULT_CURRENCY);
        }
        if (transaction.getEventTime() == null) {
            transaction.setEventTime(OffsetDateTime.now());
        }
        transaction.setStatus(TransactionStatus.RECEIVED);
        TransactionState state = TransactionState.builder()
                .storageKey(storageKey(transaction))
                .transaction(transaction)
                .updatedAt(OffsetDateTime.now())
                .build();
        state.addLifecycleEvent("RECEIVED:Transaction received");
        return state;
    }

    public static void transition(TransactionState state, TransactionStatus status, String message) {
        state.getTransaction().setStatus(status);
        state.addLifecycleEvent(status + ":" + message);
    }

    public static ProcessingResult toProcessingResult(TransactionState state) {
        return ProcessingResult.builder()
                .storageKey(state.getStorageKey())
                .transactionId(state.getTransaction().getTransactionId())
                .requestId(state.getTransaction().getRequestId())
                .status(state.getTransaction().getStatus())
                .message(state.getLifecycle().isEmpty() ? "" : state.getLifecycle().get(state.getLifecycle().size() - 1))
                .retryCount(state.getTransaction().getRetryCount())
                .build();
    }

    public static String formatSummary(Summary summary) {
        return Constants.SUMMARY_TEMPLATE.formatted(
                summary.getReceived(),
                summary.getProcessed(),
                summary.getDuplicate(),
                summary.getFailed(),
                summary.getRetryPending(),
                summary.getPending());
    }

    public static String storageKey(Transaction transaction) {
        return transaction.getTransactionId() + Constants.STORAGE_KEY_SEPARATOR + transaction.getRequestId();
    }
}
