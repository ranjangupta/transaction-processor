package com.assignment.processor.service;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.entity.TransactionState;
import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.exception.DuplicateTransactionException;
import com.assignment.processor.exception.RetryableException;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.exception.ValidationException;
import com.assignment.processor.model.ProcessingResult;
import com.assignment.processor.model.Summary;
import com.assignment.processor.model.Transaction;
import com.assignment.processor.repository.TransactionRepository;
import com.assignment.processor.util.MapperUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class TransactionProcessorService {

    private final FileReaderFactory fileReaderFactory;
    private final ValidationService validationService;
    private final RetryService retryService;
    private final IdempotencyService idempotencyService;
    private final DuplicateDetectionService duplicateDetectionService;
    private final SummaryService summaryService;
    private final OutOfOrderService outOfOrderService;
    private final TransactionRepository transactionRepository;
    private final TransactionProcessingProperties properties;

    private final Executor executor;

    private final Map<String, Object> accountLocks = new ConcurrentHashMap<>();

    @Autowired
    public TransactionProcessorService(
            FileReaderFactory fileReaderFactory,
            ValidationService validationService,
            RetryService retryService,
            IdempotencyService idempotencyService,
            DuplicateDetectionService duplicateDetectionService,
            SummaryService summaryService,
            OutOfOrderService outOfOrderService,
            TransactionRepository transactionRepository,
            TransactionProcessingProperties properties,
            @Qualifier("transactionTaskExecutor") Executor executor) {
        this.fileReaderFactory = fileReaderFactory;
        this.validationService = validationService;
        this.retryService = retryService;
        this.idempotencyService = idempotencyService;
        this.duplicateDetectionService = duplicateDetectionService;
        this.summaryService = summaryService;
        this.outOfOrderService = outOfOrderService;
        this.transactionRepository = transactionRepository;
        this.properties = properties;
        this.executor = executor;
    }

    public List<ProcessingResult> processConfiguredSource() {
        List<Transaction> transactions = fileReaderFactory
                .getReader(properties.getInput().getType())
                .readTransactions(true);
        if (transactions.isEmpty()) {
            return List.of();
        }
        return processTransactions(transactions);
    }

    public List<ProcessingResult> processTransactions(List<Transaction> transactions) {
        List<CompletableFuture<ProcessingResult>> futures = transactions.stream()
                .map(transaction -> CompletableFuture.supplyAsync(() -> processTransaction(transaction), executor))
                .toList();

        List<ProcessingResult> results = new ArrayList<>(futures.size());
        for (CompletableFuture<ProcessingResult> future : futures) {
            try {
                results.add(future.join());
            } catch (CompletionException ex) {
                Throwable cause = ex.getCause();
                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw ex;
            }
        }
        summaryService.logSummary();
        return results;
    }

    public List<Transaction> getTransactions() {
        return transactionRepository.findAll().stream()
                .map(TransactionState::getTransaction)
                .toList();
    }

    public Transaction getTransaction(String id) {
        return transactionRepository.find(id)
                .map(TransactionState::getTransaction)
                .orElseThrow(() -> new TransactionProcessingException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found for id " + id));
    }

    public Summary getSummary() {
        return summaryService.getSummary();
    }

    private ProcessingResult processTransaction(Transaction transaction) {
        TransactionState state = MapperUtil.createState(transaction);
        transactionRepository.save(state);
        log.info(
                "event=transaction_received transactionId={} requestId={} accountId={} sequenceNumber={}",
                transaction.getTransactionId(),
                transaction.getRequestId(),
                transaction.getAccountId(),
                transaction.getSequenceNumber());

        try {
            validationService.validateIdentifiers(transaction);
        } catch (ValidationException ex) {
            return failImmediately(state, ex.getMessage());
        }

        try {
            duplicateDetectionService.ensureUnique(state);
        } catch (DuplicateTransactionException ex) {
            MapperUtil.transition(state, TransactionStatus.DUPLICATE, ex.getMessage());
            transactionRepository.save(state);
            log.warn(
                    "event=duplicate_detected transactionId={} requestId={} reason={}",
                    transaction.getTransactionId(),
                    transaction.getRequestId(),
                    ex.getMessage());
            return MapperUtil.toProcessingResult(state);
        }

        Object accountLock = accountLocks.computeIfAbsent(transaction.getAccountId(), ignored -> new Object());
        synchronized (accountLock) {
            OutOfOrderService.SequenceDecision decision = outOfOrderService.evaluate(transaction);
            if (decision == OutOfOrderService.SequenceDecision.FUTURE) {
                outOfOrderService.addPending(state);
                MapperUtil.transition(
                        state,
                        TransactionStatus.PENDING,
                        "Waiting for sequence " + outOfOrderService.expectedSequence(transaction.getAccountId()));
                transactionRepository.save(state);
                log.warn(
                        "event=missing_sequence accountId={} expectedSequence={} receivedSequence={}",
                        transaction.getAccountId(),
                        outOfOrderService.expectedSequence(transaction.getAccountId()),
                        transaction.getSequenceNumber());
                return MapperUtil.toProcessingResult(state);
            }
            if (decision == OutOfOrderService.SequenceDecision.STALE) {
                MapperUtil.transition(state, TransactionStatus.FAILED, "Sequence already resolved");
                transactionRepository.save(state);
                log.error(
                        "event=stale_sequence transactionId={} requestId={} accountId={} sequenceNumber={}",
                        transaction.getTransactionId(),
                        transaction.getRequestId(),
                        transaction.getAccountId(),
                        transaction.getSequenceNumber());
                return MapperUtil.toProcessingResult(state);
            }

            ProcessingResult result = processReadyTransaction(state);
            processPendingTransactions(transaction.getAccountId());
            return result;
        }
    }

    private ProcessingResult processReadyTransaction(TransactionState state) {
        try {
            validationService.validateForProcessing(state.getTransaction());
            MapperUtil.transition(state, TransactionStatus.VALIDATED, "Transaction validated");
            MapperUtil.transition(state, TransactionStatus.PROCESSING, "Transaction processing started");
            retryService.execute(state, () -> executeBusinessLogic(state));
            MapperUtil.transition(state, TransactionStatus.PROCESSED, "Transaction processed successfully");
            transactionRepository.save(state);
            log.info(
                    "event=processing_success transactionId={} requestId={} retryCount={}",
                    state.getTransaction().getTransactionId(),
                    state.getTransaction().getRequestId(),
                    state.getTransaction().getRetryCount());
            return MapperUtil.toProcessingResult(state);
        } catch (ValidationException ex) {
            MapperUtil.transition(state, TransactionStatus.FAILED, ex.getMessage());
            transactionRepository.save(state);
            log.error(
                    "event=validation_failure transactionId={} requestId={} reason={}",
                    state.getTransaction().getTransactionId(),
                    state.getTransaction().getRequestId(),
                    ex.getMessage());
            return MapperUtil.toProcessingResult(state);
        } catch (TransactionProcessingException ex) {
            MapperUtil.transition(state, TransactionStatus.FAILED, ex.getMessage());
            transactionRepository.save(state);
            log.error(
                    "event=processing_failure transactionId={} requestId={} reason={}",
                    state.getTransaction().getTransactionId(),
                    state.getTransaction().getRequestId(),
                    ex.getMessage());
            return MapperUtil.toProcessingResult(state);
        } finally {
            outOfOrderService.advanceSequence(state.getTransaction());
        }
    }

    private void processPendingTransactions(String accountId) {
        outOfOrderService.pollReadyPending(accountId).ifPresent(pendingState -> {
            processReadyTransaction(pendingState);
            processPendingTransactions(accountId);
        });
    }

    private void executeBusinessLogic(TransactionState state) {
        String transactionId = state.getTransaction().getTransactionId();
        if (properties.getRetry().getPermanentFailureTransactionIds().contains(transactionId)) {
            throw new RetryableException("Simulated permanent transient failure");
        }
        if (properties.getRetry().getTransientFailureTransactionIds().contains(transactionId)
                && state.getTransaction().getRetryCount() < 1) {
            throw new RetryableException("Simulated transient failure");
        }
    }

    private ProcessingResult failImmediately(TransactionState state, String message) {
        MapperUtil.transition(state, TransactionStatus.FAILED, message);
        transactionRepository.save(state);
        log.error(
                "event=validation_failure transactionId={} requestId={} reason={}",
                state.getTransaction().getTransactionId(),
                state.getTransaction().getRequestId(),
                message);
        return MapperUtil.toProcessingResult(state);
    }
}
