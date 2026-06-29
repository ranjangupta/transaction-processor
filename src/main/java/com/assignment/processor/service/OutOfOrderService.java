package com.assignment.processor.service;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.model.Transaction;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class OutOfOrderService {

    private final ConcurrentHashMap<String, AtomicLong> expectedSequenceMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, ConcurrentSkipListMap<Long, TransactionState>> pendingTransactions =
            new ConcurrentHashMap<>();

    public SequenceDecision evaluate(Transaction transaction) {
        if (transaction.getSequenceNumber() == null || transaction.getSequenceNumber() <= 0) {
            return SequenceDecision.READY;
        }

        long expectedSequence = expectedSequenceMap
                .computeIfAbsent(transaction.getAccountId(), key -> new AtomicLong(1))
                .get();
        if (transaction.getSequenceNumber() == expectedSequence) {
            return SequenceDecision.READY;
        }
        if (transaction.getSequenceNumber() > expectedSequence) {
            return SequenceDecision.FUTURE;
        }
        return SequenceDecision.STALE;
    }

    public long expectedSequence(String accountId) {
        return expectedSequenceMap.computeIfAbsent(accountId, key -> new AtomicLong(1)).get();
    }

    public void addPending(TransactionState state) {
        pendingTransactions
                .computeIfAbsent(state.getTransaction().getAccountId(), key -> new ConcurrentSkipListMap<>())
                .put(state.getTransaction().getSequenceNumber(), state);
    }

    public void advanceSequence(Transaction transaction) {
        if (transaction.getSequenceNumber() == null || transaction.getSequenceNumber() <= 0) {
            return;
        }
        expectedSequenceMap
                .computeIfAbsent(transaction.getAccountId(), key -> new AtomicLong(1))
                .set(transaction.getSequenceNumber() + 1);
    }

    public Optional<TransactionState> pollReadyPending(String accountId) {
        ConcurrentSkipListMap<Long, TransactionState> accountPending = pendingTransactions.get(accountId);
        if (accountPending == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(accountPending.remove(expectedSequence(accountId)));
    }

    public enum SequenceDecision {
        READY,
        FUTURE,
        STALE
    }
}
