package com.assignment.processor.config;

import com.assignment.processor.enums.InputSourceType;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "processor")
public class TransactionProcessingProperties {

    private Input input = new Input();
    private Scheduler scheduler = new Scheduler();
    private Retry retry = new Retry();

    @Data
    public static class Input {
        private InputSourceType type = InputSourceType.JSON;
        private String filePath = "src/main/resources/transactions.json";
        private boolean skipUnchangedFile = true;
    }

    @Data
    public static class Scheduler {
        private long fixedDelayMs = 5000;
    }

    @Data
    public static class Retry {
        private int maxRetries = 3;
        private List<String> transientFailureTransactionIds = new ArrayList<>();
        private List<String> permanentFailureTransactionIds = new ArrayList<>();
    }
}
