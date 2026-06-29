package com.assignment.processor.service;

import com.assignment.processor.entity.TransactionState;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class IdempotencyService {

    private final ConcurrentHashMap<String, TransactionState> transactionStateMap = new ConcurrentHashMap<>();
    private final Object monitor = new Object();

    public Optional<TransactionState> register(TransactionState state) {
        synchronized (monitor) {
            Optional<TransactionState> existing = findExisting(
                    state.getTransaction().getTransactionId(),
                    state.getTransaction().getRequestId());
            if (existing.isPresent()) {
                return existing;
            }

            transactionStateMap.put(transactionKey(state.getTransaction().getTransactionId()), state);
            transactionStateMap.put(requestKey(state.getTransaction().getRequestId()), state);
            return Optional.empty();
        }
    }

    public Optional<TransactionState> findExisting(String transactionId, String requestId) {
        TransactionState byTransactionId = transactionStateMap.get(transactionKey(transactionId));
        if (byTransactionId != null) {
            return Optional.of(byTransactionId);
        }
        TransactionState byRequestId = transactionStateMap.get(requestKey(requestId));
        if (byRequestId != null) {
            return Optional.of(byRequestId);
        }
        return Optional.empty();
    }

    public int size() {
        return transactionStateMap.size();
    }

    private String transactionKey(String transactionId) {
        return "TXN:" + transactionId;
    }

    private String requestKey(String requestId) {
        return "REQ:" + requestId;
    }
}
