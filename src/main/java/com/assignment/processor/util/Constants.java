package com.assignment.processor.util;

public final class Constants {

    public static final String DEFAULT_CURRENCY = "INR";
    public static final String STORAGE_KEY_SEPARATOR = "::";
    public static final String SUMMARY_TEMPLATE = """
            ===============================
            Total Received : %d
            Processed : %d
            Duplicate : %d
            Failed : %d
            Retry Pending : %d
            Pending : %d
            ===============================
            """;

    private Constants() {
    }
}
