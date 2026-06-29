package com.assignment.processor.service;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.exception.RetryableException;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.util.MapperUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetryService {

    private final TransactionProcessingProperties properties;

    public void execute(TransactionState state, RetryableAction action) {
        int retries = 0;
        boolean retryAttempt = false;
        while (true) {
            if (retryAttempt) {
                MapperUtil.transition(state, com.assignment.processor.enums.TransactionStatus.PROCESSING, "Retrying transaction");
            }
            try {
                action.execute();
                return;
            } catch (RetryableException ex) {
                if (retries >= properties.getRetry().getMaxRetries()) {
                    throw new TransactionProcessingException("Transaction failed after max retries", ex);
                }
                retries++;
                retryAttempt = true;
                state.getTransaction().setRetryCount(retries);
                MapperUtil.transition(
                        state,
                        com.assignment.processor.enums.TransactionStatus.RETRY_PENDING,
                        "Retry pending attempt " + retries);
                log.warn(
                        "event=transaction_retry transactionId={} requestId={} retryCount={} reason={}",
                        state.getTransaction().getTransactionId(),
                        state.getTransaction().getRequestId(),
                        retries,
                        ex.getMessage());
            }
        }
    }

    @FunctionalInterface
    public interface RetryableAction {
        void execute();
    }
}
