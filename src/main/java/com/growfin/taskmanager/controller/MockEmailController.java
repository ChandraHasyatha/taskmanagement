package com.growfin.taskmanager.controller;

import com.growfin.taskmanager.dto.MockEmailRequest;
import com.growfin.taskmanager.dto.MockEmailResponse;
import com.growfin.taskmanager.service.FakeEmailProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mock")
public class MockEmailController {
    private final FakeEmailProvider provider;

    public MockEmailController(FakeEmailProvider provider) { this.provider = provider; }

    @PostMapping("/email")
    public ResponseEntity<MockEmailResponse> send(@RequestHeader("Idempotency-Key") String key,
                                                  @Valid @RequestBody MockEmailRequest request) {
        FakeEmailProvider.Result result = provider.send(key, request);
        if (result.failed()) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new MockEmailResponse("FAILED", false, "Simulated provider failure"));
        }
        return ResponseEntity.ok(new MockEmailResponse(result.duplicate() ? "DUPLICATE" : "SENT",
                result.duplicate(), result.duplicate() ? "Previously accepted" : "Email accepted"));
    }
}
