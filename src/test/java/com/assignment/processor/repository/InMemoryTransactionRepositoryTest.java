package com.assignment.processor.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.support.TestDataFactory;
import org.junit.jupiter.api.Test;

class InMemoryTransactionRepositoryTest {

    private final InMemoryTransactionRepository repository = new InMemoryTransactionRepository();

    @Test
    void shouldSaveFindAndExist() {
        var state = TestDataFactory.state("TXN-1", "REQ-1", TransactionStatus.PROCESSED);
        repository.save(state);

        assertThat(repository.find(state.getStorageKey())).contains(state);
        assertThat(repository.find("TXN-1")).contains(state);
        assertThat(repository.find("REQ-1")).contains(state);
        assertThat(repository.exists("TXN-1")).isTrue();
        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void shouldUpdateSummaryAndDelete() {
        repository.save(TestDataFactory.state("TXN-1", "REQ-1", TransactionStatus.PROCESSED));
        repository.save(TestDataFactory.state("TXN-2", "REQ-2", TransactionStatus.DUPLICATE));
        repository.save(TestDataFactory.state("TXN-4", "REQ-4", TransactionStatus.PENDING));
        repository.save(TestDataFactory.state("TXN-5", "REQ-5", TransactionStatus.RETRY_PENDING));
        var failed = TestDataFactory.state("TXN-3", "REQ-3", TransactionStatus.RECEIVED);
        repository.save(failed);
        repository.updateStatus(failed.getStorageKey(), TransactionStatus.FAILED, "failed");
        repository.updateStatus("missing", TransactionStatus.FAILED, "ignored");

        assertThat(repository.summary().getProcessed()).isEqualTo(1);
        assertThat(repository.summary().getDuplicate()).isEqualTo(1);
        assertThat(repository.summary().getFailed()).isEqualTo(1);
        assertThat(repository.summary().getPending()).isEqualTo(1);
        assertThat(repository.summary().getRetryPending()).isEqualTo(1);

        repository.delete(failed.getStorageKey());
        repository.delete("missing");
        assertThat(repository.exists("TXN-3")).isFalse();
    }

    @Test
    void shouldHandleBlankIndexedFields() {
        var state = TestDataFactory.state("TXN-6", "REQ-6", TransactionStatus.RECEIVED);
        state.getTransaction().setTransactionId("");
        state.getTransaction().setRequestId("");

        repository.save(state);

        assertThat(repository.find(state.getStorageKey())).contains(state);
        repository.delete(state.getStorageKey());
        assertThat(repository.find(state.getStorageKey())).isEmpty();
    }
}
