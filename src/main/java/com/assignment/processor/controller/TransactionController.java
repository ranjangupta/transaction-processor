package com.assignment.processor.controller;

import com.assignment.processor.model.ProcessingResult;
import com.assignment.processor.model.Summary;
import com.assignment.processor.model.Transaction;
import com.assignment.processor.service.TransactionProcessorService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionProcessorService transactionProcessorService;

    @PostMapping("/process")
    public ResponseEntity<List<ProcessingResult>> processTransactions() {
        return ResponseEntity.ok(transactionProcessorService.processConfiguredSource());
    }

    @GetMapping
    public ResponseEntity<List<Transaction>> getTransactions() {
        return ResponseEntity.ok(transactionProcessorService.getTransactions());
    }

    @GetMapping(value = "/summary", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Summary> getSummary() {

        return new ResponseEntity(transactionProcessorService.getSummary(), HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Transaction> getTransaction(@PathVariable String id) {
        return ResponseEntity.ok(transactionProcessorService.getTransaction(id));
    }
}
