package com.example.macroai.application.health;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final DataSource dataSource;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "status", "UP",
            "timestamp", Instant.now().toString(),
            "service", "macro-ai",
            "db", checkDb()
        );
    }

    private String checkDb() {
        try (Connection connection = dataSource.getConnection()) {
            return "UP";
        } catch (SQLException e) {
            return "DOWN";
        }
    }
}
