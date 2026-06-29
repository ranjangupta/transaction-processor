package com.assignment.processor.model;

import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.enums.TransactionType;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    private String transactionId;
    private String requestId;
    private String accountId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private String currency;
    private Long sequenceNumber;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ssXXX")
    private OffsetDateTime eventTime;
    private TransactionStatus status;
    private int retryCount;
}
