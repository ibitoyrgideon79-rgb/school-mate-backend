package com.schoolmate.systemservices.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe Circuit Breaker implementing the standard three-state pattern:
 * <ul>
 *   <li><b>CLOSED</b>: Normal operation. Requests go through. Success resets failure counter.</li>
 *   <li><b>OPEN</b>: Tripped after {@code failureThreshold} consecutive failures. Requests fail fast with fallback.</li>
 *   <li><b>HALF_OPEN</b>: After {@code resetTimeout} elapses, a single probe request is allowed. If it succeeds, closes; if it fails, re-opens.</li>
 * </ul>
 */
public class CircuitBreaker {

    public enum State {
        CLOSED, OPEN, HALF_OPEN
    }

    private static final Logger log = LoggerFactory.getLogger(CircuitBreaker.class);

    private final String name;
    private final int failureThreshold;
    private final Duration resetTimeout;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    private final AtomicReference<Instant> lastFailureTime = new AtomicReference<>(Instant.EPOCH);

    public CircuitBreaker(String name, int failureThreshold, Duration resetTimeout) {
        this.name = name;
        this.failureThreshold = failureThreshold;
        this.resetTimeout = resetTimeout;
    }

    public boolean allowExecution() {
        State current = state.get();
        if (current == State.CLOSED) {
            return true;
        }

        if (current == State.OPEN) {
            Instant openTime = lastFailureTime.get();
            if (Instant.now().isAfter(openTime.plus(resetTimeout))) {
                if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                    log.info("Circuit breaker '{}' entering HALF_OPEN probe state", name);
                    return true;
                }
            }
            return false;
        }

        // In HALF_OPEN, allow probe
        return true;
    }

    public void recordSuccess() {
        failureCount.set(0);
        if (state.get() != State.CLOSED) {
            state.set(State.CLOSED);
            log.info("Circuit breaker '{}' recovered and returned to CLOSED state", name);
        }
    }

    public void recordFailure(Throwable t) {
        lastFailureTime.set(Instant.now());
        int failures = failureCount.incrementAndGet();

        if (state.get() == State.HALF_OPEN) {
            state.set(State.OPEN);
            log.warn("Circuit breaker '{}' probe failed; returning to OPEN state: {}", name, t.getMessage());
            return;
        }

        if (failures >= failureThreshold && state.compareAndSet(State.CLOSED, State.OPEN)) {
            log.warn("Circuit breaker '{}' tripped to OPEN state after {} consecutive failures: {}", name, failures, t.getMessage());
        }
    }

    public State getState() {
        return state.get();
    }

    public String getName() {
        return name;
    }
}
