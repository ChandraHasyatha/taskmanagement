package com.growfin.taskmanager.service;

import com.growfin.taskmanager.dto.MockEmailRequest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FakeEmailProviderTest {
    private final MockEmailRequest email = new MockEmailRequest("a@example.com", "Hello", "Body");

    @Test
    void acceptsOnceAndIgnoresDuplicateKey() {
        FakeEmailProvider provider = new FakeEmailProvider(0, 0, () -> 0.5);
        assertFalse(provider.send("job-1", email).failed());
        assertTrue(provider.send("job-1", email).duplicate());
        assertEquals(1, provider.sentCount());
    }

    @Test
    void simulatesFailureAndDoesNotRememberFailedRequest() {
        FakeEmailProvider provider = new FakeEmailProvider(1, 0, () -> 0.5);
        assertTrue(provider.send("job-1", email).failed());
        assertEquals(0, provider.sentCount());
    }

    @Test
    void appliesDelayAndHandlesInterruptedWait() {
        FakeEmailProvider provider = new FakeEmailProvider(0, 5, () -> 0.5);
        assertFalse(provider.send("job-1", email).failed());
        Thread.currentThread().interrupt();
        try {
            FakeEmailProvider.Result result = new FakeEmailProvider(0, 100, () -> 0.5).send("job-2", email);
            assertTrue(result.failed());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void concurrentDuplicatesAreAcceptedOnlyOnce() throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(2);
        FakeEmailProvider provider = new FakeEmailProvider(0, 0, () -> {
            try { barrier.await(); } catch (Exception exception) { throw new IllegalStateException(exception); }
            return 0.5;
        });
        AtomicInteger accepted = new AtomicInteger();
        Thread a = new Thread(() -> { if (!provider.send("same", email).duplicate()) accepted.incrementAndGet(); });
        Thread b = new Thread(() -> { if (!provider.send("same", email).duplicate()) accepted.incrementAndGet(); });
        a.start(); b.start(); a.join(); b.join();
        assertEquals(1, accepted.get());
        assertEquals(1, provider.sentCount());
    }

    @Test
    void rejectsInvalidConfigurationAndMissingKey() {
        assertThrows(IllegalArgumentException.class, () -> new FakeEmailProvider(-0.1, 0, () -> 0.5));
        assertThrows(IllegalArgumentException.class, () -> new FakeEmailProvider(1.1, 0, () -> 0.5));
        assertThrows(IllegalArgumentException.class, () -> new FakeEmailProvider(0, -1, () -> 0.5));
        FakeEmailProvider provider = new FakeEmailProvider(0, 0, () -> 0.5);
        assertThrows(IllegalArgumentException.class, () -> provider.send(" ", email));
        assertThrows(IllegalArgumentException.class, () -> provider.send(null, email));
    }
}
