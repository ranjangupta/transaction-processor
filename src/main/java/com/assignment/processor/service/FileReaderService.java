package com.assignment.processor.service;

import com.assignment.processor.enums.InputSourceType;
import com.assignment.processor.model.Transaction;
import java.util.List;

public interface FileReaderService {

    boolean supports(InputSourceType inputSourceType);

    List<Transaction> readTransactions(boolean forceRead);
}
