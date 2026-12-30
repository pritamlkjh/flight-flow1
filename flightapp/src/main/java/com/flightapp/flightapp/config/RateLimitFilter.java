package com.flightapp.flightapp.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
        throws ServletException, IOException {
        String path = req.getRequestURI();
        if (path.startsWith("/api/v1/auth/") || path.startsWith("/api/v1/ai/") || path.equals("/api/v1/bookings")) {
            String bucketGroup = path.startsWith("/api/v1/auth/") ? "auth"
                : path.startsWith("/api/v1/ai/") ? "ai" : "booking";
            String key = bucketGroup + ":" + clientIp(req);
            Bucket bucket = buckets.computeIfAbsent(key, k -> buildBucket(bucketGroup));
            if (!bucket.tryConsume(1)) {
                res.setStatus(429);
                res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                res.getWriter().write("{\"status\":429,\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests. Please wait a moment and try again.\"}");
                return;
            }
        }
        chain.doFilter(req, res);
    }

    private Bucket buildBucket(String group) {
        int capacity = switch (group) {
            case "auth" -> 25;
            case "ai" -> 20;
            default -> 15;
        };
        return Bucket.builder()
            .addLimit(Bandwidth.builder().capacity(capacity).refillGreedy(capacity, Duration.ofMinutes(1)).build())
            .build();
    }

    private String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        return (xff != null && !xff.isBlank()) ? xff.split(",")[0].trim() : req.getRemoteAddr();
    }
}
