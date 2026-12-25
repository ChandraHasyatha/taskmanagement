package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.MockEmailRequest;
import com.growfin.taskmanager.service.FakeEmailProvider;
import com.growfin.taskmanager.security.JwtService;
import com.growfin.taskmanager.security.TokenBucketRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MockEmailController.class)
class MockEmailControllerTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockitoBean FakeEmailProvider provider;
    @MockitoBean JwtService jwtService;
    @MockitoBean TokenBucketRateLimiter limiter;

    @Test
    void sendsAndReportsDuplicateEmailWithoutJwt() throws Exception {
        when(provider.send(eq("job-1"), any())).thenReturn(
                new FakeEmailProvider.Result(false, false), new FakeEmailProvider.Result(true, false));
        String body = mapper.writeValueAsString(new MockEmailRequest("a@example.com", "Hi", "Body"));
        mvc.perform(post("/mock/email").header("Idempotency-Key", "job-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SENT"));
        mvc.perform(post("/mock/email").header("Idempotency-Key", "job-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicate").value(true));
    }

    @Test
    void returns500ForSimulatedProviderFailure() throws Exception {
        when(provider.send(any(), any())).thenReturn(new FakeEmailProvider.Result(false, true));
        mvc.perform(post("/mock/email").header("Idempotency-Key", "job-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"to\":\"a@example.com\",\"subject\":\"Hi\",\"body\":\"Body\"}"))
                .andExpect(status().isInternalServerError());
    }
}
