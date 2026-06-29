package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.when;

import com.assignment.processor.repository.TransactionRepository;
import com.assignment.processor.support.TestDataFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SummaryServiceTest {

    @Mock
    private TransactionRepository repository;

    @Test
    void shouldReturnSummaryAndLog() {
        when(repository.summary()).thenReturn(TestDataFactory.summary());
        SummaryService summaryService = new SummaryService(repository);

        assertThat(summaryService.getSummary().getProcessed()).isEqualTo(2);
        assertThatCode(summaryService::logSummary).doesNotThrowAnyException();
    }
}
