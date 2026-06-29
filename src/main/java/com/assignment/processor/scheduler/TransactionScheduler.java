package com.assignment.processor.scheduler;

import com.assignment.processor.service.TransactionProcessorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionScheduler {

    private final TransactionProcessorService transactionProcessorService;

    @Scheduled(fixedDelayString = "${processor.scheduler.fixed-delay-ms:5000}")
    public void processTransactions() {
        log.info("event=scheduled_processing_trigger");
        transactionProcessorService.processConfiguredSource();
    }
}
