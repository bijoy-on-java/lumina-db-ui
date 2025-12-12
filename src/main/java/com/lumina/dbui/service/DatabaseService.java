package com.lumina.dbui.service;

import com.lumina.dbui.model.QueryResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.jdbc.support.rowset.SqlRowSetMetaData;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final JdbcTemplate jdbcTemplate;

    public QueryResult executeQuery(QueryResult.QueryRequest request) {
        var startTime = Instant.now();
        //killProcess(getCurrentProcessId()); // Kill long-running process if any
        try {
            // Set query timeout if provided
            if (request.timeoutSeconds() != null && request.timeoutSeconds() > 0) {
                jdbcTemplate.setQueryTimeout(request.timeoutSeconds());
            }

            // Execute query
            log.debug("Executing SQL query: {}", request.sql());
            SqlRowSet rowSet = jdbcTemplate.queryForRowSet(request.sql());

            // Get metadata
            SqlRowSetMetaData metaData = rowSet.getMetaData();
            int columnCount = metaData.getColumnCount();

            // Extract column names
            List<String> columnNames = new ArrayList<>();
            for (int i = 1; i <= columnCount; i++) {
                columnNames.add(metaData.getColumnName(i));
            }

            // Extract data with row limit
            List<Map<String, Object>> rows = new ArrayList<>();
            int rowCount = 0;
            int maxRows = request.maxRows() != null ? request.maxRows() : 1000;

            while (rowSet.next() && rowCount < maxRows) {
                Map<String, Object> row = new HashMap<>();
                for (String columnName : columnNames) {
                    Object value = rowSet.getObject(columnName);
                    // Handle Sybase specific DATETIME values
                    if (value instanceof java.sql.Timestamp) {
                        value = ((java.sql.Timestamp) value).toLocalDateTime();
                    }
                    row.put(columnName, value);
                }
                rows.add(row);
                rowCount++;
            }

            // Calculate execution time
            long executionTime = Duration.between(startTime, Instant.now()).toMillis();
            log.info("Query executed successfully in {} ms, returned {} rows", executionTime, rowCount);

            return QueryResult.builder()
                    .columns(columnNames)
                    .data(rows)
                    .rowCount(rowCount)
                    .executionTimeMs(executionTime)
                    .build();

        } catch (Exception e) {
            log.error("Error executing query", e);
            return QueryResult.withError(e.getMessage());
        } finally {
            // Reset query timeout to default
            jdbcTemplate.setQueryTimeout(0);
        }
    }

    // Method to get database metadata information
    public Map<String, Object> getDatabaseInfo() {
        try {
            Map<String, Object> info = new HashMap<>();

            // Get database version
            String versionQuery = "select @@version";
            String version = jdbcTemplate.queryForObject(versionQuery, String.class);
            info.put("version", version);

            // Get current database
            String dbNameQuery = "select db_name()";
            String dbName = jdbcTemplate.queryForObject(dbNameQuery, String.class);
            info.put("database", dbName);

            return info;
        } catch (Exception e) {
            log.error("Error retrieving database information", e);
            Map<String, Object> error = new HashMap<>();
            error.put("error", e.getMessage());
            return error;
        }
    }

// In src/main/java/com/lumina/dbui/service/DatabaseService.java

    public Integer getCurrentProcessId() {
        try {
            return jdbcTemplate.queryForObject("select @@spid", Integer.class);
        } catch (Exception e) {
            log.error("Error retrieving process ID", e);
            return null;
        }
    }

    public boolean killProcess(int spid) {
        try {
            jdbcTemplate.execute("kill " + spid);
            log.info("Killed process with SPID: {}", spid);
            return true;
        } catch (Exception e) {
            log.error("Error killing process with SPID: {}", spid, e);
            return false;
        }
    }

}
