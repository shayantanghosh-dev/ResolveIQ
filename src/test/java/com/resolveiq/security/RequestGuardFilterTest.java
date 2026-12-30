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

    @Test void boundsMemoryAcrossManyClients() {
        var limiter = new RequestGuardFilter.Limiter(() -> 0);
        assertTrue(limiter.allow("old", 1));
        for (int i = 0; i < 2048; i++) assertTrue(limiter.allow("other:" + i, 1));
        assertTrue(limiter.allow("old", 1));
    }
}
