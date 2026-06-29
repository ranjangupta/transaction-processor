package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assignment.processor.config.TransactionProcessingProperties;
import com.assignment.processor.enums.TransactionType;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.util.JsonReader;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonFileReaderServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldReadAndSkipUnchangedFile() throws Exception {
        Path file = tempDir.resolve("transactions.json");
        Files.writeString(file, """
                [{"transactionId":"TXN-1","requestId":"REQ-1","accountId":"ACC-1","transactionType":"%s","amount":%s,"sequenceNumber":1}]
                """.formatted(TransactionType.CREDIT.name(), BigDecimal.TEN));

        TransactionProcessingProperties properties = new TransactionProcessingProperties();
        properties.getInput().setFilePath(file.toString());
        JsonReader jsonReader = new JsonReader(JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
                .build());

        JsonFileReaderService service = new JsonFileReaderService(jsonReader, properties);

        assertThat(service.supports(com.assignment.processor.enums.InputSourceType.JSON)).isTrue();
        assertThat(service.readTransactions(false)).hasSize(1);
        assertThat(service.readTransactions(false)).isEmpty();
        assertThat(service.readTransactions(true)).hasSize(1);
    }

    @Test
    void shouldThrowWhenFileDoesNotExist() {
        TransactionProcessingProperties properties = new TransactionProcessingProperties();
        properties.getInput().setFilePath(tempDir.resolve("missing.json").toString());
        JsonFileReaderService service = new JsonFileReaderService(
                new JsonReader(JsonMapper.builder().addModule(new JavaTimeModule()).build()),
                properties);

        assertThatThrownBy(() -> service.readTransactions(false))
                .isInstanceOf(TransactionProcessingException.class);
    }
}
