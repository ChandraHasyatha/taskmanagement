package com.growfin.taskmanager.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthControllerTest {
    @Test
    void returnsOkHealthBody() {
        var response = new HealthController().health();
        assertEquals(200, response.getStatusCode().value());
        assertEquals("ok", response.getBody());
    }
}
