package com.assignment.processor.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assignment.processor.exception.TransactionProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonReaderTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
            .build();
    private final JsonReader jsonReader = new JsonReader(objectMapper);

    @TempDir
    Path tempDir;

    @Test
    void shouldReadTransactions() throws Exception {
        Path file = tempDir.resolve("transactions.json");
        Files.writeString(file, """
                [{"transactionId":"TXN-1","requestId":"REQ-1","accountId":"ACC-1","transactionType":"CREDIT","amount":10,"sequenceNumber":1}]
                """);

        assertThat(jsonReader.readTransactions(file)).hasSize(1);
    }

    @Test
    void shouldThrowForInvalidJson() throws Exception {
        Path file = tempDir.resolve("broken.json");
        Files.writeString(file, "{invalid}");

        assertThatThrownBy(() -> jsonReader.readTransactions(file))
                .isInstanceOf(TransactionProcessingException.class);
    }
}
