# transaction-processor

Thread-safe Spring Boot service that reads transactions from a replaceable input source, processes them in the background, enforces idempotency and ordering, retries transient failures, and exposes test-friendly REST APIs.

## Architecture diagram

```mermaid
flowchart LR
    Scheduler["@Scheduled poller"] --> Processor["TransactionProcessorService"]
    Api["TransactionController"] --> Processor
    Processor --> Factory["FileReaderFactory"]
    Factory --> JsonReader["JsonFileReaderService"]
    Processor --> Validation["ValidationService"]
    Processor --> Duplicate["DuplicateDetectionService"]
    Duplicate --> Idempotency["IdempotencyService"]
    Processor --> Ordering["OutOfOrderService"]
    Processor --> Retry["RetryService"]
    Processor --> Repo["InMemoryTransactionRepository"]
    Repo --> Summary["SummaryService"]
```

## Package explanation

| Package | Responsibility |
| --- | --- |
| `config` | Scheduler and processor configuration |
| `controller` | Manual trigger, query, and health APIs |
| `scheduler` | Background polling every 5 seconds |
| `service` | Reader factory, validation, retry, ordering, idempotency, and orchestration |
| `repository` | `ConcurrentHashMap`-backed transaction storage |
| `model` | API and domain models |
| `entity` | Internal transaction state with lifecycle history |
| `enums` | Status, type, and input source enums |
| `exception` | Domain exceptions and global REST error handling |
| `util` | JSON helpers, constants, and mapping utilities |

## Execution steps

1. Ensure Java 17 and Maven are installed.
2. Run `mvn clean test`.
3. Start the app with `mvn spring-boot:run`.
4. Use `POST /transactions/process` to trigger manual processing.
5. Use `GET /transactions`, `GET /transactions/{id}`, `GET /transactions/summary`, and `GET /health` to inspect state.

## Design decisions

- **Clean layering**: controllers delegate to services, services own orchestration, repository stays in-memory and isolated.
- **Replaceable input source**: `FileReaderService` plus `FileReaderFactory` lets JSON be swapped for another source without changing orchestration.
- **Thread safety**: `ConcurrentHashMap` stores repository and idempotency state, while per-account locks preserve sequence order without blocking unrelated accounts.
- **Lifecycle visibility**: every state transition is recorded in `TransactionState.lifecycle`.

## SOLID principles used

- **S**ingle Responsibility: each service handles one concern.
- **O**pen/Closed: new readers can be added via `FileReaderService`.
- **L**iskov Substitution: alternate readers plug into the same interface.
- **I**nterface Segregation: small targeted abstractions (`TransactionRepository`, `FileReaderService`).
- **D**ependency Inversion: orchestration depends on abstractions and injected collaborators.

## Retry strategy

- Retries are handled by `RetryService`.
- Maximum retries are configurable and default to `3`.
- Transient failures move transactions to `RETRY_PENDING`, then retry with preserved idempotency keys.
- Permanent simulated failures exhaust retries and end as `FAILED`.

## Idempotency explanation

- Idempotency is enforced with an in-memory `ConcurrentHashMap<String, TransactionState>`.
- Both `transactionId` and `requestId` are registered.
- Once a key is seen, business logic is never executed again for matching requests.

## Duplicate detection explanation

- Duplicates are detected before business processing.
- A duplicate request is marked `DUPLICATE`, logged, persisted, and excluded from business execution.

## Out-of-order strategy

- Sequence tracking is per account.
- Expected sequence starts at `1`.
- Future sequence numbers are parked as `PENDING`.
- When the missing sequence arrives, pending entries are resumed automatically in order.

## Trade-offs

- In-memory storage is fast and simple, but state is not durable across restarts.
- Per-account locking preserves order and still allows parallelism across accounts, but limits concurrency within a single account stream.
- File polling is intentionally simple and optimized for interview readability over high-volume ingestion.

## Production improvements

- Persist state to a durable store.
- Add distributed locking for horizontal scaling.
- Replace polling with event streaming.
- Add metrics, tracing, dead-letter handling, and audit retention.

