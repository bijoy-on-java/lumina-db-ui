// DatabaseController.java
package com.lumina.dbui.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class DatabaseController {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Environment env;

    @Autowired
    private List<String> availableDatabases;

    @Autowired
    private Map<String, String> databaseUrls;

    // Cache for datasources to avoid recreating them
    private static final Map<String, HikariDataSource> dataSources = new ConcurrentHashMap<>();

    // Track current database
    private static String currentDatabase;

    @GetMapping("/api/databases")
    public List<String> getDatabases() {
        return availableDatabases;
    }

    @GetMapping("/api/currentDatabase")
    public String getCurrentDatabase() {
        if (currentDatabase == null) {
            DataSource ds = jdbcTemplate.getDataSource();
            if (ds instanceof HikariDataSource) {
                HikariDataSource hikariDataSource = (HikariDataSource) ds;
                String currentUrl = hikariDataSource.getJdbcUrl();

                if (currentUrl != null) {
                    for (Map.Entry<String, String> entry : databaseUrls.entrySet()) {
                        String url = entry.getValue();
                        // Make sure neither the url in the map nor the current url is null
                        if (currentUrl.equals(url)) {
                            currentDatabase = entry.getKey();
                            break;
                        }
                    }
                }

                // If still not found, use default
                if (currentDatabase == null) {
                    currentDatabase = env.getProperty("databases.default", "dev1_au");
                }
            } else {
                // If not a HikariDataSource, just return the default
                currentDatabase = env.getProperty("databases.default", "dev1_au");
            }
        }

        return currentDatabase;
    }

    @PostMapping("/api/switchDatabase")
    public ResponseEntity<String> switchDatabase(@RequestParam String database) {
        if (!availableDatabases.contains(database)) {
            return ResponseEntity.badRequest().body("Invalid database selection");
        }

        try {
            // If we're already using this database, do nothing
            if (database.equals(getCurrentDatabase())) {
                return ResponseEntity.ok("Already using database: " + database);
            }

            // Create new datasource if not exists
            if (!dataSources.containsKey(database)) {
                String url = databaseUrls.get(database);
                String username = env.getProperty("databases." + database + ".username",
                        env.getProperty("spring.datasource.username"));
                String password = env.getProperty("databases." + database + ".password",
                        env.getProperty("spring.datasource.password"));

                HikariDataSource newDataSource = new HikariDataSource();
                newDataSource.setJdbcUrl(url);
                newDataSource.setUsername(username);
                newDataSource.setPassword(password);
                newDataSource.setDriverClassName(env.getProperty("spring.datasource.driver-class-name"));

                // Configure Hikari pool properties
                newDataSource.setMinimumIdle(env.getProperty("spring.datasource.hikari.minimumIdle", Integer.class, 2));
                newDataSource.setMaximumPoolSize(env.getProperty("spring.datasource.hikari.maximumPoolSize", Integer.class, 10));
                newDataSource.setIdleTimeout(env.getProperty("spring.datasource.hikari.idleTimeout", Long.class, 30000L));
                newDataSource.setConnectionTimeout(env.getProperty("spring.datasource.hikari.connectionTimeout", Long.class, 10000L));
                newDataSource.setMaxLifetime(env.getProperty("spring.datasource.hikari.maxLifetime", Long.class, 1800000L));
                newDataSource.setPoolName(database + "HikariPool");

                dataSources.put(database, newDataSource);
            }

            // Get datasource from cache
            HikariDataSource targetDataSource = dataSources.get(database);

            // Update jdbcTemplate with new datasource
            jdbcTemplate.setDataSource(targetDataSource);

            // Update current database
            currentDatabase = database;

            return ResponseEntity.ok("Switched to database: " + database);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error switching database: " + e.getMessage());
        }
    }
}