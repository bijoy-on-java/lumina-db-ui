// DatabaseConfig.java
package com.lumina.dbui.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
public class DatabaseConfig {

    @Autowired
    private Environment env;

    @Value("${databases.default}")
    private String defaultDatabase;

    @Value("${databases.available}")
    private String availableDatabases;

    @Bean
    @Primary
    public DataSource dataSource() {
        String defaultDb = defaultDatabase;

        String url = env.getProperty("databases." + defaultDb + ".url");
        String username = env.getProperty("databases." + defaultDb + ".username",
                env.getProperty("spring.datasource.username"));
        String password = env.getProperty("databases." + defaultDb + ".password",
                env.getProperty("spring.datasource.password"));

        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setDriverClassName(env.getProperty("spring.datasource.driver-class-name"));

        // Configure Hikari pool properties
        dataSource.setMinimumIdle(env.getProperty("spring.datasource.hikari.minimumIdle", Integer.class, 2));
        dataSource.setMaximumPoolSize(env.getProperty("spring.datasource.hikari.maximumPoolSize", Integer.class, 10));
        dataSource.setIdleTimeout(env.getProperty("spring.datasource.hikari.idleTimeout", Long.class, 30000L));
        dataSource.setConnectionTimeout(env.getProperty("spring.datasource.hikari.connectionTimeout", Long.class, 10000L));
        dataSource.setMaxLifetime(env.getProperty("spring.datasource.hikari.maxLifetime", Long.class, 1800000L));
        dataSource.setPoolName(defaultDb + "HikariPool");

        return dataSource;
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public List<String> availableDatabases() {
        return Arrays.asList(availableDatabases.split(","));
    }

    @Bean
    public Map<String, String> databaseUrls() {
        Map<String, String> urls = new HashMap<>();
        for (String db : availableDatabases.split(",")) {
            String url = env.getProperty("databases." + db + ".url");
            if (url != null) {  // Only add if URL is not null
                urls.put(db, url);
            } else {
                // Log a warning if URL is missing
                System.out.println("Warning: No URL configured for database: " + db);
            }
        }
        return urls;
    }
}