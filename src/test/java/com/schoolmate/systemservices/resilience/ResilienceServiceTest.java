package com.schoolmate.systemservices.resilience;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ResilienceServiceTest {

    private ResilienceService resilienceService;

    @BeforeEach
    void setUp() {
        resilienceService = new ResilienceService();
    }

    @Test
    void executeWithResilience_succeedsOnFirstAttempt() {
        String result = resilienceService.executeWithResilience(
                "test-service",
                3,
                10,
                () -> "success",
                () -> "fallback"
        );

        assertThat(result).isEqualTo("success");
    }

    @Test
    void executeWithResilience_retriesAndSucceeds() {
        AtomicInteger attempts = new AtomicInteger(0);

        String result = resilienceService.executeWithResilience(
                "retry-service",
                3,
                10,
                () -> {
                    if (attempts.incrementAndGet() < 2) {
                        throw new RuntimeException("Transient failure");
                    }
                    return "recovered";
                },
                () -> "fallback"
        );

        assertThat(result).isEqualTo("recovered");
        assertThat(attempts.get()).isEqualTo(2);
    }

    @Test
    void executeWithResilience_tripsCircuitBreakerAndFallsBack() {
        CircuitBreaker cb = resilienceService.getOrCreateCircuitBreaker("failing-service", 2, Duration.ofMinutes(1));

        // Attempt 1: exhausts 2 retries, fails
        String result1 = resilienceService.executeWithResilience(
                "failing-service",
                2,
                5,
                () -> {
                    throw new RuntimeException("Persistent failure");
                },
                () -> "fallback-1"
        );

        assertThat(result1).isEqualTo("fallback-1");
        assertThat(cb.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        // Attempt 2: circuit is OPEN -> immediate fallback without calling action
        AtomicInteger actionCalled = new AtomicInteger(0);
        String result2 = resilienceService.executeWithResilience(
                "failing-service",
                2,
                5,
                () -> {
                    actionCalled.incrementAndGet();
                    return "unexpected";
                },
                () -> "fallback-2"
        );

        assertThat(result2).isEqualTo("fallback-2");
        assertThat(actionCalled.get()).isEqualTo(0);
    }
}
