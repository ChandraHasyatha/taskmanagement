package com.growfin.taskmanager.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.LongSupplier;

@Service
public class TokenBucketRateLimiter {
    private final int requestsPerMinute;
    private final int capacity;
    private final double refillPerNanosecond;
    private final LongSupplier nanoTime;
    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Autowired
    public TokenBucketRateLimiter(
            @Value("${app.security.rate-limit-per-minute:120}") int requestsPerMinute,
            @Value("${app.security.rate-limit-burst:30}") int capacity) {
        this(requestsPerMinute, capacity, System::nanoTime);
    }

    public TokenBucketRateLimiter(int requestsPerMinute, int capacity, LongSupplier nanoTime) {
        if (requestsPerMinute < 1 || capacity < 1) {
            throw new IllegalArgumentException("Rate and burst capacity must be positive");
        }
        this.requestsPerMinute = requestsPerMinute;
        this.capacity = capacity;
        this.refillPerNanosecond = requestsPerMinute / 60_000_000_000.0;
        this.nanoTime = nanoTime;
    }

    public RateLimitDecision consume(String key) {
        long now = nanoTime.getAsLong();
        Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(capacity, now));
        synchronized (bucket) {
            long elapsed = Math.max(0, now - bucket.lastRefill);
            bucket.tokens = Math.min(capacity, bucket.tokens + elapsed * refillPerNanosecond);
            bucket.lastRefill = now;
            if (bucket.tokens >= 1) {
                bucket.tokens -= 1;
                return new RateLimitDecision(true, capacity, (int) bucket.tokens, 0);
            }
            long retryAfter = (long) Math.ceil((1 - bucket.tokens) / refillPerNanosecond / 1_000_000_000.0);
            return new RateLimitDecision(false, capacity, 0, Math.max(1, retryAfter));
        }
    }

    private static final class Bucket {
        private double tokens;
        private long lastRefill;
        private Bucket(double tokens, long lastRefill) { this.tokens = tokens; this.lastRefill = lastRefill; }
    }
}
