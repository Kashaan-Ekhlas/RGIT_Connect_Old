package com.rgitconnect.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class SchemaMigrationConfig {

    @Bean
    public ApplicationRunner confirmationTokenSchemaMigration(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                jdbcTemplate.execute("ALTER TABLE confirmation_tokens MODIFY COLUMN user_id INT NULL");
            } catch (Exception ignored) {
                // Ignore when the column is already nullable or the table is not ready yet.
            }

            try {
                jdbcTemplate.execute("ALTER TABLE doubt_replies MODIFY COLUMN reply_text LONGTEXT NOT NULL");
            } catch (Exception ignored) {
                // Ignore when the column is already wide enough or the table does not exist yet.
            }
        };
    }
}
