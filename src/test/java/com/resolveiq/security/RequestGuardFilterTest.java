package com.resolveiq.security;

import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RequestGuardFilterTest {
    @Test void limitsIndependentClientsAndResetsWindow() {
        var time = new AtomicLong(0);
        var limiter = new RequestGuardFilter.Limiter(time::get);
        assertTrue(limiter.allow("login:a", 2));
        assertTrue(limiter.allow("login:a", 2));
        assertFalse(limiter.allow("login:a", 2));
        assertTrue(limiter.allow("login:b", 2));
        assertTrue(limiter.allow("provisioning:a", 2));
        time.set(60_000);
        assertTrue(limiter.allow("login:a", 2));
    }

    @Test void httpFilterReturnsFriendlyLoginRedirectAndProvisioning429() throws Exception {
        var filter = new RequestGuardFilter(1);
        var first = new org.springframework.mock.web.MockHttpServletRequest("POST", "/login");
        first.setRemoteAddr("127.0.0.1");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(first, response, (req, res) -> {});
        var next = new org.springframework.mock.web.MockHttpServletRequest("POST", "/login");
        next.setRemoteAddr("127.0.0.1");
        var blocked = new org.springframework.mock.web.MockHttpServletResponse();
        filter.doFilter(next, blocked, (req, res) -> fail("Throttled login must not reach authentication"));
        assertEquals(303, blocked.getStatus());
        assertEquals("/login.html?rate_limited", blocked.getHeader("Location"));
        assertNotNull(blocked.getHeader("X-Request-ID"));
        for (int i = 0; i < 9; i++) {
            var request = new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/demo");
            request.setRemoteAddr("127.0.0.2");
            var result = new org.springframework.mock.web.MockHttpServletResponse();
            filter.doFilter(request, result, (req, res) -> {});
            if (i == 8) {
                assertEquals(429, result.getStatus());
                assertEquals("60", result.getHeader("Retry-After"));
            } else {
                assertEquals(200, result.getStatus());
            }
        }
    }

    @Test void boundsMemoryAcrossManyClients() {
        var limiter = new RequestGuardFilter.Limiter(() -> 0);
        assertTrue(limiter.allow("old", 1));
        for (int i = 0; i < 2048; i++) assertTrue(limiter.allow("other:" + i, 1));
        assertTrue(limiter.allow("old", 1));
    }
}
