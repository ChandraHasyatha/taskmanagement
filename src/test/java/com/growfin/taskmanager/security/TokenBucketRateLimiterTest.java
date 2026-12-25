package com.growfin.taskmanager.security;

import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class TokenBucketRateLimiterTest {
    @Test
    void allowsConfiguredBurstThenReturnsRetryAfterUntilRefill() {
        AtomicLong clock = new AtomicLong(0);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 2, clock::get);
        assertTrue(limiter.consume("user:1").allowed());
        assertEquals(0, limiter.consume("user:1").remaining());
        RateLimitDecision denied = limiter.consume("user:1");
        assertFalse(denied.allowed());
        assertEquals(1, denied.retryAfterSeconds());
        clock.set(1_000_000_000L);
        assertTrue(limiter.consume("user:1").allowed());
        assertTrue(limiter.consume("user:2").allowed());
    }

    @Test
    void rejectsInvalidConfigurationAndHandlesClockMovingBackwards() {
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucketRateLimiter(0, 2, System::nanoTime));
        assertThrows(IllegalArgumentException.class,
                () -> new TokenBucketRateLimiter(10, 0, System::nanoTime));
        AtomicLong clock = new AtomicLong(10);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(60, 1, clock::get);
        assertTrue(limiter.consume("key").allowed());
        clock.set(5);
        assertFalse(limiter.consume("key").allowed());
    }
}
