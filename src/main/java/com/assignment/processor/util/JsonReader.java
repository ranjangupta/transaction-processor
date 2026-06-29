package com.assignment.processor.util;

import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.model.Transaction;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JsonReader {

    private final ObjectMapper objectMapper;

    public List<Transaction> readTransactions(Path filePath) {
        try {
            return objectMapper.readValue(filePath.toFile(), new TypeReference<List<Transaction>>() {
            });
        } catch (IOException ex) {
            throw new TransactionProcessingException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read transactions from " + filePath,
                    ex);
        }
    }
}
