package com.assignment.processor.repository;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.model.Summary;
import com.assignment.processor.util.MapperUtil;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

@Repository
public class InMemoryTransactionRepository implements TransactionRepository {

    private final ConcurrentHashMap<String, TransactionState> transactionStore = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> transactionIdIndex = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> requestIdIndex = new ConcurrentHashMap<>();

    @Override
    public synchronized TransactionState save(TransactionState state) {
        transactionStore.put(state.getStorageKey(), state);
        if (StringUtils.hasText(state.getTransaction().getTransactionId())) {
            transactionIdIndex.put(state.getTransaction().getTransactionId(), state.getStorageKey());
        }
        if (StringUtils.hasText(state.getTransaction().getRequestId())) {
            requestIdIndex.put(state.getTransaction().getRequestId(), state.getStorageKey());
        }
        return state;
    }

    @Override
    public Optional<TransactionState> find(String id) {
        TransactionState byStorageKey = transactionStore.get(id);
        if (byStorageKey != null) {
            return Optional.of(byStorageKey);
        }
        String storageKey = transactionIdIndex.get(id);
        if (storageKey != null) {
            return Optional.ofNullable(transactionStore.get(storageKey));
        }
        storageKey = requestIdIndex.get(id);
        if (storageKey != null) {
            return Optional.ofNullable(transactionStore.get(storageKey));
        }
        return Optional.empty();
    }

    @Override
    public boolean exists(String id) {
        return find(id).isPresent();
    }

    @Override
    public List<TransactionState> findAll() {
        return transactionStore.values().stream()
                .sorted(Comparator.comparing(state -> state.getTransaction().getEventTime()))
                .toList();
    }

    @Override
    public Summary summary() {
        int processed = 0;
        int duplicate = 0;
        int failed = 0;
        int retryPending = 0;
        int pending = 0;
        BigDecimal totalAmountProcessed = BigDecimal.ZERO;

        for (TransactionState state : transactionStore.values()) {
            TransactionStatus status = state.getTransaction().getStatus();
            if (status == TransactionStatus.PROCESSED) {
                processed++;
                totalAmountProcessed = totalAmountProcessed.add(state.getTransaction().getAmount());
            } else if (status == TransactionStatus.DUPLICATE) {
                duplicate++;
            } else if (status == TransactionStatus.FAILED) {
                failed++;
            } else if (status == TransactionStatus.RETRY_PENDING) {
                retryPending++;
            } else if (status == TransactionStatus.PENDING) {
                pending++;
            }
        }

        return Summary.builder()
                .received(transactionStore.size())
                .processed(processed)
                .duplicate(duplicate)
                .failed(failed)
                .retryPending(retryPending)
                .pending(pending)
                .totalAmountProcessed(totalAmountProcessed)
                .build();
    }

    @Override
    public void updateStatus(String storageKey, TransactionStatus status, String message) {
        TransactionState state = transactionStore.get(storageKey);
        if (state != null) {
            MapperUtil.transition(state, status, message);
        }
    }

    @Override
    public synchronized void delete(String storageKey) {
        TransactionState removed = transactionStore.remove(storageKey);
        if (removed != null) {
            if (StringUtils.hasText(removed.getTransaction().getTransactionId())) {
                transactionIdIndex.remove(removed.getTransaction().getTransactionId());
            }
            if (StringUtils.hasText(removed.getTransaction().getRequestId())) {
                requestIdIndex.remove(removed.getTransaction().getRequestId());
            }
        }
    }
}
