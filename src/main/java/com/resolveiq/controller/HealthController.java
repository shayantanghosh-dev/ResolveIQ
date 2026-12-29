package com.resolveiq.controller;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final JdbcTemplate db;
    public HealthController(JdbcTemplate db) { this.db = db; }
    @GetMapping("/healthz")
    public ResponseEntity<Map<String, String>> health() {
        try {
            if (Integer.valueOf(1).equals(db.queryForObject("SELECT 1", Integer.class))) {
                return ResponseEntity.ok(Map.of("status", "ok"));
            }
        } catch (org.springframework.dao.DataAccessException ignored) {}
        return ResponseEntity.status(503).body(Map.of("status", "unavailable"));
    }
}
