package com.assignment.processor.model;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Summary {

    private int received;
    private int processed;
    private int duplicate;
    private int failed;
    private int retryPending;
    private int pending;
    @Builder.Default
    private BigDecimal totalAmountProcessed = BigDecimal.ZERO;
}
