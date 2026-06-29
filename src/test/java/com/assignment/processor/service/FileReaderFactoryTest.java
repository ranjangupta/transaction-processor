package com.assignment.processor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.assignment.processor.enums.InputSourceType;
import com.assignment.processor.exception.TransactionProcessingException;
import java.util.List;
import org.junit.jupiter.api.Test;

class FileReaderFactoryTest {

    @Test
    void shouldReturnMatchingReader() {
        FileReaderService reader = mock(FileReaderService.class);
        when(reader.supports(InputSourceType.JSON)).thenReturn(true);

        FileReaderFactory factory = new FileReaderFactory(List.of(reader));

        assertThat(factory.getReader(InputSourceType.JSON)).isSameAs(reader);
    }

    @Test
    void shouldThrowForUnsupportedType() {
        FileReaderService reader = mock(FileReaderService.class);
        when(reader.supports(InputSourceType.JSON)).thenReturn(false);

        FileReaderFactory factory = new FileReaderFactory(List.of(reader));

        assertThatThrownBy(() -> factory.getReader(InputSourceType.JSON))
                .isInstanceOf(TransactionProcessingException.class);
    }
}
