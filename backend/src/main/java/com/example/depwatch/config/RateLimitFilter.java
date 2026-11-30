package com.example.depwatch.config;

import io.github.bucket4j.Bucket;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token-bucket rate limiter keyed by IP address.
 *
 * <ul>
 *   <li>Login endpoint: {@code login-capacity} tokens/min — stricter to blunt brute-force</li>
 *   <li>Upload endpoint: {@code upload-capacity} tokens/min</li>
 *   <li>All others:      {@code global-capacity} tokens/min</li>
 * </ul>
 */
@Component
public class RateLimitFilter implements Filter {

    private final int globalCapacity;
    private final int loginCapacity;
    private final int uploadCapacity;

    private final Map<String, Bucket> globalBuckets  = new ConcurrentHashMap<>();
    private final Map<String, Bucket> loginBuckets   = new ConcurrentHashMap<>();
    private final Map<String, Bucket> uploadBuckets  = new ConcurrentHashMap<>();

    public RateLimitFilter(
        @Value("${app.rate-limit.global-capacity:100}") int globalCapacity,
        @Value("${app.rate-limit.login-capacity:10}")   int loginCapacity,
        @Value("${app.rate-limit.upload-capacity:20}")  int uploadCapacity
    ) {
        this.globalCapacity  = globalCapacity;
        this.loginCapacity   = loginCapacity;
        this.uploadCapacity  = uploadCapacity;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
        throws IOException, ServletException {

        HttpServletRequest  request  = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String ip   = resolveIp(request);
        String path = request.getRequestURI();

        Bucket bucket;
        if (path.startsWith("/api/auth/login")) {
            bucket = loginBuckets.computeIfAbsent(ip, k -> newBucket(loginCapacity));
        } else if (path.startsWith("/api/projects") && "POST".equalsIgnoreCase(request.getMethod())
                   && !path.matches("/api/projects/\\d+/rescan")) {
            bucket = uploadBuckets.computeIfAbsent(ip, k -> newBucket(uploadCapacity));
        } else {
            bucket = globalBuckets.computeIfAbsent(ip, k -> newBucket(globalCapacity));
        }

        if (bucket.tryConsume(1)) {
            chain.doFilter(req, res);
        } else {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too many requests\"}");
        }
    }

    private Bucket newBucket(int capacity) {
        return Bucket.builder()
            .addLimit(limit -> limit.capacity(capacity).refillGreedy(capacity, Duration.ofMinutes(1)))
            .build();
    }

    private String resolveIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}
