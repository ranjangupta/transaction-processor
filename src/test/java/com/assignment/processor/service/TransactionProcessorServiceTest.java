package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.enums.InputSourceType;
import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.repository.InMemoryTransactionRepository;
import com.assignment.processor.support.TestDataFactory;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionProcessorServiceTest {

    private final ValidationService validationService = new ValidationService();
    private final IdempotencyService idempotencyService = new IdempotencyService();
    private final DuplicateDetectionService duplicateDetectionService = new DuplicateDetectionService(idempotencyService);
    private final OutOfOrderService outOfOrderService = new OutOfOrderService();
    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();
    private final SummaryService summaryService = new SummaryService(repository);
    private final TransactionProcessingProperties properties = new TransactionProcessingProperties();
    private final RetryService retryService = new RetryService(properties);
    private final Executor directExecutor = Runnable::run;
    private FileReaderFactory fileReaderFactory;
    private FileReaderService fileReaderService;
    private TransactionProcessorService service;

    @BeforeEach
    void setUp() {
        fileReaderService = mock(FileReaderService.class);
        when(fileReaderService.supports(InputSourceType.JSON)).thenReturn(true);
        fileReaderFactory = new FileReaderFactory(List.of(fileReaderService));
        service = new TransactionProcessorService(
                fileReaderFactory,
                validationService,
                retryService,
                idempotencyService,
                duplicateDetectionService,
                summaryService,
                outOfOrderService,
                repository,
                properties,
                directExecutor);
    }

    @Test
    void shouldProcessValidAndDuplicateTransactionsFromConfiguredSource() {
        when(fileReaderService.readTransactions(false)).thenReturn(List.of(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.TEN, 1L),
                TestDataFactory.transaction("TXN-1", "REQ-2", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.TEN, 1L)));

        var results = service.processConfiguredSource();

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getStatus()).isEqualTo(TransactionStatus.PROCESSED);
        assertThat(results.get(1).getStatus()).isEqualTo(TransactionStatus.DUPLICATE);
        assertThat(service.getSummary().getProcessed()).isEqualTo(1);
        assertThat(service.getSummary().getDuplicate()).isEqualTo(1);
    }

    @Test
    void shouldReturnEmptyWhenConfiguredSourceHasNoChanges() {
        when(fileReaderService.readTransactions(false)).thenReturn(List.of());

        assertThat(service.processConfiguredSource()).isEmpty();
    }

    @Test
    void shouldHandleOutOfOrderTransactions() {
        var results = service.processTransactions(List.of(
                TestDataFactory.transaction("TXN-2", "REQ-2", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 2L),
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)));

        assertThat(results.get(0).getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(service.getTransactions()).extracting("status")
                .containsExactlyInAnyOrder(TransactionStatus.PROCESSED, TransactionStatus.PROCESSED);
    }

    @Test
    void shouldRetryTransientFailureAndEventuallyProcess() {
        properties.getRetry().getTransientFailureTransactionIds().add("TXN-RETRY");

        var result = service.processTransactions(List.of(
                        TestDataFactory.transaction("TXN-RETRY", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)))
                .get(0);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.PROCESSED);
        assertThat(service.getTransaction("TXN-RETRY").getRetryCount()).isEqualTo(1);
    }

    @Test
    void shouldFailAfterPermanentRetries() {
        properties.getRetry().getPermanentFailureTransactionIds().add("TXN-FAIL");

        var result = service.processTransactions(List.of(
                        TestDataFactory.transaction("TXN-FAIL", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)))
                .get(0);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(service.getTransaction("TXN-FAIL").getRetryCount()).isEqualTo(3);
    }

    @Test
    void shouldFailValidationWithoutStoppingProcessing() {
        var results = service.processTransactions(List.of(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L),
                TestDataFactory.transaction("TXN-2", "REQ-2", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ZERO, 2L)));

        assertThat(results).extracting("status")
                .containsExactly(TransactionStatus.PROCESSED, TransactionStatus.FAILED);
    }

    @Test
    void shouldFailWhenIdentifiersAreInvalid() {
        var result = service.processTransactions(List.of(
                        TestDataFactory.transaction("", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)))
                .get(0);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
    }

    @Test
    void shouldFailStaleSequence() {
        service.processTransactions(List.of(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)));

        var result = service.processTransactions(List.of(
                        TestDataFactory.transaction("TXN-0", "REQ-0", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)))
                .get(0);

        assertThat(result.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(service.getTransactions()).hasSize(2);
    }

    @Test
    void shouldThrowWhenTransactionIsMissing() {
        assertThatThrownBy(() -> service.getTransaction("missing"))
                .isInstanceOf(TransactionProcessingException.class)
                .hasMessageContaining("Transaction not found");
    }
}
