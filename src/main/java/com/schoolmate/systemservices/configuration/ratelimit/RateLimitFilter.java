package com.schoolmate.systemservices.configuration.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.schoolmate.systemservices.shared.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed-window rate limiter, keyed by client IP + path group. Every rule shares a 60s window, so
 * one Caffeine cache backs all of them: each entry is evicted exactly 60s after it was first
 * written, which both resets that key's window and — critically — reclaims the memory, so the
 * tracked-IP set never grows past whoever has been active in roughly the last minute. A bare
 * ConcurrentHashMap here would never evict, and old IPs would sit in memory forever.
 *
 * In-memory, so limits are per app instance — fine for a single-instance deployment; move to
 * Redis if you scale out horizontally so limits are shared across instances.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private record Rule(String pathPrefix, int limit) {
    }

    private static final long WINDOW_MILLIS = 60_000;
    private static final long MAX_TRACKED_KEYS = 50_000;

    private static final List<Rule> RULES = List.of(
            new Rule("/api/auth/login", 5),
            new Rule("/api/schools/register", 3),
            new Rule("/api/assistant/chat", 20),
            new Rule("/api/students/bulk-import", 5),
            new Rule("/api", 120) // default baseline for everything else under /api
    );

    private final Cache<String, AtomicInteger> counters = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMillis(WINDOW_MILLIS))
            .maximumSize(MAX_TRACKED_KEYS)
            .build();

    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public RateLimitFilter(ObjectMapper objectMapper, @Value("${app.rate-limit.enabled}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain chain) throws ServletException, IOException {
        if (!enabled) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        Rule rule = RULES.stream().filter(r -> path.startsWith(r.pathPrefix())).findFirst().orElse(null);
        if (rule == null) {
            chain.doFilter(request, response);
            return;
        }

        String key = rule.pathPrefix() + ":" + clientIp(request);
        int count = counters.get(key, k -> new AtomicInteger(0)).incrementAndGet();

        if (count > rule.limit()) {
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(WINDOW_MILLIS / 1000));
            response.setContentType("application/json");
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error("Too many requests — please slow down and try again shortly.")));
            return;
        }

        chain.doFilter(request, response);
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
