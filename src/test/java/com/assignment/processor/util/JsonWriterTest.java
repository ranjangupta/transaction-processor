package com.assignment.processor.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.support.TestDataFactory;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldWriteJsonPayload() throws Exception {
        Path file = tempDir.resolve("summary.json");
        JsonWriter jsonWriter = new JsonWriter(new JsonMapper());

        jsonWriter.write(file, TestDataFactory.summary());

        assertThat(Files.readString(file)).contains("\"processed\" : 2");
    }

    @Test
    void shouldThrowWhenWritingToDirectory(@TempDir Path anotherTempDir) {
        JsonWriter jsonWriter = new JsonWriter(new JsonMapper());

        assertThatThrownBy(() -> jsonWriter.write(anotherTempDir, TestDataFactory.summary()))
                .isInstanceOf(TransactionProcessingException.class);
    }
}
