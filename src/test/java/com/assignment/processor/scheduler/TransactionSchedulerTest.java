package com.assignment.processor.scheduler;

import static org.mockito.Mockito.verify;

import com.assignment.processor.service.TransactionProcessorService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TransactionSchedulerTest {

    @Test
    void shouldTriggerScheduledProcessing() {
        TransactionProcessorService service = Mockito.mock(TransactionProcessorService.class);
        TransactionScheduler scheduler = new TransactionScheduler(service);

        scheduler.processTransactions();

        verify(service).processConfiguredSource();
    }
}
