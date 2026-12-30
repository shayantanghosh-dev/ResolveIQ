package com.resolveiq.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/** Bounded, per-instance authentication throttling and privacy-conscious request logs. */
public final class RequestGuardFilter extends OncePerRequestFilter {
    private static final Logger LOG = LoggerFactory.getLogger(RequestGuardFilter.class);
    private final Limiter limiter = new Limiter(() -> System.nanoTime() / 1_000_000L);
    private final int loginLimit;
    RequestGuardFilter(int loginLimit) {
        if (loginLimit < 1) throw new IllegalArgumentException("Login limit must be positive");
        this.loginLimit = loginLimit;
    }

    static final class Limiter {
        private record Window(long start, int count) {}
        private final LongSupplier now;
        private final Map<String, Window> windows = new LinkedHashMap<>(16, .75f, true);
        Limiter(LongSupplier now) { this.now = now; }

        synchronized boolean allow(String key, int maximum) {
            long current = now.getAsLong();
            Window previous = windows.get(key);
            if (previous == null || current - previous.start() >= 60_000) {
                windows.put(key, new Window(current, 1));
            } else {
                if (previous.count() >= maximum) return false;
                windows.put(key, new Window(previous.start(), previous.count() + 1));
            }
            if (windows.size() > 2048) windows.remove(windows.keySet().iterator().next());
            return true;
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String category = path.equals("/login") ? "login" :
                path.equals("/api/signup") || path.equals("/api/demo") ? "provisioning" :
                path.startsWith("/api/") ? "api" : null;
        String requestId = UUID.randomUUID().toString();
        response.setHeader("X-Request-ID", requestId);
        long start = System.nanoTime();
        int failure = 0;
        try {
            if ("POST".equals(request.getMethod()) &&
                    ("login".equals(category) || "provisioning".equals(category))) {
                int maximum = "login".equals(category) ? loginLimit : 8;
                if (!limiter.allow(category + ":" + request.getRemoteAddr(), maximum)) {
                    response.setHeader("Retry-After", "60");
                    response.setHeader("Cache-Control", "no-store");
                    if ("login".equals(category)) {
                        response.setStatus(303);
                        response.setHeader("Location", request.getContextPath() + "/login.html?rate_limited");
                        return;
                    }
                    response.setStatus(429);
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Too many attempts. Try again in a minute.\"}");
                    return;
                }
            }
            chain.doFilter(request, response);
        } catch (ServletException | IOException | RuntimeException ex) {
            failure = 500;
            throw ex;
        } finally {
            if (category != null) {
                LOG.info("request_id={} method={} category={} status={} duration_ms={}",
                        requestId, request.getMethod(), category,
                        failure == 0 ? response.getStatus() : failure,
                        (System.nanoTime() - start) / 1_000_000);
            }
        }
    }
}
