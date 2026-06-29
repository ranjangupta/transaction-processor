# Design document

## Processing flow

1. Scheduler or REST trigger asks `TransactionProcessorService` to process the configured input source.
2. `FileReaderFactory` resolves the active reader implementation.
3. Each record is persisted as `RECEIVED`.
4. Identifier validation runs first so invalid routing keys fail fast.
5. `IdempotencyService` and `DuplicateDetectionService` stop duplicate execution.
6. `OutOfOrderService` either processes immediately, marks the record `PENDING`, or rejects stale sequences.
7. `RetryService` retries transient failures without breaking idempotency.
8. `SummaryService` computes the current batch summary from the repository.

## Idempotency

- Keys: `transactionId` and `requestId`
- Storage: `ConcurrentHashMap`
- Guarantee: once a key is reserved, duplicate requests never re-enter business logic
- Benefit: retries stay safe because the same state object is retried rather than creating new business executions

## Retry handling

- `RetryService` wraps only the business execution section.
- Retries are synchronous within the account lock so ordering remains deterministic.
- `retryCount` tracks completed retry attempts, not total execution attempts.
- Simulated failures are property-driven for deterministic testing.

## Duplicate detection

- Duplicates are detected against the idempotency map rather than by scanning the repository.
- This avoids O(n) repository scans and keeps duplicate detection stable under parallel load.

## Out-of-order handling

- Expected sequence is tracked per `accountId`.
- Future records are held in a `ConcurrentSkipListMap`, keyed by sequence number.
- After any terminal outcome for the expected sequence, the processor automatically drains consecutive pending entries.

## Architecture notes

- Strategy pattern: `FileReaderService` implementations.
- Factory pattern: `FileReaderFactory`.
- Dependency injection: Spring-managed collaborators.
- Error handling: domain exceptions plus `GlobalExceptionHandler`.

## Production considerations

- Current storage is intentionally volatile.
- Horizontal scale would need shared idempotency and ordering state.
- A message broker would be preferable for large-scale replay, back-pressure, and durability.
