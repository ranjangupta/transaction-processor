package com.assignment.processor.service;

import com.assignment.processor.model.Summary;
import com.assignment.processor.repository.TransactionRepository;
import com.assignment.processor.util.MapperUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SummaryService {

    private final TransactionRepository transactionRepository;

    public Summary getSummary() {
        return transactionRepository.summary();
    }

    public void logSummary() {
        Summary summary = getSummary();
        log.info("event=summary_generated summary={}", summary);
        log.info("\n{}", MapperUtil.formatSummary(summary));
    }
}
