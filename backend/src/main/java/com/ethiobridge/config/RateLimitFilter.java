package com.ethiobridge.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lightweight per-IP sliding-window rate limiter protecting auth, OTP, file upload, and AI endpoints.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private record WindowCounter(long windowStartMs, AtomicInteger count) {}

    private final Map<String, WindowCounter> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.enabled:true}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        int limit = resolveLimitForPath(path);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = extractClientIp(request);
        String key = clientIp + "::" + normalizeBucketPath(path);
        long now = System.currentTimeMillis();

        if (buckets.size() > 5000) {
            buckets.entrySet().removeIf(e -> now - e.getValue().windowStartMs() > WINDOW_MS);
        }

        WindowCounter counter = buckets.compute(key, (k, existing) -> {
            if (existing == null || now - existing.windowStartMs() >= WINDOW_MS) {
                return new WindowCounter(now, new AtomicInteger(1));
            }
            existing.count().incrementAndGet();
            return existing;
        });

        int current = counter.count().get();
        int remaining = Math.max(0, limit - current);
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));

        if (current > limit) {
            long retryAfterSec = Math.max(1L, (WINDOW_MS - (now - counter.windowStartMs())) / 1000L);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfterSec));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            Map<String, Object> err = Map.of(
                    "timestamp", java.time.OffsetDateTime.now().toString(),
                    "status", 429,
                    "error", "RATE_LIMIT_EXCEEDED",
                    "message", "Too many requests. Please wait " + retryAfterSec + " seconds and try again.",
                    "path", path
            );
            objectMapper.writeValue(response.getOutputStream(), err);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int resolveLimitForPath(String path) {
        if (path == null) return -1;
        if (path.endsWith("/auth/login")) return 25;
        if (path.endsWith("/auth/forgot-password")) return 8;
        if (path.endsWith("/auth/send-phone-otp")) return 8;
        if (path.endsWith("/files/upload")) return 40;
        if (path.contains("/listings/") && path.endsWith("/candidates")) return 45;
        return -1;
    }

    private String normalizeBucketPath(String path) {
        if (path.contains("/listings/") && path.endsWith("/candidates")) {
            return "/listings/*/candidates";
        }
        return path;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
