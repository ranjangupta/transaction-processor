package com.assignment.processor.entity;

import com.assignment.processor.model.Transaction;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TransactionState {

    private final String storageKey;
    private final Transaction transaction;
    @Builder.Default
    private final List<String> lifecycle = new CopyOnWriteArrayList<>();
    private OffsetDateTime updatedAt;

    public void addLifecycleEvent(String event) {
        lifecycle.add(event);
        updatedAt = OffsetDateTime.now();
    }
}
