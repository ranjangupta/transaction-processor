package com.assignment.processor.repository;

import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.model.Summary;
import com.assignment.processor.enums.TransactionStatus;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository {

    TransactionState save(TransactionState state);

    Optional<TransactionState> find(String id);

    boolean exists(String id);

    List<TransactionState> findAll();

    Summary summary();

    void updateStatus(String storageKey, TransactionStatus status, String message);

    void delete(String storageKey);
}
