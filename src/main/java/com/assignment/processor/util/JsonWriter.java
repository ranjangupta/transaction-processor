package com.assignment.processor.util;

import com.assignment.processor.exception.TransactionProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JsonWriter {

    private final ObjectMapper objectMapper;

    public void write(Path filePath, Object payload) {
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), payload);
        } catch (IOException ex) {
            throw new TransactionProcessingException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to write json payload to " + filePath,
                    ex);
        }
    }
}
