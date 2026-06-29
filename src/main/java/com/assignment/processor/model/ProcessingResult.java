package com.assignment.processor.model;

import com.assignment.processor.enums.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProcessingResult {

    private String storageKey;
    private String transactionId;
    private String requestId;
    private TransactionStatus status;
    private String message;
    private int retryCount;
}
