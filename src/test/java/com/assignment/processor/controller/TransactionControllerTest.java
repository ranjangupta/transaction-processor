package com.assignment.processor.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.assignment.processor.enums.TransactionStatus;
import com.assignment.processor.exception.GlobalExceptionHandler;
import com.assignment.processor.exception.TransactionProcessingException;
import com.assignment.processor.model.ProcessingResult;
import com.assignment.processor.model.Summary;
import com.assignment.processor.service.TransactionProcessorService;
import com.assignment.processor.support.TestDataFactory;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TransactionController.class)
@Import(GlobalExceptionHandler.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionProcessorService transactionProcessorService;

    @Test
    void shouldProcessTransactions() throws Exception {
        when(transactionProcessorService.processConfiguredSource()).thenReturn(List.of(
                ProcessingResult.builder()
                        .transactionId("TXN-1")
                        .requestId("REQ-1")
                        .status(TransactionStatus.PROCESSED)
                        .retryCount(0)
                        .build()));

        mockMvc.perform(post("/transactions/process"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PROCESSED"));
    }

    @Test
    void shouldReturnTransactionsAndSummary() throws Exception {
        when(transactionProcessorService.getTransactions()).thenReturn(List.of(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L)));
        when(transactionProcessorService.getTransaction("TXN-1")).thenReturn(
                TestDataFactory.transaction("TXN-1", "REQ-1", "ACC-1", com.assignment.processor.enums.TransactionType.CREDIT, BigDecimal.ONE, 1L));
        when(transactionProcessorService.getSummary()).thenReturn(Summary.builder()
                .received(1)
                .processed(1)
                .duplicate(0)
                .failed(0)
                .retryPending(0)
                .pending(0)
                .totalAmountProcessed(BigDecimal.ONE)
                .build());

        mockMvc.perform(get("/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].transactionId").value("TXN-1"));

        mockMvc.perform(get("/transactions/TXN-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("REQ-1"));

        mockMvc.perform(get("/transactions/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.processed").value(1));
    }

    @Test
    void shouldReturnNotFoundThroughGlobalHandler() throws Exception {
        when(transactionProcessorService.getTransaction("missing"))
                .thenThrow(new TransactionProcessingException(HttpStatus.NOT_FOUND, "missing"));

        mockMvc.perform(get("/transactions/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("missing"));
    }
}
