package com.assignment.processor.service;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.enums.InputSourceType;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.model.Transaction;
import com.assignment.processor.util.JsonReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JsonFileReaderService implements FileReaderService {

    private final JsonReader jsonReader;
    private final TransactionProcessingProperties properties;
    private final AtomicReference<FileTime> lastReadTime = new AtomicReference<>();

    @Override
    public boolean supports(InputSourceType inputSourceType) {
        return InputSourceType.JSON == inputSourceType;
    }

    @Override
    public List<Transaction> readTransactions(boolean forceRead) {
        Path inputPath = Path.of(properties.getInput().getFilePath());
        if (!Files.exists(inputPath)) {
            throw new TransactionProcessingException(
                    HttpStatus.NOT_FOUND,
                    "Configured transaction file does not exist: " + inputPath);
        }

        if (!forceRead && properties.getInput().isSkipUnchangedFile() && isUnchanged(inputPath)) {
            return List.of();
        }
        List<Transaction> transactions = jsonReader.readTransactions(inputPath);
        updateLastReadTime(inputPath);
        return transactions;
    }

    private boolean isUnchanged(Path inputPath) {
        try {
            FileTime currentLastModified = Files.getLastModifiedTime(inputPath);
            FileTime previous = lastReadTime.get();
            if (previous != null && currentLastModified.compareTo(previous) <= 0) {
                return true;
            }
            return false;
        } catch (IOException ex) {
            throw new TransactionProcessingException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to inspect transaction file metadata",
                    ex);
        }
    }

    private void updateLastReadTime(Path inputPath) {
        try {
            lastReadTime.set(Files.getLastModifiedTime(inputPath));
        } catch (IOException ex) {
            throw new TransactionProcessingException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to inspect transaction file metadata",
                    ex);
        }
    }
}
