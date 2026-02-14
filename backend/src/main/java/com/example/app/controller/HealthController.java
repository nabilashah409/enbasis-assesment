package com.example.app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * API test: confirms backend is up and database is reachable.
     * Frontend calls this to verify full stack (frontend → backend → DB).
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        boolean databaseOk = false;
        try {
            jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            databaseOk = true;
        } catch (Exception ignored) {
        }

        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "backend", "ok",
                "database", databaseOk ? "connected" : "disconnected"
        ));
    }
}
