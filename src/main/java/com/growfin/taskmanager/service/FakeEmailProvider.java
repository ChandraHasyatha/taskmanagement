package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.MockEmailRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.DoubleSupplier;

@Service
public class FakeEmailProvider {
    private static final Logger log = LoggerFactory.getLogger(FakeEmailProvider.class);
    private final double failureRate;
    private final long delayMs;
    private final DoubleSupplier random;
    private final ConcurrentMap<String, MockEmailRequest> sent = new ConcurrentHashMap<>();

    @Autowired
    public FakeEmailProvider(@Value("${mock.failure-rate:0.0}") double failureRate,
                             @Value("${mock.delay-ms:0}") long delayMs) {
        this(failureRate, delayMs, Math::random);
    }

    public FakeEmailProvider(double failureRate, long delayMs, DoubleSupplier random) {
        if (failureRate < 0 || failureRate > 1) throw new IllegalArgumentException("failureRate must be between 0 and 1");
        if (delayMs < 0) throw new IllegalArgumentException("delayMs cannot be negative");
        this.failureRate = failureRate;
        this.delayMs = delayMs;
        this.random = random;
    }

    public Result send(String key, MockEmailRequest email) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("Idempotency-Key is required");
        if (sent.containsKey(key)) return new Result(true, false);
        try {
            if (delayMs > 0) Thread.sleep(delayMs);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return new Result(false, true);
        }
        if (random.getAsDouble() < failureRate) return new Result(false, true);
        MockEmailRequest previous = sent.putIfAbsent(key, email);
        if (previous != null) return new Result(true, false);
        log.info("Fake email sent idempotencyKey={} to={} subject={}", key, email.to(), email.subject());
        return new Result(false, false);
    }

    public int sentCount() { return sent.size(); }

    public record Result(boolean duplicate, boolean failed) { }
}
