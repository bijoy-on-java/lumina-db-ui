package com.lumina.dbui.controller;

import com.lumina.dbui.model.QueryResult;
import com.lumina.dbui.service.DatabaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/query")
@Tag(name = "Database Query API", description = "API for executing SQL queries against Sybase database")
public class QueryController {

    private final DatabaseService databaseService;

    @PostMapping("/execute")
    @Operation(summary = "Execute SQL query", description = "Execute a SELECT query against the Sybase database")
    public ResponseEntity<QueryResult> executeQuery(@RequestBody QueryResult.QueryRequest request) {
        // Validate query
        if (request == null || !request.isValid()) {
            return ResponseEntity.badRequest()
                    .body(QueryResult.withError("Invalid query: Must be a non-empty SELECT statement"));
        }

        QueryResult result = databaseService.executeQuery(request);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/info")
    @Operation(summary = "Get database information", description = "Retrieve metadata about the Sybase database")
    public ResponseEntity<Map<String, Object>> getDatabaseInfo() {
        Map<String, Object> info = databaseService.getDatabaseInfo();
        return ResponseEntity.ok(info);
    }

    @GetMapping("/health")
    @Operation(summary = "Check database connection", description = "Verify the connection to the Sybase database")
    public ResponseEntity<Map<String, Object>> checkHealth() {
        try {
            // Simple query to check connection
            databaseService.executeQuery(new QueryResult.QueryRequest("SELECT 1", 1, 5));
            return ResponseEntity.ok(Map.of(
                    "status", "UP",
                    "message", "Database connection is working"
            ));
        } catch (Exception e) {
            log.error("Database health check failed", e);
            return ResponseEntity.status(503).body(Map.of(
                    "status", "DOWN",
                    "message", "Database connection failed: " + e.getMessage()
            ));
        }
    }
}