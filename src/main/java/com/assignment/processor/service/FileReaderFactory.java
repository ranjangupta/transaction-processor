package com.assignment.processor.service;

import com.assignment.processor.enums.InputSourceType;
import com.assignment.processor.exception.TransactionProcessingException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class FileReaderFactory {

    private final List<FileReaderService> readers;

    public FileReaderService getReader(InputSourceType inputSourceType) {
        return readers.stream()
                .filter(reader -> reader.supports(inputSourceType))
                .findFirst()
                .orElseThrow(() -> new TransactionProcessingException(
                        HttpStatus.BAD_REQUEST,
                        "No reader configured for input type " + inputSourceType));
    }
}
