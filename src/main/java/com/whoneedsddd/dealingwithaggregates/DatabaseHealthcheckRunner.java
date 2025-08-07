package com.whoneedsddd.dealingwithaggregates;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseHealthcheckRunner implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseHealthcheckRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        System.out.println("🔍 Sprawdzanie połączenia z bazą danych...");
        try {
            String result = jdbcTemplate.queryForObject("SELECT version()", String.class);
            System.out.println("✅ Połączono z bazą danych: " + result);
        } catch (Exception e) {
            System.err.println("❌ Błąd połączenia z bazą: " + e.getMessage());
            System.exit(1); // Zakończ aplikację z błędem
        }
    }
}
