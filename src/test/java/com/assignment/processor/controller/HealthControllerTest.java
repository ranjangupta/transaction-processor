package com.assignment.processor.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void shouldReturnUpStatus() {
        assertThat(new HealthController().health()).containsEntry("status", "UP");
    }
}
