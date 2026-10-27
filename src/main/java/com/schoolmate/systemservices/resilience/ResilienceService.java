package com.schoolmate.systemservices.resilience;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Supplier;

/**
 * Coordinates circuit breaking, exponential backoff retries, and graceful degradation
 * across external API dependencies (Groq, Termii, Paystack, ZeptoMail).
 */
@Service
public class ResilienceService {

    private static final Logger log = LoggerFactory.getLogger(ResilienceService.class);

    private final ConcurrentMap<String, CircuitBreaker> breakers = new ConcurrentHashMap<>();

    public CircuitBreaker getOrCreateCircuitBreaker(String serviceName, int failureThreshold, Duration resetTimeout) {
        return breakers.computeIfAbsent(serviceName, k -> new CircuitBreaker(k, failureThreshold, resetTimeout));
    }

    /**
     * Executes a supplier with circuit breaker protection, exponential backoff retries, and fallback.
     *
     * @param serviceName       Identifier for the external dependency
     * @param maxAttempts       Number of try attempts (e.g., 3)
     * @param initialDelayMillis Initial retry delay (e.g., 200ms)
     * @param action            The primary call to execute
     * @param fallback          Supplier invoked when circuit is OPEN or attempts are exhausted
     * @return Result of the action, or fallback if unavailable
     */
    public <T> T executeWithResilience(String serviceName,
                                       int maxAttempts,
                                       long initialDelayMillis,
                                       Supplier<T> action,
                                       Supplier<T> fallback) {
        CircuitBreaker cb = getOrCreateCircuitBreaker(serviceName, 3, Duration.ofSeconds(30));

        if (!cb.allowExecution()) {
            log.warn("Circuit is OPEN for service '{}', executing fallback immediately", serviceName);
            return fallback.get();
        }

        Throwable lastException = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                T result = action.get();
                cb.recordSuccess();
                return result;
            } catch (Throwable t) {
                lastException = t;
                cb.recordFailure(t);
                log.warn("Call to '{}' failed on attempt {}/{} — {}", serviceName, attempt, maxAttempts, t.getMessage());

                if (attempt < maxAttempts) {
                    long backoff = (long) (initialDelayMillis * Math.pow(1.5, attempt - 1));
                    try {
                        Thread.sleep(backoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        log.error("Exhausted all {} attempts for service '{}', falling back", maxAttempts, serviceName, lastException);
        return fallback.get();
    }
}
